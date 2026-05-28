package com.example.lab5eventos;

import static android.Manifest.permission.POST_NOTIFICATIONS;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.util.List;

public class NotificationReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationScheduler.createNotificationChannels(context);

        String eventId = intent.getStringExtra(NotificationScheduler.EXTRA_EVENT_ID);
        String eventName = intent.getStringExtra(NotificationScheduler.EXTRA_EVENT_NAME);
        String eventDate = intent.getStringExtra(NotificationScheduler.EXTRA_EVENT_DATE);
        String periodicity = intent.getStringExtra(NotificationScheduler.EXTRA_PERIODICITY);

        String channelId = Event.PERIOD_ANNUAL.equals(periodicity)
                ? NotificationScheduler.CHANNEL_ANNUAL
                : NotificationScheduler.CHANNEL_ONCE;

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                eventId == null ? 0 : eventId.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_event)
                .setContentTitle("Recordatorio: " + eventName)
                .setContentText("El evento sera el " + eventDate)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(Event.PERIOD_ANNUAL.equals(periodicity)
                        ? NotificationCompat.PRIORITY_HIGH
                        : NotificationCompat.PRIORITY_DEFAULT);

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ActivityCompat.checkSelfPermission(context, POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context)
                    .notify(eventId == null ? 1 : eventId.hashCode(), builder.build());
        }

        rescheduleAnnualEvent(context, eventId, periodicity);
    }

    private void rescheduleAnnualEvent(Context context, String eventId, String periodicity) {
        if (!Event.PERIOD_ANNUAL.equals(periodicity) || eventId == null) {
            return;
        }
        List<Event> events = EventStorage.loadEvents(context);
        Event event = EventStorage.findById(events, eventId);
        if (event != null) {
            NotificationScheduler.scheduleEvent(context, event);
        }
    }
}
