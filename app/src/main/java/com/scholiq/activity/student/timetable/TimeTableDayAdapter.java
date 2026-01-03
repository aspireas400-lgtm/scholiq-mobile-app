package com.scholiq.activity.student.timetable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.TimeTable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TimeTableDayAdapter extends RecyclerView.Adapter<TimeTableDayAdapter.DayViewHolder> {

    private Map<String, List<TimeTable>> dayWiseTimeTable;
    private Map<String, Boolean> expandedStates;

    public TimeTableDayAdapter(Map<String, List<TimeTable>> dayWiseTimeTable) {
        this.dayWiseTimeTable = dayWiseTimeTable;
        expandedStates = new HashMap<>();
        for (String day : dayWiseTimeTable.keySet()) {
            expandedStates.put(day, false);
        }
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_day_timetable, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        String day = (String) dayWiseTimeTable.keySet().toArray()[position];
        List<TimeTable> timeTableForDay = dayWiseTimeTable.get(day);

        holder.dayTextView.setText(day);
        boolean isExpanded = expandedStates.get(day);

        holder.expandCollapseIcon.setImageResource(isExpanded ? R.drawable.ic_expand_less : R.drawable.ic_expand_more);

        holder.expandCollapseIcon.setOnClickListener(v -> {
            expandedStates.put(day, !isExpanded);
            notifyItemChanged(position);
        });

        if (isExpanded) {
            holder.timeTableRecyclerView.setVisibility(View.VISIBLE);
            TimeTableAdapter timeTableAdapter = new TimeTableAdapter(timeTableForDay);
            holder.timeTableRecyclerView.setAdapter(timeTableAdapter);
        } else {
            holder.timeTableRecyclerView.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return dayWiseTimeTable.size();
    }

    public static class DayViewHolder extends RecyclerView.ViewHolder {

        TextView dayTextView;
        ImageView expandCollapseIcon;
        RecyclerView timeTableRecyclerView;

        public DayViewHolder(@NonNull View itemView) {
            super(itemView);
            dayTextView = itemView.findViewById(R.id.dayTextView);
            expandCollapseIcon = itemView.findViewById(R.id.expandCollapseIcon);
            timeTableRecyclerView = itemView.findViewById(R.id.timeTableRecyclerView);
            timeTableRecyclerView.setLayoutManager(new LinearLayoutManager(itemView.getContext()));
        }
    }
}
