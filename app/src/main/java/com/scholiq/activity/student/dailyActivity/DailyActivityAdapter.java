package com.scholiq.activity.student.dailyActivity;

import static com.scholiq.utils.MainUtils.dateFormat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.DailyTask;

import java.util.List;

public class DailyActivityAdapter extends RecyclerView.Adapter<DailyActivityAdapter.ActivityViewHolder> {

    private List<DailyTask> activities;
    private OnItemClickListener listener;

    public DailyActivityAdapter(List<DailyTask> activities, OnItemClickListener listener) {
        this.activities = activities;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ActivityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_activity, parent, false);
        return new ActivityViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ActivityViewHolder holder, int position) {
        DailyTask activity = activities.get(position);
        holder.title.setText(activity.getTitle()); // Assuming a getTitle() method exists
        holder.subject.setText(activity.getSubject()); // Assuming a getSubject() method exists
holder.dateTime.setText(activity.getCreatedDate() != null ? dateFormat.format(activity.getCreatedDate()) + " " : ""); // Handle null created date // Assuming a getDateTime() method exists
        holder.teacherName.setText(activity.getStaffName()); // Assuming a getTeacherName() method exists
        holder.itemView.setOnClickListener(v -> listener.onItemClick(activity));
    }

    @Override
    public int getItemCount() {
        return activities.size();
    }

    public class ActivityViewHolder extends RecyclerView.ViewHolder {
        TextView title, subject, className, section, dateTime, teacherName;

        public ActivityViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.title);
            subject = itemView.findViewById(R.id.subject);
            dateTime = itemView.findViewById(R.id.dateTime);
            teacherName = itemView.findViewById(R.id.teacherName);
        }
    }

    public interface OnItemClickListener {
        void onItemClick(DailyTask activity);
    }
}
