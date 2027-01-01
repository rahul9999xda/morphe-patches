package app.template.extension.telegram;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bounded, privacy-conscious persistent diagnostics for Morphe runtime integrations.
 *
 * Events are written asynchronously to private app storage and mirrored to logcat.
 * No message bodies, chat titles, phone numbers, file contents or credentials should
 * be passed as event details. Uncaught exceptions are captured before delegating to
 * Android's original process handler.
 */
public final class MorpheDiagnostics {
    private static final String TAG = "MorpheDiagnostics";
    private static final long MAX_FILE_BYTES = 2L * 1024L * 1024L;
    private static final int MAX_QUEUE = 512;
    private static final Object FILE_LOCK = new Object();
    private static final AtomicBoolean HANDLER_INSTALLED = new AtomicBoolean(false);
    private static final AtomicLong DROPPED = new AtomicLong();
    private static volatile Context applicationContext;
    private static volatile Thread.UncaughtExceptionHandler previousHandler;

    private static final ThreadPoolExecutor WRITER = new ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(MAX_QUEUE),
            new ThreadFactory() {
                @Override public Thread newThread(Runnable task) {
                    Thread thread = new Thread(task, "Morphe-Diagnostics");
                    thread.setDaemon(true);
                    return thread;
                }
            }, new RejectedExecutionHandler() {
                @Override public void rejectedExecution(Runnable task, ThreadPoolExecutor executor) {
                    DROPPED.incrementAndGet();
                }
            });

    private MorpheDiagnostics() {}

    public static void install(Context context, String component) {
        if (context == null) return;
        applicationContext = context.getApplicationContext();
        if (!HANDLER_INSTALLED.compareAndSet(false, true)) return;

        Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        previousHandler = old;
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            String detail = "thread=" + thread.getName() + "; " + throwableSummary(error);
            appendDirect("FATAL", "process", "uncaught-exception", "FAILED", detail);
            if (old != null) old.uncaughtException(thread, error);
            else Log.e(TAG, detail);
        });

        String version = "unknown";
        try {
            PackageInfo info = applicationContext.getPackageManager()
                    .getPackageInfo(applicationContext.getPackageName(), 0);
            version = info.versionName == null ? "unknown" : info.versionName;
        } catch (Throwable ignored) {}
        record(component, "diagnostics-installed", "OK",
                "package=" + applicationContext.getPackageName()
                        + "; version=" + version
                        + "; sdk=" + Build.VERSION.SDK_INT
                        + "; device=" + Build.MANUFACTURER + "/" + Build.MODEL);
    }

    public static void record(String component, String stage, String outcome, String detail) {
        String line = format("INFO", component, stage, outcome, detail);
        Log.i(TAG, line);
        enqueue(line);
    }

    public static void warning(String component, String stage, String detail) {
        String line = format("WARN", component, stage, "WARNING", detail);
        Log.w(TAG, line);
        enqueue(line);
    }

    public static void failure(String component, String stage, Throwable error) {
        String detail = throwableSummary(error);
        String line = format("ERROR", component, stage, "FAILED", detail);
        Log.e(TAG, line, error);
        enqueue(line);
    }

    /** Writes the current and rotated diagnostics to a caller-owned SAF/document stream. */
    public static void copyTo(OutputStream destination) throws IOException {
        if (destination == null) throw new IOException("Diagnostics destination is unavailable");
        CountDownLatch flushed = new CountDownLatch(1);
        try {
            WRITER.execute(flushed::countDown);
            flushed.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while flushing diagnostics", interrupted);
        } catch (RuntimeException rejected) {
            // The queue may be saturated; the already persisted portion remains exportable.
        }

        Context context = applicationContext;
        if (context == null) throw new IOException("Morphe diagnostics are not initialized");
        File directory = new File(context.getFilesDir(), "morphe-diagnostics");
        File[] files = new File[] {
                new File(directory, "diagnostics.2.log"),
                new File(directory, "diagnostics.1.log"),
                new File(directory, "diagnostics.log")
        };
        byte[] buffer = new byte[8192];
        boolean found = false;
        synchronized (FILE_LOCK) {
            for (File file : files) {
                if (!file.isFile()) continue;
                found = true;
                destination.write(("\\n===== " + file.getName() + " =====\\n")
                        .getBytes(StandardCharsets.UTF_8));
                try (FileInputStream input = new FileInputStream(file)) {
                    int count;
                    while ((count = input.read(buffer)) != -1) destination.write(buffer, 0, count);
                }
            }
        }
        if (!found) destination.write("No diagnostics have been recorded yet.\\n".getBytes(StandardCharsets.UTF_8));
        destination.flush();
    }

    public static long droppedEventCount() {
        return DROPPED.get();
    }

    private static void enqueue(String line) {
        try {
            WRITER.execute(() -> appendDirectLine(line));
        } catch (RuntimeException rejected) {
            DROPPED.incrementAndGet();
        }
    }

    private static String format(String level, String component, String stage, String outcome, String detail) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US)
                .format(new Date());
        Thread thread = Thread.currentThread();
        return timestamp + "\t" + safe(level) + "\t" + safe(component) + "\t"
                + safe(stage) + "\t" + safe(outcome) + "\tthread=" + safe(thread.getName())
                + "\t" + safe(detail);
    }

    private static String safe(String value) {
        if (value == null) return "";
        String clean = value.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ')
                .replace('|', '/');
        return clean.length() > 1200 ? clean.substring(0, 1200) : clean;
    }

    private static String throwableSummary(Throwable error) {
        if (error == null) return "exception=null";
        StringBuilder result = new StringBuilder("exception=").append(error.getClass().getName());
        Throwable current = error.getCause();
        int causes = 0;
        while (current != null && causes++ < 3) {
            result.append("; cause=").append(current.getClass().getName());
            current = current.getCause();
        }
        StackTraceElement[] frames = error.getStackTrace();
        int limit = Math.min(frames == null ? 0 : frames.length, 18);
        for (int i = 0; i < limit; i++) result.append("; at=").append(frames[i].toString());
        return result.toString();
    }

    private static void appendDirect(String level, String component, String stage, String outcome, String detail) {
        appendDirectLine(format(level, component, stage, outcome, detail));
    }

    private static void appendDirectLine(String line) {
        Context context = applicationContext;
        if (context == null) return;
        synchronized (FILE_LOCK) {
            try {
                File directory = new File(context.getFilesDir(), "morphe-diagnostics");
                if (!directory.exists() && !directory.mkdirs()) return;
                File current = new File(directory, "diagnostics.log");
                if (current.exists() && current.length() >= MAX_FILE_BYTES) rotate(directory);
                try (FileOutputStream output = new FileOutputStream(current, true)) {
                    output.write(line.getBytes(StandardCharsets.UTF_8));
                    output.write('\n');
                    output.flush();
                }
            } catch (IOException error) {
                Log.e(TAG, "Could not persist diagnostic event", error);
            }
        }
    }

    private static void rotate(File directory) {
        File oldest = new File(directory, "diagnostics.2.log");
        File previous = new File(directory, "diagnostics.1.log");
        File current = new File(directory, "diagnostics.log");
        if (oldest.exists()) oldest.delete();
        if (previous.exists()) previous.renameTo(oldest);
        if (current.exists()) current.renameTo(previous);
    }
}
