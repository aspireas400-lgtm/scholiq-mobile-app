package com.scholiq.activity.student.timetable;


import static com.scholiq.utils.MainUtils.formatTime;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.TimeTable;

import java.util.List;

public class TimeTableAdapter extends RecyclerView.Adapter<TimeTableAdapter.TimeTableViewHolder> {

    private List<TimeTable> timeTableList;

    public TimeTableAdapter(List<TimeTable> timeTableList) {
        this.timeTableList = timeTableList;
    }

    @NonNull
    @Override
    public TimeTableViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_timetable, parent, false);
        return new TimeTableViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimeTableViewHolder holder, int position) {
        TimeTable item = timeTableList.get(position);

        holder.periodTextView.setText(item.getPeriods());
        holder.subjectTextView.setText(item.getSubject());
        holder.teacherTextView.setText(item.getTeacher());
        String from = null;
        String to = null;

        try {
            from = formatTime(item.getTimeFrom());
            to = formatTime(item.getTimeTo());
        }  catch (Exception e) {
            // Catch any other unexpected exceptions
            System.err.println("Unexpected error: " + e.getMessage());
            from = "Error";
            to = "Error";
        }
        holder.timeTextView.setText(
                from + " - " + to
        );
    }

    @Override
    public int getItemCount() {
        return timeTableList.size();
    }

    public static class TimeTableViewHolder extends RecyclerView.ViewHolder {

        TextView periodTextView, subjectTextView, teacherTextView, timeTextView;

        public TimeTableViewHolder(@NonNull View itemView) {
            super(itemView);
            periodTextView = itemView.findViewById(R.id.periodTextView);
            subjectTextView = itemView.findViewById(R.id.subjectTextView);
            teacherTextView = itemView.findViewById(R.id.teacherTextView);
            timeTextView = itemView.findViewById(R.id.timeTextView);
        }
    }
}
