package com.scholiq.activity.common.timetable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.TimeTable;

import java.util.List;

public class ViewTimeTableAdapter extends RecyclerView.Adapter<ViewTimeTableAdapter.TimeTableViewHolder> {

    private List<TimeTable> timeTableList;

    public ViewTimeTableAdapter(List<TimeTable> timeTableList) {
        this.timeTableList = timeTableList;
    }

    @NonNull
    @Override
    public TimeTableViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_view_time_table, parent, false);
        return new TimeTableViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimeTableViewHolder holder, int position) {
        TimeTable timeTable = timeTableList.get(position);

        holder.tvClassSectionTeacher.setText("Class: " + timeTable.getClassName() +
                " - Section: " + timeTable.getSection() + " - Teacher: " + timeTable.getTeacher());
        holder.tvDaySubject.setText("Day: " + timeTable.getDay() + " - Subject: " + timeTable.getSubject());
        holder.tvPeriodTime.setText("Period: " + timeTable.getPeriods() +
                " - Time From: " + timeTable.getTimeFrom() + " - Time To: " + timeTable.getTimeTo());
        holder.tvTask.setText("Task: " + timeTable.getTask());
    }

    @Override
    public int getItemCount() {
        return timeTableList.size();
    }

    public static class TimeTableViewHolder extends RecyclerView.ViewHolder {

        TextView tvClassSectionTeacher, tvDaySubject, tvPeriodTime, tvTask;

        public TimeTableViewHolder(@NonNull View itemView) {
            super(itemView);
            tvClassSectionTeacher = itemView.findViewById(R.id.tv_class_section_teacher);
            tvDaySubject = itemView.findViewById(R.id.tv_day_subject);
            tvPeriodTime = itemView.findViewById(R.id.tv_period_time);
            tvTask = itemView.findViewById(R.id.tv_task);
        }
    }
}
