package com.scholiq.activity.common.calendar;

import static com.scholiq.utils.MainUtils.dateFormat;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.textview.MaterialTextView;
import com.scholiq.R;
import com.scholiq.dto.CalendarHolidayEvent;

import java.util.List;

public class EventsAdapter extends RecyclerView.Adapter<EventsAdapter.EventViewHolder> {

    private List<CalendarHolidayEvent> events;

    public EventsAdapter(List<CalendarHolidayEvent> events) {
        this.events = events;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.event_item, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        CalendarHolidayEvent event = events.get(position);
        holder.bind(event);
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    public void updateEvents(List<CalendarHolidayEvent> newEvents) {
        this.events.clear();
        this.events.addAll(newEvents);
        notifyDataSetChanged();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        private final MaterialTextView eventTitle;
        private final MaterialTextView startDate;
        private final MaterialTextView endDate;
        private final Chip typeChip;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            eventTitle = itemView.findViewById(R.id.event_title);
            startDate = itemView.findViewById(R.id.start_date);
            endDate = itemView.findViewById(R.id.end_date);
            typeChip = itemView.findViewById(R.id.type);
        }

        public void bind(CalendarHolidayEvent event) {
            eventTitle.setText(event.getTitle());
            
            // Set dates
            startDate.setText(event.getStart() != null ? 
                dateFormat.format(event.getStart()) : 
                itemView.getContext().getString(R.string.no_start_date));
            
            endDate.setText(event.getEnd() != null ? 
                dateFormat.format(event.getEnd()) : 
                itemView.getContext().getString(R.string.no_end_date));

            // Set type chip
            typeChip.setText(event.getType());
            setupChipColor(event.getType());
        }

        private void setupChipColor(String eventType) {
            int chipColor;
            if (eventType == null) {
                chipColor = MaterialColors.getColor(itemView, com.google.android.material.R.attr.colorPrimary);
            } else {
                switch (eventType.toLowerCase()) {
                    case "holiday":
                        chipColor = MaterialColors.getColor(itemView, com.google.android.material.R.attr.colorError);
                        break;
                    case "exam":
                        chipColor = MaterialColors.getColor(itemView, com.google.android.material.R.attr.colorTertiary);
                        break;
                    case "event":
                        chipColor = MaterialColors.getColor(itemView, com.google.android.material.R.attr.colorSecondary);
                        break;
                    default:
                        chipColor = MaterialColors.getColor(itemView, com.google.android.material.R.attr.colorPrimary);
                        break;
                }
            }
            typeChip.setChipBackgroundColor(ColorStateList.valueOf(chipColor));
        }
    }
}
