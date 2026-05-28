package com.example.lab5eventos;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

public class NotificationScheduler {
    public static final String CHANNEL_ANNUAL = "eventos_anuales";
    public static final String CHANNEL_ONCE = "eventos_unicos";
    public static final String EXTRA_EVENT_ID = "extra_event_id";
    public static final String EXTRA_EVENT_NAME = "extra_event_name";
    public static final String EXTRA_EVENT_DATE = "extra_event_date";
    public static final String EXTRA_PERIODICITY = "extra_periodicity";

    private NotificationScheduler() {
    }

    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);

            NotificationChannel annualChannel = new NotificationChannel(
                    CHANNEL_ANNUAL,
                    "Eventos anuales",
                    NotificationManager.IMPORTANCE_HIGH
            );
            annualChannel.setDescription("Recordatorios de eventos con periodicidad anual");

            NotificationChannel onceChannel = new NotificationChannel(
                    CHANNEL_ONCE,
                    "Eventos unicos",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            onceChannel.setDescription("Recordatorios de eventos de unica vez");

            notificationManager.createNotificationChannel(annualChannel);
            notificationManager.createNotificationChannel(onceChannel);
        }
    }

    public static void scheduleEvent(Context context, Event event) {
        cancelEvent(context, event);

        LocalDateTime triggerDateTime = event.getNextNotificationTimeAfter(LocalDateTime.now());
        if (triggerDateTime == null) {
            return;
        }

        long triggerMillis = triggerDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        String eventDate = EventText.formatDate(event, triggerDateTime.plusDays(event.getNotificationLeadDays()));
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = pendingIntentForEvent(context, event, eventDate, PendingIntent.FLAG_UPDATE_CURRENT);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent);
        }
    }

    public static void cancelEvent(Context context, Event event) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = pendingIntentForEvent(context, event, EventText.eventDateForNotification(event), PendingIntent.FLAG_NO_CREATE);
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }

    public static void scheduleAll(Context context) {
        List<Event> events = EventStorage.loadEvents(context);
        for (Event event : events) {
            scheduleEvent(context, event);
        }
    }

    private static PendingIntent pendingIntentForEvent(Context context, Event event, String eventDate, int flag) {
        Intent intent = new Intent(context, NotificationReceiver.class);
        intent.putExtra(EXTRA_EVENT_ID, event.getId());
        intent.putExtra(EXTRA_EVENT_NAME, event.getName());
        intent.putExtra(EXTRA_EVENT_DATE, eventDate);
        intent.putExtra(EXTRA_PERIODICITY, event.getPeriodicity());

        int immutableFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0;
        return PendingIntent.getBroadcast(context, event.getId().hashCode(), intent, flag | immutableFlag);
    }
}
