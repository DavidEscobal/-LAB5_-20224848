package com.example.lab5eventos;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class EventText {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.US);

    private EventText() {
    }

    public static String formatDate(Event event, LocalDateTime occurrence) {
        if (event.hasTime()) {
            return occurrence.format(DATE_TIME_FORMATTER);
        }
        return occurrence.toLocalDate().format(DATE_FORMATTER);
    }

    public static String formatOriginalDate(Event event) {
        return formatDate(event, event.getOriginalDateTime());
    }

    public static String periodicity(Event event) {
        return event.isAnnual() ? "Anual" : "Unica vez";
    }

    public static String notificationLead(Event event) {
        switch (event.getNotificationLeadDays()) {
            case 7:
                return "1 semana antes";
            case 3:
                return "3 dias antes";
            case 0:
                return "El mismo dia";
            case 1:
            default:
                return "1 dia antes";
        }
    }

    public static String remaining(Event event) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime occurrence = event.getNextOccurrenceAfter(now);
        if (!event.isAnnual() && occurrence.isBefore(now)) {
            return "Vencido";
        }

        Duration duration = Duration.between(now, occurrence);
        long totalHours = Math.max(0, duration.toHours());
        long days = totalHours / 24;
        long hours = totalHours % 24;

        if (days > 0) {
            return days + " dias, " + hours + " horas";
        }

        long minutes = Math.max(0, duration.toMinutes() % 60);
        if (hours > 0) {
            return hours + " horas, " + minutes + " min";
        }
        return minutes + " min";
    }

    public static String eventDateForNotification(Event event) {
        LocalDateTime occurrence = event.getNextOccurrenceAfter(LocalDateTime.now());
        return formatDate(event, occurrence);
    }
}
