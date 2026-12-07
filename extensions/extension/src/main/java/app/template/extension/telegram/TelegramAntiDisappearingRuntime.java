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

    /** Older Plus builds use w0 (active MessageObject), k4() and D0 (close callback). */
    public static void runSecretMediaCloseCallback(Object viewer, Runnable callback) {
        run(viewer, callback, "w0", "k4", "Legacy Plus");
    }

    /** Plus 13.4.3.0 build 22798 profile currently uses w0 and t5(). */
    public static void runPlus13430SecretMediaCloseCallback(Object viewer, Runnable callback) {
        run(viewer, callback, "w0", "t5", "Plus 13.4.3.0");
    }

    /** Telegram 13.4.4 Android/Web stores the active MessageObject in g0; n5() classifies expiring media. */
    public static void runTelegramSecretMediaCloseCallback(Object viewer, Runnable callback) {
        run(viewer, callback, "g0", "n5", "Telegram 13.4.4");
    }

    /** Plus 13.4.3.0 build 22791 reference layout uses SecretMediaViewer.w0 and Lif8.p4(). */
    public static boolean isPlus13430ReferenceSecretMedia(Object viewer) {
        return isExpiringMedia(viewer, "w0", "p4", "Plus 13.4.3.0 reference build 22791");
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

        // MessageObject.n5()/the Plus equivalent checks these same protocol fields.
        // Reading them directly is a stable fallback across R8 renames: a positive
        // Message.ttl, Message.ttl_period, or MessageMedia.ttl_seconds means Telegram
        // considers this a self-destructing media message.
        long messageTtl = 0L;
        long ttlPeriod = 0L;
        long mediaTtlSeconds = 0L;
        try {
            Object owner = findTlrpcMessageOwner(message);
            if (owner != null) {
                messageTtl = readNumber(owner, "ttl");
                ttlPeriod = readNumber(owner, "ttl_period");
                Field mediaField = findField(owner.getClass(), "media");
                Object media = mediaField == null ? null : mediaField.get(owner);
                if (media != null) mediaTtlSeconds = readNumber(media, "ttl_seconds");
            }
        } catch (Throwable error) {
            android.util.Log.w(TAG, profile + " native TTL fallback could not read message fields", error);
        }

        boolean ttlFallback = messageTtl > 0L || ttlPeriod > 0L || mediaTtlSeconds > 0L;
        android.util.Log.i(TAG, profile + " expiry classification: classifier=" + classifierResult
                + ", message.ttl=" + messageTtl + ", message.ttl_period=" + ttlPeriod
                + ", media.ttl_seconds=" + mediaTtlSeconds + ", ttlFallback=" + ttlFallback);
        return classifierResult || ttlFallback;
    }

    private static Object findTlrpcMessageOwner(Object messageObject) {
        if (messageObject == null) return null;
        for (Class<?> current = messageObject.getClass(); current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                Class<?> fieldType = field.getType();
                if (!fieldType.getName().startsWith("org.telegram.tgnet.TLRPC$")) continue;
                if (findField(fieldType, "ttl") == null || findField(fieldType, "media") == null) continue;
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
