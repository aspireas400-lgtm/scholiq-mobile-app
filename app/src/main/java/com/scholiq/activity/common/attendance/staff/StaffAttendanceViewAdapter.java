package com.scholiq.activity.common.attendance.staff;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.Attendance;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class StaffAttendanceViewAdapter extends RecyclerView.Adapter<StaffAttendanceViewAdapter.StaffAttendanceViewHolder> {

    private List<Attendance> attendanceList;
    private Context context;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    public StaffAttendanceViewAdapter(List<Attendance> attendanceList, Context context) {
        this.attendanceList = attendanceList;
        this.context = context;
    }

    @NonNull
    @Override
    public StaffAttendanceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.staff_attendance_view_adapter, parent, false);
        return new StaffAttendanceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StaffAttendanceViewHolder holder, int position) {
        Attendance attendance = attendanceList.get(position);
        holder.tvStaffName.setText(attendance.getName());
        holder.tvDepartment.setText("Department: ");
        holder.tvAttendanceStatus.setText("Status: " + attendance.getStatus());
        String dateText = (attendance.getDate() != null) ? dateFormat.format(attendance.getDate()) : "N/A";
        holder.tvDate.setText("Date: " + dateText);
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

    public static class StaffAttendanceViewHolder extends RecyclerView.ViewHolder {
        TextView tvStaffName, tvDepartment, tvAttendanceStatus, tvDate;

        public StaffAttendanceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStaffName = itemView.findViewById(R.id.tvStaffName);
            tvDepartment = itemView.findViewById(R.id.tvDepartment);
            tvAttendanceStatus = itemView.findViewById(R.id.tvAttendanceStatus);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}
