package com.example.lab5eventos;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements EventAdapter.Listener {
    private static final int NOTIFICATION_PERMISSION_REQUEST = 101;

    private final Locale spanishLocale = new Locale("es", "PE");
    private final DateTimeFormatter titleDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US);

    private EventAdapter eventsAdapter;
    private EventAdapter selectedEventsAdapter;
    private List<Event> events = new ArrayList<>();
    private YearMonth currentMonth = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();

    private TextView emptyEventsText;
    private TextView emptySelectedEventsText;
    private TextView monthText;
    private TextView selectedDayTitleText;
    private GridLayout calendarGrid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NotificationScheduler.createNotificationChannels(this);
        askNotificationPermission();

        Button addEventButton = findViewById(R.id.addEventButton);
        Button previousMonthButton = findViewById(R.id.previousMonthButton);
        Button nextMonthButton = findViewById(R.id.nextMonthButton);
        RecyclerView eventsRecyclerView = findViewById(R.id.eventsRecyclerView);
        RecyclerView selectedEventsRecyclerView = findViewById(R.id.selectedEventsRecyclerView);

        emptyEventsText = findViewById(R.id.emptyEventsText);
        emptySelectedEventsText = findViewById(R.id.emptySelectedEventsText);
        monthText = findViewById(R.id.monthText);
        selectedDayTitleText = findViewById(R.id.selectedDayTitleText);
        calendarGrid = findViewById(R.id.calendarGrid);

        eventsAdapter = new EventAdapter(this);
        selectedEventsAdapter = new EventAdapter(this);
        eventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        eventsRecyclerView.setNestedScrollingEnabled(false);
        eventsRecyclerView.setAdapter(eventsAdapter);
        selectedEventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        selectedEventsRecyclerView.setNestedScrollingEnabled(false);
        selectedEventsRecyclerView.setAdapter(selectedEventsAdapter);

        addEventButton.setOnClickListener(view -> openForm(null));
        previousMonthButton.setOnClickListener(view -> {
            currentMonth = currentMonth.minusMonths(1);
            selectedDate = currentMonth.atDay(1);
            refreshCalendar();
            refreshSelectedEvents();
        });
        nextMonthButton.setOnClickListener(view -> {
            currentMonth = currentMonth.plusMonths(1);
            selectedDate = currentMonth.atDay(1);
            refreshCalendar();
            refreshSelectedEvents();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshEvents();
    }

    @Override
    public void onEdit(Event event) {
        openForm(event.getId());
    }

    @Override
    public void onDelete(Event event) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar evento")
                .setMessage("Se eliminara el recordatorio seleccionado.")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    NotificationScheduler.cancelEvent(this, event);
                    events.removeIf(item -> item.getId().equals(event.getId()));
                    EventStorage.saveEvents(this, events);
                    refreshEvents();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void openForm(String eventId) {
        Intent intent = new Intent(this, EventFormActivity.class);
        if (eventId != null) {
            intent.putExtra(EventFormActivity.EXTRA_EVENT_ID, eventId);
        }
        startActivity(intent);
    }

    private void refreshEvents() {
        events = EventStorage.loadEvents(this);
        events.sort(Comparator.comparing(event -> event.getNextOccurrenceAfter(LocalDateTime.now())));
        eventsAdapter.submitList(events);
        emptyEventsText.setVisibility(events.isEmpty() ? View.VISIBLE : View.GONE);
        refreshCalendar();
        refreshSelectedEvents();
    }

    private void refreshCalendar() {
        calendarGrid.removeAllViews();
        monthText.setText(formatMonth(currentMonth));
        addWeekHeader();

        LocalDate firstDay = currentMonth.atDay(1);
        int leadingEmptyCells = firstDay.getDayOfWeek().getValue() - 1;
        for (int i = 0; i < leadingEmptyCells; i++) {
            addCalendarCell("", null, false, false, false);
        }

        for (int day = 1; day <= currentMonth.lengthOfMonth(); day++) {
            LocalDate date = currentMonth.atDay(day);
            boolean hasAnnual = false;
            boolean hasOnce = false;
            for (Event event : events) {
                if (event.occursOnDate(date)) {
                    if (event.isAnnual()) {
                        hasAnnual = true;
                    } else {
                        hasOnce = true;
                    }
                }
            }
            addCalendarCell(String.valueOf(day), date, hasAnnual, hasOnce, date.equals(selectedDate));
        }
    }

    private void refreshSelectedEvents() {
        selectedDayTitleText.setText("Eventos desde " + selectedDate.format(titleDateFormatter));
        List<Event> filtered = new ArrayList<>();
        for (Event event : events) {
            if (event.getNextOccurrenceFromDate(selectedDate) != null) {
                filtered.add(event);
            }
        }
        filtered.sort(Comparator.comparing(event -> event.getNextOccurrenceFromDate(selectedDate)));
        selectedEventsAdapter.submitList(filtered);
        emptySelectedEventsText.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void addWeekHeader() {
        String[] weekdays = {"L", "M", "M", "J", "V", "S", "D"};
        for (String weekday : weekdays) {
            TextView textView = new TextView(this);
            textView.setText(weekday);
            textView.setGravity(Gravity.CENTER);
            textView.setTypeface(Typeface.DEFAULT_BOLD);
            textView.setTextColor(getColor(R.color.muted));
            GridLayout.LayoutParams params = calendarParams(32);
            textView.setLayoutParams(params);
            calendarGrid.addView(textView);
        }
    }

    private void addCalendarCell(String text, LocalDate date, boolean hasAnnual, boolean hasOnce, boolean selected) {
        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setGravity(Gravity.CENTER);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextSize(15);

        if (date != null) {
            textView.setTextColor((hasAnnual || hasOnce) ? getColor(android.R.color.white) : getColor(R.color.ink));
            textView.setBackground(calendarBackground(hasAnnual, hasOnce, selected));
            textView.setOnClickListener(view -> {
                selectedDate = date;
                refreshCalendar();
                refreshSelectedEvents();
            });
        } else {
            textView.setBackgroundColor(getColor(android.R.color.transparent));
        }

        textView.setLayoutParams(calendarParams(46));
        calendarGrid.addView(textView);
    }

    private GradientDrawable calendarBackground(boolean hasAnnual, boolean hasOnce, boolean selected) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setCornerRadius(dp(8));
        if (hasAnnual && hasOnce) {
            drawable.setColor(getColor(R.color.both));
        } else if (hasAnnual) {
            drawable.setColor(getColor(R.color.annual));
        } else if (hasOnce) {
            drawable.setColor(getColor(R.color.unique));
        } else {
            drawable.setColor(getColor(R.color.surface));
        }

        if (selected) {
            drawable.setStroke(dp(2), getColor(R.color.primary));
        } else {
            drawable.setStroke(dp(1), getColor(R.color.stroke));
        }
        return drawable;
    }

    private GridLayout.LayoutParams calendarParams(int heightDp) {
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = dp(heightDp);
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        params.setMargins(dp(2), dp(2), dp(2), dp(2));
        return params;
    }

    private String formatMonth(YearMonth yearMonth) {
        String monthName = yearMonth.getMonth().getDisplayName(TextStyle.FULL, spanishLocale);
        return monthName.substring(0, 1).toUpperCase(spanishLocale) + monthName.substring(1) + " " + yearMonth.getYear();
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_DENIED) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_REQUEST
            );
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
