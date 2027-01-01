package app.template.extension.telegram;

import android.content.Context;
import android.content.SharedPreferences;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Telegram 13.5.0 runtime bridge for read-content expiry interception and messages_v2 media-file cleanup.
 * The active MessageObject and its TLRPC.Message are resolved from the running APK,
 * avoiding profile-specific class names in Java.
 */
public final class TelegramAntiDisappearingRuntime {
    private static final String TAG = "TelegramAntiDisappearingRuntime";
    private static final Set<String> RETAINED_TIMED_MEDIA =
            Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

    private TelegramAntiDisappearingRuntime() { }

    /**
     * Kept for binary compatibility with earlier patch builds. The viewer callback is UI teardown,
     * not the media-expiry operation, so it must always run.
     */
    public static void runTelegramSecretMediaCloseCallback1350(Object viewer, Runnable callback) {
        if (callback == null) return;
        try {
            callback.run();
        } catch (Throwable error) {
            android.util.Log.e(TAG, "Telegram 13.5.0 stock media viewer callback failed", error);
            MorpheDiagnostics.failure("anti-disappearing", "stock-viewer-callback", error);
            if (error instanceof RuntimeException) throw (RuntimeException) error;
            if (error instanceof Error) throw (Error) error;
            throw new RuntimeException(error);
        }
    }

    /**
     * Called when SecretMediaViewer opens a media message. This mirrors the tracking step from
     * the working 13.4.6 implementation without cancelling Telegram's viewer or rendering path.
     */
    public static void trackOpenedTimedMedia1350(Object messageObject) {
        retainReceivedTimedMedia1350(messageObject, "viewer-open");
    }

    /**
     * Equivalent of the 13.4.6 markMessageContentAsRead hook. Only received timed/view-once media
     * is retained; normal messages, outgoing media and paid media keep Telegram's stock behavior.
     */
    public static boolean shouldSuppressTimedMediaRead1350(Object messageObject) {
        return retainReceivedTimedMedia1350(messageObject, "read-content");
    }

    /** Prevents Telegram from starting the timed-media destroy timer or sending its opened mark. */
    public static boolean shouldSuppressTimedMediaOpen1350(Object messageObject) {
        return retainReceivedTimedMedia1350(messageObject, "timer-open");
    }

    /** Prevents the separate view-once path from setting forceExpired and queuing deletion. */
    public static boolean shouldSuppressViewOnceExpiry1350(Object messageObject) {
        return retainReceivedTimedMedia1350(messageObject, "view-once-expiry");
    }

    private static boolean retainReceivedTimedMedia1350(Object messageObject, String source) {
        if (messageObject == null) return false;
        try {
            Field ownerField = findField(messageObject.getClass(), "k");
            Object message = ownerField == null ? null : ownerField.get(messageObject);
            if (message == null) return false;

            Field outgoingField = findField(message.getClass(), "out");
            if (outgoingField == null || outgoingField.getBoolean(message)) return false;

            Object media = fieldValue(message, "media");
            if (media == null || media.getClass().getName().endsWith("$TL_messageMediaPaidMedia")) {
                return false;
            }

            // g6 is Telegram 13.5.0's MessageObject timed/view-once classifier. It explicitly
            // excludes paid media and the MAX_VALUE no-expiry sentinel.
            long dialogId = invokeStaticLong(messageObject.getClass(), "E0", message);
            long messageId = readLong(message, "id");
            if (dialogId == 0L || messageId == 0L) {
                android.util.Log.w(TAG, "Timed-media retention has no stable dialog/message IDs; preserving stock behavior");
                return false;
            }
            // Keep secret chats stock. Their encrypted-media lifecycle is separate from ordinary
            // cloud-chat TTL and view-once messages.
            if ((int) dialogId == 0) {
                android.util.Log.d(TAG, "Timed-media retention skipped secret chat; dialog=" + dialogId);
                return false;
            }

            boolean telegramTimed = invokeStaticBoolean(messageObject.getClass(), "g6", message);
            boolean mediaTtl = hasMediaOwnedTtl(message);
            long messageTtl = readLong(message, "ttl");
            // Telegram's view-once path uses Integer.MAX_VALUE as a sentinel and is intentionally
            // excluded by g6(). The actual open handler identifies it through MessageObject.x4().
            boolean viewOnceSentinel = messageTtl == Integer.MAX_VALUE &&
                    invokeInstanceBooleanNoArg(messageObject, "x4");
            boolean secretViewOnce = message.getClass().getName().endsWith("$TL_message_secret")
                    && messageTtl > 0L && messageTtl <= 60L && telegramTimed;
            boolean eligible = (mediaTtl && telegramTimed) || viewOnceSentinel || secretViewOnce;
            if (!eligible) {
                android.util.Log.d(TAG, "Timed-media retention not eligible; mediaTtl=" + mediaTtl +
                        ", classifier=" + telegramTimed + ", messageTtl=" + messageTtl);
                return false;
            }
            rememberRetainedTimedMedia(dialogId, messageId, messageObject.getClass().getClassLoader());
            android.util.Log.i(TAG, "Retained received timed media at " + source
                    + "; mediaTtl=" + mediaTtl + ", viewOnceSentinel=" + viewOnceSentinel
                    + ", secretViewOnce=" + secretViewOnce);
            return true;
        } catch (Throwable error) {
            android.util.Log.w(TAG, "Telegram 13.5.0 timed-media classification failed; preserving stock behavior", error);
            MorpheDiagnostics.failure("anti-disappearing", "timed-media-classification", error);
            return false;
        }
    }

