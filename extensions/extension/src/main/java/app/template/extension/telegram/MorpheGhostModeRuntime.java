package app.template.extension.telegram;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.IdentityHashMap;

/**
 * Runtime for the independent Telegram privacy patches.
 *
 * The patcher installs the request gates only when the corresponding Manager patch is selected.
 * Ghost Mode itself is a runtime switch; it deliberately has no dependency on Morphe Settings.
 */
public final class MorpheGhostModeRuntime {
    private static final String TAG = "MorpheGhostMode";
    private static final String PREFS = "morphe_ghost_mode";
    private static final String KEY_ENABLED = "enabled";

    private static final Set<String> READ_REQUESTS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "org.telegram.tgnet.TLRPC$TL_messages_readHistory",
            "org.telegram.tgnet.TLRPC$TL_channels_readHistory",
            "org.telegram.tgnet.TLRPC$TL_messages_readMessageContents",
            "org.telegram.tgnet.TLRPC$TL_channels_readMessageContents",
            "org.telegram.tgnet.TLRPC$TL_messages_readEncryptedHistory",
            "org.telegram.tgnet.TLRPC$TL_messages_readDiscussion",
            "org.telegram.tgnet.TLRPC$TL_messages_readSavedHistory"
    )));
    private static final String UPDATE_STATUS =
            "org.telegram.tgnet.tl.TL_account$updateStatus";

    private static final Object LOCK = new Object();
    private static final Map<Integer, LinkedHashMap<String, HeldRequest>> HELD = new LinkedHashMap<>();
    private static final Set<Object> RELEASED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static volatile Context appContext;
    private static volatile boolean hideOnlineStatusInstalled;

    private MorpheGhostModeRuntime() { }

    private static final class HeldRequest {
        final Object request;
        final Object callback;

        HeldRequest(Object request, Object callback) {
            this.request = request;
            this.callback = callback;
        }
    }

    /** Called from Telegram Application.onCreate by the Ghost Mode patch. */
    public static void install(Object application) {
        try {
            if (!(application instanceof Context)) {
                Log.w(TAG, "Telegram Application context was not supplied");
                return;
            }
            Context context = ((Context) application).getApplicationContext();
            appContext = context != null ? context : (Context) application;
            if (hideOnlineStatusInstalled && isGhostModeEnabled()) sendStatusUpdate(true);
        } catch (Throwable error) {
            Log.w(TAG, "Could not initialize Ghost Mode storage", error);
        }
    }

    public static boolean isGhostModeEnabled() {
        Context context = appContext;
        if (context == null) return false;
        try {
            return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_ENABLED, false);
        } catch (Throwable error) {
            Log.w(TAG, "Could not read Ghost Mode state", error);
            return false;
        }
    }

    /** Runtime toggle used only by the optional Ghost Mode toolbar button. */
    public static boolean setGhostModeEnabled(boolean enabled) {
        Context context = appContext;
        if (context == null) return false;
        try {
            SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            boolean saved = preferences.edit().putBoolean(KEY_ENABLED, enabled).commit();
            if (saved && hideOnlineStatusInstalled) sendStatusUpdate(enabled);
            return saved;
        } catch (Throwable error) {
            Log.w(TAG, "Could not save Ghost Mode state", error);
            return false;
        }
    }

    /** Called only by the Hide Online Status patch during Application.onCreate. */
    public static void enableHideOnlineStatus() {
        hideOnlineStatusInstalled = true;
        if (isGhostModeEnabled()) sendStatusUpdate(true);
    }

    /**
     * Telegram does not necessarily issue another status update when Ghost Mode is switched on.
     * Send the offline transition immediately, and restore the normal online transition when the
     * user switches Ghost Mode off. This path exists only when Hide Online Status was selected.
     */
    private static void sendStatusUpdate(boolean offline) {
        try {
            int account = selectedAccount();
            Class<?> requestClass = Class.forName(UPDATE_STATUS);
            Object request = requestClass.getDeclaredConstructor().newInstance();
            findField(requestClass, "offline").setBoolean(request, offline);

            Class<?> managerClass = Class.forName("org.telegram.tgnet.ConnectionsManager");
            Method getInstance = managerClass.getDeclaredMethod("getInstance", int.class);
            getInstance.setAccessible(true);
            Object manager = getInstance.invoke(null, account);
            Method sendRequest = null;
            for (Method candidate : managerClass.getDeclaredMethods()) {
                Class<?>[] parameters = candidate.getParameterTypes();
                if ("sendRequest".equals(candidate.getName()) && parameters.length == 3 &&
                        parameters[0].isAssignableFrom(requestClass) &&
                        "org.telegram.tgnet.RequestDelegate".equals(parameters[1].getName()) &&
                        parameters[2] == int.class) {
                    sendRequest = candidate;
                    break;
                }
            }
            if (sendRequest == null) throw new NoSuchMethodException("ConnectionsManager.sendRequest");
            sendRequest.setAccessible(true);
            sendRequest.invoke(manager, request, null, 0);
        } catch (Throwable error) {
            Log.w(TAG, "Could not update Telegram online status for Ghost Mode", error);
        }
    }

    /**
     * Gate used by the No Read Receipts patch. A held request is kept in memory and the newest
     * read for the same chat replaces the older one, matching Telegram's per-chat read semantics.
     */
    public static boolean dropReadReceipt(Object request, Object callback) {
        if (request == null) return false;
        synchronized (LOCK) {
            if (RELEASED.remove(request)) return false;
        }
        if (!isGhostModeEnabled() || !READ_REQUESTS.contains(request.getClass().getName())) return false;

        try {
            int account = selectedAccount();
            String key = heldKey(request);
            synchronized (LOCK) {
                LinkedHashMap<String, HeldRequest> accountReads = HELD.get(account);
                if (accountReads == null) {
                    accountReads = new LinkedHashMap<>();
                    HELD.put(account, accountReads);
                }
                accountReads.put(key, new HeldRequest(request, callback));
            }
            return true;
        } catch (Throwable error) {
            // Fail open: a reflection mismatch must not leave Telegram unable to mark messages read.
            Log.w(TAG, "Could not retain a read receipt; allowing Telegram to send it", error);
            return false;
        }
    }

    /**
     * Gate used by the Hide Online Status patch. Only an online transition is held; an offline
     * transition is always allowed so the account can disappear from Telegram's online list.
     */
    public static boolean dropOnlineStatus(Object request, Object callback) {
        if (request == null || !UPDATE_STATUS.equals(request.getClass().getName())) return false;
        if (!isGhostModeEnabled()) return false;
        try {
            Field offline = findField(request.getClass(), "offline");
            return !offline.getBoolean(request);
        } catch (Throwable error) {
            // Fail open when Telegram changes the request layout.
            Log.w(TAG, "Could not inspect updateStatus.offline; allowing the request", error);
            return false;
        }
    }

    /** Sends all held receipts for the currently selected Telegram account. */
    public static int releaseHeldReadReceipts() {
        final int account;
        try {
            account = selectedAccount();
        } catch (Throwable error) {
            Log.w(TAG, "Could not identify the selected Telegram account", error);
            return -1;
        }

        final LinkedHashMap<String, HeldRequest> pending;
        synchronized (LOCK) {
            LinkedHashMap<String, HeldRequest> current = HELD.remove(account);
            if (current == null || current.isEmpty()) return 0;
            pending = new LinkedHashMap<>(current);
        }

        int sent = 0;
        LinkedHashMap<String, HeldRequest> failed = new LinkedHashMap<>();
        for (Map.Entry<String, HeldRequest> entry : pending.entrySet()) {
            if (send(account, entry.getValue())) {
                sent++;
            } else {
                failed.put(entry.getKey(), entry.getValue());
            }
        }

        if (!failed.isEmpty()) {
            synchronized (LOCK) {
                LinkedHashMap<String, HeldRequest> current = HELD.get(account);
                if (current == null) {
                    current = new LinkedHashMap<>();
                    HELD.put(account, current);
                }
                // A newer read that arrived during release takes precedence over the older retry.
                for (Map.Entry<String, HeldRequest> entry : failed.entrySet()) {
                    if (!current.containsKey(entry.getKey())) current.put(entry.getKey(), entry.getValue());
                }
            }
        }
        return failed.isEmpty() ? sent : -1;
    }

    private static boolean send(int account, HeldRequest held) {
        boolean marked = false;
        boolean queued = false;
        try {
            Class<?> managerClass = Class.forName("org.telegram.tgnet.ConnectionsManager");
            Method getInstance = managerClass.getDeclaredMethod("getInstance", int.class);
            getInstance.setAccessible(true);
            Object manager = getInstance.invoke(null, account);
            if (manager == null) return false;

            Method sendRequest = null;
            for (Method candidate : managerClass.getDeclaredMethods()) {
                Class<?>[] parameters = candidate.getParameterTypes();
                if ("sendRequest".equals(candidate.getName()) && parameters.length == 3 &&
                        parameters[0].isAssignableFrom(held.request.getClass()) &&
                        "org.telegram.tgnet.RequestDelegate".equals(parameters[1].getName()) &&
                        (held.callback == null || parameters[1].isInstance(held.callback)) &&
                        parameters[2] == int.class) {
                    sendRequest = candidate;
                    break;
                }
            }
            if (sendRequest == null) return false;
            sendRequest.setAccessible(true);

            synchronized (LOCK) {
                RELEASED.add(held.request);
                marked = true;
            }
            sendRequest.invoke(manager, held.request, held.callback, 0);
            queued = true;
            return true;
        } catch (InvocationTargetException error) {
            Log.w(TAG, "Telegram rejected a held read receipt", error.getCause());
        } catch (Throwable error) {
            Log.w(TAG, "Could not send a held read receipt", error);
        } finally {
            if (marked && !queued) {
                synchronized (LOCK) {
                    RELEASED.remove(held.request);
                }
            }
        }
        return false;
    }

    private static int selectedAccount() throws ReflectiveOperationException {
        Class<?> userConfig = Class.forName("org.telegram.messenger.UserConfig");
        Field selected = findField(userConfig, "selectedAccount");
        return selected.getInt(null);
    }

    private static String heldKey(Object request) {
        StringBuilder key = new StringBuilder(request.getClass().getName());
        Object peer = readField(request, "peer");
        Object channel = readField(request, "channel");
        if (peer != null) key.append("|peer=").append(peerKey(peer));
        if (channel != null) key.append("|channel=").append(peerKey(channel));
        Object ids = readField(request, "id");
        if (ids != null) key.append("|ids=").append(ids);
        Object maxId = readField(request, "max_id");
        if (maxId != null) key.append("|max=").append(maxId);
        Object topMsgId = readField(request, "top_msg_id");
        if (topMsgId != null) key.append("|top=").append(topMsgId);
        return key.toString();
    }

    private static String peerKey(Object peer) {
        StringBuilder key = new StringBuilder(peer.getClass().getName());
        for (String name : new String[]{"user_id", "chat_id", "channel_id"}) {
            Object value = readField(peer, name);
            if (value != null) key.append('|').append(name).append('=').append(value);
        }
        return key.toString();
    }

    private static Object readField(Object target, String name) {
        if (target == null) return null;
        try {
            return findField(target.getClass(), name).get(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // Continue through the Telegram request's inheritance chain.
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }
}
