package app.template.extension.telegram;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Runtime callbacks used exclusively by the Anti-disappearing media patch.
 * A positive Telegram TTL is authoritative even if a version-specific obfuscated
 * MessageObject classifier changes or is unavailable.
 */
public final class TelegramAntiDisappearingRuntime {
    private static final String TAG = "TelegramAntiDisappearingRuntime";

    private TelegramAntiDisappearingRuntime() { }

    /** Telegram 13.4.4 Android/Web stores the active MessageObject in g0; n5() classifies expiring media. */
    public static void runTelegramSecretMediaCloseCallback(Object viewer, Runnable callback) {
        run(viewer, callback, "g0", "n5", "Telegram 13.4.4");
    }

    private static void run(Object viewer, Runnable callback, String messageFieldName,
                            String classifierMethodName, String profile) {
        if (callback == null) {
            android.util.Log.w(TAG, profile + " expiry callback was null");
            return;
        }
        boolean expiringMedia = isExpiringMedia(viewer, messageFieldName, classifierMethodName, profile);
        android.util.Log.i(TAG, profile + " expiry callback protected=" + expiringMedia
                + " viewer=" + (viewer == null ? "null" : viewer.getClass().getName()));
        if (expiringMedia) {
            android.util.Log.i(TAG, "Suppressed " + profile + " expiry callback");
            return;
        }
        android.util.Log.w(TAG, profile + " expiry callback allowed to run; no expiring-media TTL was found");
        callback.run();
    }

    private static boolean isExpiringMedia(Object viewer, String messageFieldName,
                                           String classifierMethodName, String profile) {
        if (viewer == null) {
            android.util.Log.w(TAG, profile + " viewer was null during expiry classification");
            return false;
        }

        Object message = null;
        boolean classifierResult = false;
        try {
            Field messageField = findField(viewer.getClass(), messageFieldName);
            if (messageField == null) {
                android.util.Log.w(TAG, profile + " active message field not found: "
                        + viewer.getClass().getName() + "." + messageFieldName);
            } else {
                message = messageField.get(viewer);
            }
            if (message == null) {
                android.util.Log.w(TAG, profile + " active MessageObject was null in " + messageFieldName);
            } else {
                Method classifier = findMethod(message.getClass(), classifierMethodName);
                if (classifier == null) {
                    android.util.Log.w(TAG, profile + " classifier not found: "
                            + message.getClass().getName() + "." + classifierMethodName);
                } else {
                    classifier.setAccessible(true);
                    classifierResult = Boolean.TRUE.equals(classifier.invoke(message));
                }
            }
        } catch (Throwable error) {
            android.util.Log.e(TAG, profile + " version-specific classifier failed; checking native TTL fields", error);
        }

        // Match the media-owned timer distinction in SysAdminDoc/HushTelegram's
        // KeepDeleted change (commit ca76993c3e916766bb55862eb10df8a8236f56de):
        // media.ttl_seconds is a view-once/self-destructing media timer, while
        // message.ttl_period is the chat's auto-delete timer. Do not treat a chat
        // auto-delete timer as timed media, even if the MessageObject classifier
        // also returns true for the active message.
        long ttlPeriod = 0L;
        long mediaTtlSeconds = 0L;
        try {
            Object owner = findTlrpcMessageOwner(message);
            if (owner != null) {
                ttlPeriod = readNumber(owner, "ttl_period");
                Field mediaField = findField(owner.getClass(), "media");
                Object media = mediaField == null ? null : mediaField.get(owner);
                if (media != null) mediaTtlSeconds = readNumber(media, "ttl_seconds");
            }
        } catch (Throwable error) {
            android.util.Log.w(TAG, profile + " native TTL fallback could not read message fields", error);
        }

        boolean chatTimer = ttlPeriod > 0L;
        boolean mediaTimer = mediaTtlSeconds > 0L;
        boolean mediaOnlyTimer = mediaTimer && !chatTimer;
        boolean protectedMedia = !chatTimer && (classifierResult || mediaOnlyTimer);
        android.util.Log.i(TAG, profile + " expiry classification: classifier=" + classifierResult
                + ", chat.ttl_period=" + ttlPeriod + ", media.ttl_seconds=" + mediaTtlSeconds
                + ", mediaOnlyTimer=" + mediaOnlyTimer + ", protected=" + protectedMedia);
        return protectedMedia;
    }

    private static Object findTlrpcMessageOwner(Object messageObject) {
        if (messageObject == null) return null;
        for (Class<?> current = messageObject.getClass(); current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                Class<?> fieldType = field.getType();
                if (!fieldType.getName().startsWith("org.telegram.tgnet.TLRPC$")) continue;
                if (findField(fieldType, "ttl_period") == null || findField(fieldType, "media") == null) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(messageObject);
                    if (value != null) return value;
                } catch (Throwable ignored) { }
            }
        }
        return null;
    }

    private static long readNumber(Object target, String name) {
        if (target == null) return 0L;
        Field field = findField(target.getClass(), name);
        if (field == null) return 0L;
        try {
            Object value = field.get(target);
            return value instanceof Number ? ((Number) value).longValue() : 0L;
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    private static Field findField(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    private static Method findMethod(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredMethod(name);
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }
}