    /**
     * Guard the m97.run() active-viewer expiry branch. It is intentionally a lookup, not a new
     * classification: only a message already recorded by the open/read hooks may skip expiry.
     */
    public static boolean shouldKeepTimedMediaExpiry1350(Object messageObject) {
        if (messageObject == null) return false;
        try {
            Field ownerField = findField(messageObject.getClass(), "k");
            Object message = ownerField == null ? null : ownerField.get(messageObject);
            if (message == null) return false;
            long dialogId = invokeStaticLong(messageObject.getClass(), "E0", message);
            long messageId = readLong(message, "id");
            if (dialogId == 0L || messageId == 0L) return false;
            String key = dialogId + ":" + messageId;
            if (RETAINED_TIMED_MEDIA.contains(key)) {
                android.util.Log.i(TAG, "Suppressed active-viewer expiry for retained media; dialog=" +
                        dialogId + ", message=" + messageId);
                return true;
            }
            SharedPreferences preferences = retentionPreferences(messageObject.getClass().getClassLoader());
            boolean retained = preferences != null && preferences.getBoolean(key, false);
            if (retained) {
                RETAINED_TIMED_MEDIA.add(key);
                android.util.Log.i(TAG, "Suppressed active-viewer expiry from persistent retention; dialog=" +
                        dialogId + ", message=" + messageId);
            }
            return retained;
        } catch (Throwable error) {
            android.util.Log.w(TAG, "Telegram 13.5.0 active expiry lookup failed; preserving stock expiry", error);
            MorpheDiagnostics.failure("anti-disappearing", "active-expiry-lookup", error);
            return false;
        }
    }

    private static Object fieldValue(Object owner, String name) throws Exception {
        Field field = findField(owner.getClass(), name);
        return field == null ? null : field.get(owner);
    }

    /** Called by the scoped messages_v2 cleanup runnable hook. */
    public static boolean keepStoredTimedMedia1350(Object runnable) {
        if (runnable == null) return false;
        try {
            long dialogId = readLong(runnable, "d");
            if (dialogId == 0L) return false;
            Field idsField = findField(runnable.getClass(), "c");
            Object value = idsField == null ? null : idsField.get(runnable);
            if (!(value instanceof ArrayList)) return false;

            boolean retainedAny = false;
            SharedPreferences preferences = retentionPreferences(runnable.getClass().getClassLoader());
            Iterator<?> iterator = ((ArrayList<?>) value).iterator();
            while (iterator.hasNext()) {
                Object item = iterator.next();
                if (!(item instanceof Number)) continue;
                long messageId = ((Number) item).longValue();
                String key = dialogId + ":" + messageId;
                if (RETAINED_TIMED_MEDIA.contains(key)
                        || (preferences != null && preferences.getBoolean(key, false))) {
                    iterator.remove();
                    retainedAny = true;
                    android.util.Log.i(TAG, "Removed retained media ID from local cleanup batch; dialog="
                            + dialogId + ", message=" + messageId);
                }
            }
            // If the batch still contains unrelated IDs, Telegram runs its stock
            // cleanup for those IDs. Skip only an all-retained batch.
            return retainedAny && ((ArrayList<?>) value).isEmpty();
        } catch (Throwable error) {
            android.util.Log.w(TAG, "Telegram 13.5.0 storage retention check failed; preserving stock cleanup", error);
            MorpheDiagnostics.failure("anti-disappearing", "storage-retention-check", error);
            return false;
        }
    }

