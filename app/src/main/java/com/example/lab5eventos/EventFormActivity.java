package com.example.lab5eventos;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class EventFormActivity extends AppCompatActivity {
    public static final String EXTRA_EVENT_ID = "event_id";

    private static final int[] LEAD_VALUES = {7, 3, 1, 0};
    private static final String[] LEAD_LABELS = {
            "1 semana antes",
            "3 dias antes",
            "1 dia antes",
            "El mismo dia"
    };

    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US);

    private EditText nameEditText;
    private TextView formTitleText;
    private TextView dateText;
    private TextView timeText;
    private CheckBox hasTimeCheckBox;
    private LinearLayout timeRow;
    private RadioButton onceRadioButton;
    private RadioButton annualRadioButton;
    private Spinner leadSpinner;

    private List<Event> events;
    private Event editingEvent;
    private LocalDate selectedDate = LocalDate.now();
    private int selectedHour = 9;
    private int selectedMinute = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_form);

        events = EventStorage.loadEvents(this);
        String eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        editingEvent = EventStorage.findById(events, eventId);

        bindViews();
        setupLeadSpinner();
        setupInitialValues();
        setupListeners();
    }

    private void bindViews() {
        Button backButton = findViewById(R.id.backButton);
        Button dateButton = findViewById(R.id.dateButton);
        Button timeButton = findViewById(R.id.timeButton);
        Button saveButton = findViewById(R.id.saveButton);

        formTitleText = findViewById(R.id.formTitleText);
        nameEditText = findViewById(R.id.nameEditText);
        dateText = findViewById(R.id.dateText);
        timeText = findViewById(R.id.timeText);
        hasTimeCheckBox = findViewById(R.id.hasTimeCheckBox);
        timeRow = findViewById(R.id.timeRow);
        onceRadioButton = findViewById(R.id.onceRadioButton);
        annualRadioButton = findViewById(R.id.annualRadioButton);
        leadSpinner = findViewById(R.id.leadSpinner);

        backButton.setOnClickListener(view -> finish());
        dateButton.setOnClickListener(view -> showDatePicker());
        timeButton.setOnClickListener(view -> showTimePicker());
        saveButton.setOnClickListener(view -> saveEvent());
    }

    private void setupLeadSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, LEAD_LABELS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        leadSpinner.setAdapter(adapter);
    }

    private void setupInitialValues() {
        if (editingEvent == null) {
            formTitleText.setText("Nuevo evento");
            onceRadioButton.setChecked(true);
            leadSpinner.setSelection(indexForLead(1));
        } else {
            formTitleText.setText("Editar evento");
            nameEditText.setText(editingEvent.getName());
            selectedDate = editingEvent.getOriginalDate();
            selectedHour = editingEvent.getHour();
            selectedMinute = editingEvent.getMinute();
            hasTimeCheckBox.setChecked(editingEvent.hasTime());
            onceRadioButton.setChecked(!editingEvent.isAnnual());
            annualRadioButton.setChecked(editingEvent.isAnnual());
            leadSpinner.setSelection(indexForLead(editingEvent.getNotificationLeadDays()));
        }
        refreshDateText();
        refreshTimeText();
        refreshTimeVisibility();
    }

    private void setupListeners() {
        hasTimeCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> refreshTimeVisibility());
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate = LocalDate.of(year, month + 1, dayOfMonth);
                    refreshDateText();
                },
                selectedDate.getYear(),
                selectedDate.getMonthValue() - 1,
                selectedDate.getDayOfMonth()
        );
        dialog.show();
    }

    private void showTimePicker() {
        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    selectedHour = hourOfDay;
                    selectedMinute = minute;
                    hasTimeCheckBox.setChecked(true);
                    refreshTimeText();
                    refreshTimeVisibility();
                },
                selectedHour,
                selectedMinute,
                true
        );
        dialog.show();
    }

    private void saveEvent() {
        String name = nameEditText.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Ingrese el nombre del evento", Toast.LENGTH_SHORT).show();
            return;
        }

        String periodicity = annualRadioButton.isChecked() ? Event.PERIOD_ANNUAL : Event.PERIOD_ONCE;
        int leadDays = LEAD_VALUES[leadSpinner.getSelectedItemPosition()];
        Event updatedEvent = new Event(
                editingEvent == null ? java.util.UUID.randomUUID().toString() : editingEvent.getId(),
                name,
                selectedDate.getYear(),
                selectedDate.getMonthValue(),
                selectedDate.getDayOfMonth(),
                selectedHour,
                selectedMinute,
                hasTimeCheckBox.isChecked(),
                periodicity,
                leadDays
        );

        if (editingEvent == null) {
            events.add(updatedEvent);
        } else {
            NotificationScheduler.cancelEvent(this, editingEvent);
            editingEvent.updateFrom(updatedEvent);
            updatedEvent = editingEvent;
        }

        EventStorage.saveEvents(this, events);
        NotificationScheduler.scheduleEvent(this, updatedEvent);
        Toast.makeText(this, "Evento guardado", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void refreshDateText() {
        dateText.setText(selectedDate.format(dateFormatter));
    }

    private void refreshTimeText() {
        timeText.setText(String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute));
    }

    private void refreshTimeVisibility() {
        timeRow.setVisibility(hasTimeCheckBox.isChecked() ? View.VISIBLE : View.GONE);
    }

    private int indexForLead(int leadDays) {
        for (int i = 0; i < LEAD_VALUES.length; i++) {
            if (LEAD_VALUES[i] == leadDays) {
                return i;
            }
        }
        return 2;
    }
}
