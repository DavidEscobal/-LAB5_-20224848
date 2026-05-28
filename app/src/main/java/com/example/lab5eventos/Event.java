package com.example.lab5eventos;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.UUID;

public class Event {
    public static final String PERIOD_ONCE = "ONCE";
    public static final String PERIOD_ANNUAL = "ANNUAL";

    private final String id;
    private String name;
    private int year;
    private int month;
    private int day;
    private int hour;
    private int minute;
    private boolean hasTime;
    private String periodicity;
    private int notificationLeadDays;

    public Event(String name, int year, int month, int day, int hour, int minute,
                 boolean hasTime, String periodicity, int notificationLeadDays) {
        this(UUID.randomUUID().toString(), name, year, month, day, hour, minute,
                hasTime, periodicity, notificationLeadDays);
    }

    public Event(String id, String name, int year, int month, int day, int hour, int minute,
                 boolean hasTime, String periodicity, int notificationLeadDays) {
        this.id = id;
        this.name = name;
        this.year = year;
        this.month = month;
        this.day = day;
        this.hour = hour;
        this.minute = minute;
        this.hasTime = hasTime;
        this.periodicity = periodicity;
        this.notificationLeadDays = notificationLeadDays;
    }

    public static Event fromJson(JSONObject object) throws JSONException {
        return new Event(
                object.getString("id"),
                object.getString("name"),
                object.getInt("year"),
                object.getInt("month"),
                object.getInt("day"),
                object.optInt("hour", 9),
                object.optInt("minute", 0),
                object.optBoolean("hasTime", false),
                object.optString("periodicity", PERIOD_ONCE),
                object.optInt("notificationLeadDays", 1)
        );
    }

    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("name", name);
        object.put("year", year);
        object.put("month", month);
        object.put("day", day);
        object.put("hour", hour);
        object.put("minute", minute);
        object.put("hasTime", hasTime);
        object.put("periodicity", periodicity);
        object.put("notificationLeadDays", notificationLeadDays);
        return object;
    }

    public LocalDate getOriginalDate() {
        return LocalDate.of(year, month, dayForYear(year));
    }

    public LocalDateTime getOriginalDateTime() {
        return LocalDateTime.of(getOriginalDate(), getEventTime());
    }

    public LocalDateTime getNextOccurrenceAfter(LocalDateTime reference) {
        if (isAnnual()) {
            for (int candidateYear = reference.getYear(); candidateYear <= reference.getYear() + 5; candidateYear++) {
                LocalDateTime candidate = occurrenceInYear(candidateYear);
                if (!candidate.isBefore(reference)) {
                    return candidate;
                }
            }
            return occurrenceInYear(reference.getYear() + 1);
        }
        return getOriginalDateTime();
    }

    public LocalDateTime getNextOccurrenceFromDate(LocalDate selectedDate) {
        LocalDateTime startOfSelectedDate = selectedDate.atStartOfDay();
        if (isAnnual()) {
            return getNextOccurrenceAfter(startOfSelectedDate);
        }
        LocalDateTime original = getOriginalDateTime();
        return original.toLocalDate().isBefore(selectedDate) ? null : original;
    }

    public LocalDateTime getNextNotificationTimeAfter(LocalDateTime reference) {
        if (isAnnual()) {
            for (int candidateYear = reference.getYear(); candidateYear <= reference.getYear() + 6; candidateYear++) {
                LocalDateTime notificationDateTime = occurrenceInYear(candidateYear)
                        .minusDays(notificationLeadDays);
                if (notificationDateTime.isAfter(reference)) {
                    return notificationDateTime;
                }
            }
            return null;
        }

        LocalDateTime notificationDateTime = getOriginalDateTime().minusDays(notificationLeadDays);
        return notificationDateTime.isAfter(reference) ? notificationDateTime : null;
    }

    public LocalDateTime occurrenceInYear(int candidateYear) {
        LocalDate date = LocalDate.of(candidateYear, month, dayForYear(candidateYear));
        return LocalDateTime.of(date, getEventTime());
    }

    public boolean occursInMonth(YearMonth yearMonth) {
        if (isAnnual()) {
            return month == yearMonth.getMonthValue();
        }
        return year == yearMonth.getYear() && month == yearMonth.getMonthValue();
    }

    public boolean occursOnDate(LocalDate date) {
        if (isAnnual()) {
            return month == date.getMonthValue() && dayForYear(date.getYear()) == date.getDayOfMonth();
        }
        return getOriginalDate().equals(date);
    }

    public boolean isAnnual() {
        return PERIOD_ANNUAL.equals(periodicity);
    }

    private LocalTime getEventTime() {
        return LocalTime.of(hour, minute);
    }

    private int dayForYear(int candidateYear) {
        int maxDay = YearMonth.of(candidateYear, month).lengthOfMonth();
        return Math.min(day, maxDay);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getYear() {
        return year;
    }

    public int getMonth() {
        return month;
    }

    public int getDay() {
        return day;
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }

    public boolean hasTime() {
        return hasTime;
    }

    public String getPeriodicity() {
        return periodicity;
    }

    public int getNotificationLeadDays() {
        return notificationLeadDays;
    }

    public void updateFrom(Event other) {
        this.name = other.name;
        this.year = other.year;
        this.month = other.month;
        this.day = other.day;
        this.hour = other.hour;
        this.minute = other.minute;
        this.hasTime = other.hasTime;
        this.periodicity = other.periodicity;
        this.notificationLeadDays = other.notificationLeadDays;
    }
}
