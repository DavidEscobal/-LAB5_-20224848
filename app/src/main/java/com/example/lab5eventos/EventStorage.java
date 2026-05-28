package com.example.lab5eventos;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

public class EventStorage {
    private static final String PREF_NAME = "event_preferences";
    private static final String KEY_EVENTS = "events_json";

    private EventStorage() {
    }

    public static List<Event> loadEvents(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String json = preferences.getString(KEY_EVENTS, "[]");
        List<Event> events = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                events.add(Event.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
            preferences.edit().putString(KEY_EVENTS, "[]").apply();
        }
        return events;
    }

    public static void saveEvents(Context context, List<Event> events) {
        JSONArray array = new JSONArray();
        for (Event event : events) {
            try {
                array.put(event.toJson());
            } catch (JSONException ignored) {
            }
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EVENTS, array.toString())
                .apply();
    }

    public static Event findById(List<Event> events, String eventId) {
        if (eventId == null) {
            return null;
        }
        for (Event event : events) {
            if (event.getId().equals(eventId)) {
                return event;
            }
        }
        return null;
    }
}
