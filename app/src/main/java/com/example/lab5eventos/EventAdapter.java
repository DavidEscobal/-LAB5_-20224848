package com.example.lab5eventos;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {
    public interface Listener {
        void onEdit(Event event);

        void onDelete(Event event);
    }

    private final List<Event> events = new ArrayList<>();
    private final Listener listener;

    public EventAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<Event> newEvents) {
        events.clear();
        events.addAll(newEvents);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event event = events.get(position);
        LocalDateTime occurrence = event.getNextOccurrenceAfter(LocalDateTime.now());

        holder.nameText.setText(event.getName());
        holder.dateText.setText("Fecha: " + EventText.formatDate(event, occurrence));
        holder.remainingText.setText("Tiempo restante: " + EventText.remaining(event));
        holder.detailText.setText(EventText.periodicity(event) + " - " + EventText.notificationLead(event));

        int color = event.isAnnual()
                ? holder.itemView.getContext().getColor(R.color.annual)
                : holder.itemView.getContext().getColor(R.color.unique);
        holder.periodIndicator.setBackgroundColor(color);

        holder.editButton.setOnClickListener(view -> listener.onEdit(event));
        holder.deleteButton.setOnClickListener(view -> listener.onDelete(event));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        View periodIndicator;
        TextView nameText;
        TextView dateText;
        TextView remainingText;
        TextView detailText;
        Button editButton;
        Button deleteButton;

        EventViewHolder(@NonNull View itemView) {
            super(itemView);
            periodIndicator = itemView.findViewById(R.id.periodIndicator);
            nameText = itemView.findViewById(R.id.nameText);
            dateText = itemView.findViewById(R.id.dateText);
            remainingText = itemView.findViewById(R.id.remainingText);
            detailText = itemView.findViewById(R.id.detailText);
            editButton = itemView.findViewById(R.id.editButton);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }
    }
}
