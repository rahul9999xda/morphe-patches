package app.template.extension.telegram;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Runtime callbacks used exclusively by the Anti-disappearing media patch.
 * Kept separate from MorpheSettingsEntry so media retention has no dependency
 * on the Morphe Settings UI entry-point class.
 */
public final class TelegramAntiDisappearingRuntime {
    private TelegramAntiDisappearingRuntime() { }

    /** Older Plus builds use w0 (active MessageObject), k4() and D0 (close callback). */
    public static void runSecretMediaCloseCallback(Object viewer, Runnable callback) {
        if (callback == null) return;
        boolean secretMedia = false;
        try {
            if (viewer != null) {
                Field messageField = findField(viewer.getClass(), "w0");
                Object message = messageField == null ? null : messageField.get(viewer);
                if (message != null) {
                    Method classifier = findMethod(message.getClass(), "k4");
                    if (classifier != null) {
                        classifier.setAccessible(true);
                        secretMedia = Boolean.TRUE.equals(classifier.invoke(message));
                    }
                }
            }
        } catch (Throwable error) {
            android.util.Log.e("TelegramAntiDisappearingRuntime",
                    "Could not classify legacy Plus SecretMediaViewer message", error);
        }
        android.util.Log.i("TelegramAntiDisappearingRuntime",
                "Legacy Plus expiry callback classification=" + secretMedia
                        + " viewer=" + (viewer == null ? "null" : viewer.getClass().getName()));
        if (!secretMedia) callback.run();
        else android.util.Log.i("TelegramAntiDisappearingRuntime", "Suppressed legacy Plus expiry callback");
    }

    /** Plus 13.4.3.0 uses w0 and t5() to classify timed and view-once media. */
    public static void runPlus13430SecretMediaCloseCallback(Object viewer, Runnable callback) {
        if (callback == null) return;
        boolean secretMedia = false;
        try {
            if (viewer != null) {
                Field messageField = findField(viewer.getClass(), "w0");
                Object message = messageField == null ? null : messageField.get(viewer);
                if (message != null) {
                    Method classifier = findMethod(message.getClass(), "t5");
                    if (classifier != null) {
                        classifier.setAccessible(true);
                        secretMedia = Boolean.TRUE.equals(classifier.invoke(message));
                    }
                }
            }
        } catch (Throwable error) {
            android.util.Log.e("TelegramAntiDisappearingRuntime",
                    "Could not classify Plus 13.4.3.0 SecretMediaViewer message", error);
        }
        android.util.Log.i("TelegramAntiDisappearingRuntime",
                "Plus 13.4.3.0 expiry callback classification=" + secretMedia
                        + " viewer=" + (viewer == null ? "null" : viewer.getClass().getName()));
        if (!secretMedia) callback.run();
        else android.util.Log.i("TelegramAntiDisappearingRuntime", "Suppressed Plus 13.4.3.0 expiry callback");
    }

    /** Telegram 13.4.4 Android/Web stores the active MessageObject in g0; n5() classifies expiring media. */
    public static void runTelegramSecretMediaCloseCallback(Object viewer, Runnable callback) {
        if (callback == null) return;
        boolean secretMedia = false;
        try {
            if (viewer != null) {
                Field messageField = findField(viewer.getClass(), "g0");
                Object message = messageField == null ? null : messageField.get(viewer);
                if (message != null) {
                    Method classifier = findMethod(message.getClass(), "n5");
                    if (classifier != null) {
                        classifier.setAccessible(true);
                        secretMedia = Boolean.TRUE.equals(classifier.invoke(message));
                    }
                }
            }
        } catch (Throwable error) {
            android.util.Log.e("TelegramAntiDisappearingRuntime",
                    "Could not classify Telegram SecretMediaViewer message", error);
        }
        android.util.Log.i("TelegramAntiDisappearingRuntime",
                "Telegram 13.4.4 expiry callback classification=" + secretMedia
                        + " viewer=" + (viewer == null ? "null" : viewer.getClass().getName()));
        if (!secretMedia) callback.run();
        else android.util.Log.i("TelegramAntiDisappearingRuntime", "Suppressed Telegram 13.4.4 expiry callback");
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
