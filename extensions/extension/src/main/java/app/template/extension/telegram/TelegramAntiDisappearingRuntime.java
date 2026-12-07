package app.template.extension.telegram;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Runtime callbacks used exclusively by the Anti-disappearing media patch.
 * The diagnostics deliberately record only class/method decisions, never message content.
 */
public final class TelegramAntiDisappearingRuntime {
    private static final String TAG = "TelegramAntiDisappearingRuntime";

    private TelegramAntiDisappearingRuntime() { }

    /** Older Plus builds use w0 (active MessageObject), k4() and D0 (close callback). */
    public static void runSecretMediaCloseCallback(Object viewer, Runnable callback) {
        run(viewer, callback, "w0", "k4", "Legacy Plus");
    }

    /** Plus 13.4.3.0 profile currently uses w0 and t5(). */
    public static void runPlus13430SecretMediaCloseCallback(Object viewer, Runnable callback) {
        run(viewer, callback, "w0", "t5", "Plus 13.4.3.0");
    }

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
        boolean secretMedia = isSecretMedia(viewer, messageFieldName, classifierMethodName, profile);
        android.util.Log.i(TAG, profile + " expiry callback classification=" + secretMedia
                + " viewer=" + (viewer == null ? "null" : viewer.getClass().getName()));
        if (secretMedia) {
            android.util.Log.i(TAG, "Suppressed " + profile + " expiry callback");
            return;
        }
        android.util.Log.w(TAG, profile + " expiry callback allowed to run; active message was not classified as expiring media");
        callback.run();
    }

    private static boolean isSecretMedia(Object viewer, String messageFieldName,
                                         String classifierMethodName, String profile) {
        if (viewer == null) {
            android.util.Log.w(TAG, profile + " viewer was null during expiry classification");
            return false;
        }
        try {
            Field messageField = findField(viewer.getClass(), messageFieldName);
            if (messageField == null) {
                android.util.Log.w(TAG, profile + " active message field not found: "
                        + viewer.getClass().getName() + "." + messageFieldName);
                return false;
            }
            Object message = messageField.get(viewer);
            if (message == null) {
                android.util.Log.w(TAG, profile + " active MessageObject was null in " + messageFieldName);
                return false;
            }
            Method classifier = findMethod(message.getClass(), classifierMethodName);
            if (classifier == null) {
                android.util.Log.w(TAG, profile + " timed-media classifier not found: "
                        + message.getClass().getName() + "." + classifierMethodName);
                return false;
            }
            classifier.setAccessible(true);
            boolean result = Boolean.TRUE.equals(classifier.invoke(message));
            android.util.Log.i(TAG, profile + " classifier " + message.getClass().getName()
                    + "." + classifierMethodName + " returned " + result);
            return result;
        } catch (Throwable error) {
            android.util.Log.e(TAG, profile + " could not classify expiring media", error);
            return false;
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
