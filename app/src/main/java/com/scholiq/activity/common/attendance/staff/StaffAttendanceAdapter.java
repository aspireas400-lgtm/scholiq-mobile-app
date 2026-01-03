package com.scholiq.activity.common.attendance.staff;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.Staff;

import java.util.List;

public class StaffAttendanceAdapter extends RecyclerView.Adapter<StaffAttendanceAdapter.ViewHolder> {

    private List<Staff> staffList;
    private boolean isAllSelected = false;

    public StaffAttendanceAdapter(List<Staff> staffList) {
        this.staffList = staffList;
    }

    public void updateData(List<Staff> newStaffList) {
        this.staffList = newStaffList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_staff_attendance, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Staff staff = staffList.get(position);

        // Bind staff data to the views
        holder.nameTextView.setText(staff.getName());
        holder.roleTextView.setText("Roll No: " + staff.getId());
        holder.designationTextView.setText("Class: " + staff.getPost());

        // Set a default student photo (use real data if available)
        holder.studentPhoto.setImageResource(R.drawable.ic_student); // Update with actual image URL if available

        // Set checkbox checked state
        holder.attendanceCheckBox.setChecked(staff.isSelected());

        // Handle attendance status spinner
        ArrayAdapter<String> statusAdapter = (ArrayAdapter<String>) holder.attendanceStatusSpinner.getAdapter();
        if (statusAdapter != null) {
            int spinnerPosition = statusAdapter.getPosition(staff.getAttendanceStatus());
            holder.attendanceStatusSpinner.setSelection(spinnerPosition);
        }

        // Handle the visibility of the reason EditText
 /*       if (staff.getAttendanceStatus().equals("Leave")) {
            holder.reasonEditText.setVisibility(View.VISIBLE);
        } else {
            holder.reasonEditText.setVisibility(View.GONE);
        }*/

        // Update attendance status when spinner selection changes
        holder.attendanceStatusSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedStatus = parent.getItemAtPosition(position).toString();
                staff.setAttendanceStatus(selectedStatus);
                // Optionally, update the reason visibility based on the status
                if ("Leave".equals(selectedStatus)) {
                    holder.reasonEditText.setVisibility(View.VISIBLE);
                } else {
                    holder.reasonEditText.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // No action needed
            }
        });

        // Update staff selection when checkbox state changes
        holder.attendanceCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            staff.setSelected(isChecked);
        });
    }

    @Override
    public int getItemCount() {
        return staffList.size();
    }

    // Method to select all items
    public void selectAll(boolean isChecked) {
        isAllSelected = isChecked;
        for (Staff staff : staffList) {
            staff.setSelected(isChecked);
        }
        notifyDataSetChanged();
    }

    // Method to update all attendance statuses
    public void updateAllAttendanceStatus(String status) {
        for (Staff staff : staffList) {
            staff.setAttendanceStatus(status);
        }
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        CheckBox attendanceCheckBox;
        ImageView studentPhoto;
        TextView nameTextView;
        TextView roleTextView;
        TextView designationTextView;
        EditText reasonEditText;
        Spinner attendanceStatusSpinner;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            // Initialize view elements
            attendanceCheckBox = itemView.findViewById(R.id.attendanceCheckBox);
            studentPhoto = itemView.findViewById(R.id.studentPhoto);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            roleTextView = itemView.findViewById(R.id.roleTextView);
            designationTextView = itemView.findViewById(R.id.designationTextView);
            reasonEditText = itemView.findViewById(R.id.reasonEditText);
            attendanceStatusSpinner = itemView.findViewById(R.id.attendanceStatusSpinner);
        }
    }
}
