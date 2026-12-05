package app.template.extension.telegram;

import java.lang.reflect.Method;

/**
 * Runtime bridge for current Plus SecretMediaViewer close callbacks.
 *
 * Keeping the classifier invocation in Java avoids assembling a branch-heavy
 * inline-smali replacement at the call site. If the expected classifier cannot
 * be resolved, preserve Telegram's original expiry behavior by running callback.
 */
public final class MorpheAntiDisappearingRuntime {
    private static final String TAG = "MorpheAntiDisappearing";

    private MorpheAntiDisappearingRuntime() { }

    public static void runExpiryCallback(Object message, Runnable callback, String classifierName) {
        if (callback == null) return;
        try {
            if (message != null && classifierName != null && !classifierName.isEmpty()) {
                Method classifier = findNoArgMethod(message.getClass(), classifierName);
                if (classifier != null) {
                    Object result = classifier.invoke(message);
                    if (Boolean.TRUE.equals(result)) {
                        android.util.Log.i(TAG, "Preserved secret media; skipped expiry callback");
                        return;
                    }
                } else {
                    android.util.Log.w(TAG, "Secret-media classifier not found: " + classifierName);
                }
            }
        } catch (Throwable error) {
            android.util.Log.w(TAG, "Could not classify media; preserving original callback behavior", error);
        }
        callback.run();
    }

    private static Method findNoArgMethod(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null) {
            try {
                Method method = current.getDeclaredMethod(name);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            } catch (Throwable error) {
                return null;
            }
        }
        return null;
    }
}
