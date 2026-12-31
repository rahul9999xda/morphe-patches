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
 * Telegram 13.5.0 runtime bridge for SecretMediaViewer expiry and messages_v2 cleanup.
 * The active MessageObject and its TLRPC.Message are resolved from the running APK,
 * avoiding profile-specific class names in Java.
 */
public final class TelegramAntiDisappearingRuntime {
    private static final String TAG = "TelegramAntiDisappearingRuntime";
    private static final Set<String> RETAINED_TIMED_MEDIA =
            Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

    private TelegramAntiDisappearingRuntime() { }

    public static void runTelegramSecretMediaCloseCallback1350(Object viewer, Runnable callback) {
        if (shouldRetainReceivedTimedMedia(viewer)) return;
        if (callback == null) return;
        try {
            callback.run();
        } catch (Throwable error) {
            android.util.Log.e(TAG, "Telegram 13.5.0 stock media expiry callback failed", error);
            if (error instanceof RuntimeException) throw (RuntimeException) error;
            if (error instanceof Error) throw (Error) error;
            throw new RuntimeException(error);
        }
    }

    private static boolean shouldRetainReceivedTimedMedia(Object viewer) {
        if (viewer == null) return false;
        try {
            Field activeField = findField(viewer.getClass(), "j0");
            Object messageObject = activeField == null ? null : activeField.get(viewer);
            if (messageObject == null) return false;

            Field ownerField = findField(messageObject.getClass(), "k");
            Object message = ownerField == null ? null : ownerField.get(messageObject);
            if (message == null) return false;

            Field outgoingField = findField(message.getClass(), "out");
            if (outgoingField == null || outgoingField.getBoolean(message)) return false;

            boolean viewOnceOrSecret = invokeStaticBoolean(messageObject.getClass(), "g6", message);
            boolean mediaTtl = hasMediaOwnedTtl(message);
            if (!viewOnceOrSecret && !mediaTtl) return false;

            long dialogId = invokeStaticLong(messageObject.getClass(), "E0", message);
            long messageId = readLong(message, "id");
            if (dialogId == 0L || messageId == 0L) {
                android.util.Log.w(TAG, "Timed-media message lacks stable dialog/message IDs; preserving stock callback");
                return false;
            }
            rememberRetainedTimedMedia(dialogId, messageId, messageObject.getClass().getClassLoader());
            android.util.Log.i(TAG, "Retaining received timed media; dialog=" + dialogId
                    + ", message=" + messageId + ", secretOrViewOnce=" + viewOnceOrSecret
                    + ", mediaTtl=" + mediaTtl);
            return true;
        } catch (Throwable error) {
            android.util.Log.w(TAG, "Telegram 13.5.0 media callback classification failed; preserving stock callback", error);
            return false;
        }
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
            Iterator<?> iterator = ((ArrayList<?>) value).iterator();
            while (iterator.hasNext()) {
                Object item = iterator.next();
                if (!(item instanceof Number)) continue;
                long messageId = ((Number) item).longValue();
                String key = dialogId + ":" + messageId;
                SharedPreferences preferences = retentionPreferences(runnable.getClass().getClassLoader());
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
            return media != null && readLong(media, "ttl_seconds") > 0L;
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
