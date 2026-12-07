package app.template.extension.telegram;

import android.util.Log;

import java.lang.reflect.Method;

/**
 * Runtime compatibility helpers for Plus Messenger.
 *
 * Plus 13.4.3.0 creates its LocationController while holding the jj7.class
 * singleton monitor. Its constructor posts to the main Handler before the
 * monitor is released. During LaunchActivity startup this can deadlock against
 * MessageQueue. This helper waits for the exact monitor to be released before
 * invoking Plus's original gp.o3(Runnable) main-thread scheduler.
 */
public final class MorphePlusRuntime {
    private static final String TAG = "MorphePlusRuntime";

    private MorphePlusRuntime() { }

    public static void deferLocationControllerPost(final Runnable callback) {
        if (callback == null) return;

        final ClassLoader loader = MorphePlusRuntime.class.getClassLoader();
        Thread deferredPost = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Class<?> locationControllerClass = Class.forName("jj7", false, loader);
                    synchronized (locationControllerClass) {
                        // Wait until jj7.f(I) has exited its synchronized singleton
                        // construction block before taking the main MessageQueue lock.
                    }

                    Class<?> schedulerClass = Class.forName("gp", false, loader);
                    Method post = schedulerClass.getDeclaredMethod("o3", Runnable.class);
                    post.setAccessible(true);
                    post.invoke(null, callback);
                } catch (Throwable error) {
                    Log.e(TAG, "Could not post the deferred Plus LocationController callback", error);
                }
            }
        }, "Morphe-Plus-LocationPost");
        deferredPost.setDaemon(true);
        deferredPost.start();
    }
}
