package com.extend.smart_inventory_cold_chain.notification;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.extend.smart_inventory_cold_chain.R;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.ui.activities.MainActivity;

/**
 * Local notification helper for temperature excursion stages.
 * Fires once per (eventId, stage) pair and gracefully handles denied notification permission.
 */
public final class AlertNotificationHelper {
    private static final String CHANNEL_ID = "sensor";
    private static final String PREF_ALERTS = "alerts";

    private AlertNotificationHelper() {}

    public static void notifyStageIfNeeded(Context context, TemperatureEvent activeEvent,
                                           SensorReading latestReading, int quality) {
        if (quality < ColdChainRules.STAGE_WASPADA || quality > ColdChainRules.STAGE_RUSAK
                || activeEvent == null || latestReading == null) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null || !manager.areNotificationsEnabled()) {
            return;
        }

        String eventId = activeEvent.getId();
        String key = eventId + "." + quality;
        SharedPreferences sent = context.getSharedPreferences(PREF_ALERTS, Context.MODE_PRIVATE);
        if (sent.contains(key)) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.channel),
                    NotificationManager.IMPORTANCE_HIGH
            );
            manager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(context, MainActivity.class)
                .putExtra("event", eventId)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openIntent = PendingIntent.getActivity(
                context,
                eventId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        try {
            manager.notify(
                    eventId,
                    1,
                    new NotificationCompat.Builder(context, CHANNEL_ID)
                            .setSmallIcon(R.drawable.ic_snow)
                            .setContentTitle(ColdChainRules.STAGES[quality] + " · " + eventId)
                            .setContentText(latestReading.getTemp() + " °C · Periksa gudang")
                            .setContentIntent(openIntent)
                            .setAutoCancel(true)
                            .build()
            );
            sent.edit().putBoolean(key, true).apply();
        } catch (SecurityException ignored) {
            // Permission denied by user; fail gracefully without crashing.
        }
    }

    public static void clearAll(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.cancelAll();
        }
    }
}