    private static void rememberRetainedTimedMedia(long dialogId, long messageId, ClassLoader loader) {
        if (dialogId == 0L || messageId == 0L) return;
        String key = dialogId + ":" + messageId;
        RETAINED_TIMED_MEDIA.add(key);
        SharedPreferences preferences = retentionPreferences(loader);
        if (preferences != null) preferences.edit().putBoolean(key, true).apply();
    }

    /** Persist keys so a process restart or repeated cleanup batch cannot restore stock deletion. */
    private static SharedPreferences retentionPreferences(ClassLoader loader) {
        try {
            ClassLoader effective = loader != null ? loader : TelegramAntiDisappearingRuntime.class.getClassLoader();
            Class<?> applicationLoader = Class.forName("org.telegram.messenger.a", false, effective);
            Field contextField = findField(applicationLoader, "b");
            Object value = contextField == null ? null : contextField.get(null);
            if (!(value instanceof Context)) return null;
            return ((Context) value).getApplicationContext()
                    .getSharedPreferences("morphe_timed_media_retention", Context.MODE_PRIVATE);
        } catch (Throwable error) {
            android.util.Log.w(TAG, "Could not access persistent timed-media retention store; using process memory", error);
            return null;
        }
    }

    private static boolean hasMediaOwnedTtl(Object message) {
        try {
            Field mediaField = findField(message.getClass(), "media");
            Object media = mediaField == null ? null : mediaField.get(message);
            long ttl = media == null ? 0L : readLong(media, "ttl_seconds");
            return ttl > 0L && ttl < Integer.MAX_VALUE;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean invokeStaticBoolean(Class<?> owner, String name, Object argument) throws Exception {
        Method method = findSingleArgumentMethod(owner, name, argument.getClass());
        if (method == null || !Modifier.isStatic(method.getModifiers()) || method.getReturnType() != boolean.class) {
            throw new NoSuchMethodException(owner.getName() + "." + name + "(Message)Z");
        }
        return Boolean.TRUE.equals(method.invoke(null, argument));
    }

    private static long invokeStaticLong(Class<?> owner, String name, Object argument) throws Exception {
        Method method = findSingleArgumentMethod(owner, name, argument.getClass());
        if (method == null || !Modifier.isStatic(method.getModifiers()) ||
                (method.getReturnType() != long.class && method.getReturnType() != Long.class)) {
            throw new NoSuchMethodException(owner.getName() + "." + name + "(Message)J");
        }
        Object result = method.invoke(null, argument);
        return result instanceof Number ? ((Number) result).longValue() : 0L;
    }

    private static boolean invokeInstanceBooleanNoArg(Object owner, String name) throws Exception {
        for (Class<?> current = owner.getClass(); current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (!method.getName().equals(name) || method.getParameterTypes().length != 0 ||
                        method.getReturnType() != boolean.class || Modifier.isStatic(method.getModifiers())) continue;
                method.setAccessible(true);
                return Boolean.TRUE.equals(method.invoke(owner));
            }
        }
        throw new NoSuchMethodException(owner.getClass().getName() + "." + name + "()Z");
    }

    private static Method findSingleArgumentMethod(Class<?> owner, String name, Class<?> argumentType) {
        for (Class<?> current = owner; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (!method.getName().equals(name) || method.getParameterTypes().length != 1) continue;
                if (!method.getParameterTypes()[0].isAssignableFrom(argumentType)) continue;
                try {
                    method.setAccessible(true);
                    return method;
                } catch (Throwable ignored) { }
            }
        }
        return null;
    }

    private static long readLong(Object target, String fieldName) throws Exception {
        Field field = findField(target.getClass(), fieldName);
        if (field == null) return 0L;
        Object value = field.get(target);
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private static Field findField(Class<?> type, String name) {
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }
}
