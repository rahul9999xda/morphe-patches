package app.template.extension.telegram;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

/**
 * User-visible keep-alive for the Telegram in-process forwarding listener.
 *
 * Forwarding remains handled by MorpheForwardingRuntime's existing Telegram
 * NotificationCenter observer and coordinator. This service only keeps the
 * host process eligible for background execution while automation is enabled.
 */
public final class MorpheForwardingKeepAliveService extends Service {
    private static final String CHANNEL_ID = "morphe_forwarding_automation";
    private static final int NOTIFICATION_ID = 73441;

    @Override public void onCreate() {
        super.onCreate();
        MorpheDiagnostics.install(this, "keep-alive-service");
        MorpheDiagnostics.record("keep-alive-service", "on-create", "OK", "Forwarding keep-alive service created");
        createNotificationChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        SharedPreferencesForwardingRuleStore store =
                new SharedPreferencesForwardingRuleStore(getApplicationContext());
        if (!store.isEnabled()) {
            MorpheDiagnostics.record("keep-alive-service", "on-start", "DISABLED", "Automation is disabled");
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        Notification notification = buildNotification();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
            Log.i("MorpheForwarding", "Foreground automation service started");
            MorpheDiagnostics.record("keep-alive-service", "foreground-start", "OK", "Foreground service active");
            store.setRuntimeStatus("Background automation service is running");
            return START_STICKY;
        } catch (Throwable error) {
            Log.e("MorpheForwarding", "Could not enter foreground for automation service", error);
            MorpheDiagnostics.failure("keep-alive-service", "foreground-start", error);
            store.setRuntimeStatus("Background service failed: "
                    + error.getClass().getSimpleName() + ": " + error.getMessage());
            stopSelf(startId);
            return START_NOT_STICKY;
        }
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Morphe message automation", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Keeps enabled Telegram forwarding automation running in the background");
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("Morphe message automation")
                .setContentText("Automatic forwarding is active in the background")
                .setCategory(Notification.CATEGORY_SERVICE)
                .setOngoing(true)
                .setShowWhen(false);
        return builder.build();
    }
}
