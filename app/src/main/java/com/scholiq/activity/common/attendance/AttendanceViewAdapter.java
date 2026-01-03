package com.scholiq.activity.common.attendance;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.activity.student.attendance.AttendanceStudentActivity;
import com.scholiq.dto.Attendance;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class AttendanceViewAdapter extends RecyclerView.Adapter<AttendanceViewAdapter.AttendanceViewHolder> {
    private List<Attendance> attendanceList;
    private Context context;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    public AttendanceViewAdapter(List<Attendance> attendanceList, Context context) {
        this.attendanceList = attendanceList;
        this.context = context;
    }
    @NonNull
    @Override
    public AttendanceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.attendace_view_adapter, parent, false);
        return new AttendanceViewHolder(view);
    }
    @Override
    public void onBindViewHolder(@NonNull AttendanceViewHolder holder, int position) {
        Attendance attendance = attendanceList.get(position);
        holder.tvStudentName.setText(attendance.getName());
        holder.tvRollNumber.setText("Roll No: " + attendance.getRollNumber());
        holder.tvClassSection.setText("Class: " + attendance.getClassName() + " - Section: " + attendance.getSection());
        holder.tvAttendanceStatus.setText("Status: " + attendance.getStatus());
        // Format date if it's not null
        String dateText = (attendance.getDate() != null) ? dateFormat.format(attendance.getDate()) : "N/A";
        holder.tvDate.setText("Date: " + dateText);
        Log.d("AttendanceViewAdapter", "Student ID: " + attendance.getStudentId());
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, AttendanceStudentActivity.class);
            intent.putExtra("studentId", String.valueOf(attendance.getStudentId()));
            Log.d("AttendanceViewAdapter", "Starting AttendanceStudentActivity with ID: " + attendance.getStudentId());
            context.startActivity(intent);
        });
    }
    @Override
    public int getItemCount() {
        return attendanceList.size();
    }
    public void updateData(List<Attendance> newAttendanceList) {
        this.attendanceList.clear();
        this.attendanceList.addAll(newAttendanceList);
        notifyDataSetChanged();
    }
    public static class AttendanceViewHolder extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvRollNumber, tvClassSection, tvAttendanceStatus, tvDate;
        public AttendanceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvRollNumber = itemView.findViewById(R.id.tvRollNumber);
            tvClassSection = itemView.findViewById(R.id.tvClassSection);
            tvAttendanceStatus = itemView.findViewById(R.id.tvAttendanceStatus);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}