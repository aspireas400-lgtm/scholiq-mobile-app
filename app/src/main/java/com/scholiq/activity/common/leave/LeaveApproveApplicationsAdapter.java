package com.scholiq.activity.common.leave;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.Leave;

import java.util.List;

public class LeaveApproveApplicationsAdapter extends RecyclerView.Adapter<LeaveApproveApplicationsAdapter.ViewHolder> {
    private List<Leave> leaveApplications;
    private OnStatusChangeListener listener;

    public interface OnStatusChangeListener {
        void onStatusChanged(Leave leave, String newStatus);
    }

    public LeaveApproveApplicationsAdapter(List<Leave> leaveApplications, OnStatusChangeListener listener) {
        this.leaveApplications = leaveApplications;
        this.listener = listener;
    }

    public void clearData() {
        if (leaveApplications != null) {
            leaveApplications.clear();
            notifyDataSetChanged();
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_approve_leave_application, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Leave leave = leaveApplications.get(position);
        holder.nameTextView.setText(leave.getName());
        holder.reasonTextView.setText(leave.getReason());
        holder.fromDateTextView.setText(leave.getFromDate().toString());
        holder.toDateTextView.setText(leave.getToDate().toString());
        holder.leaveDurationTextView.setText("Leave Duration: " + leave.getLeaveDuration() + " Days");
        holder.statusTextView.setText("Status: " + leave.getStatus());

        // Set Spinner to current status
        String currentStatus = leave.getStatus();
        String[] statuses = holder.statusSpinner.getResources().getStringArray(R.array.leave_status_options);
        for (int i = 0; i < statuses.length; i++) {
            if (statuses[i].equals(currentStatus)) {
                holder.statusSpinner.setSelection(i);
                break;
            }
        }

        // Capture selected status
        holder.statusSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                leave.setStatus(statuses[position]); // Update the Leave object with the selected status
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // No action needed
            }
        });

        // Submit button click listener
        holder.submitButton.setOnClickListener(v -> {
            String selectedStatus = leave.getStatus(); // Get the updated status
            listener.onStatusChanged(leave, selectedStatus); // Notify listener with the leave and its new status
        });
    }

    @Override
    public int getItemCount() {
        return leaveApplications.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView, reasonTextView, fromDateTextView, toDateTextView, leaveDurationTextView, statusTextView;
        Spinner statusSpinner;
        Button submitButton;

        ViewHolder(View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            reasonTextView = itemView.findViewById(R.id.reasonTextView);
            fromDateTextView = itemView.findViewById(R.id.fromDateTextView);
            toDateTextView = itemView.findViewById(R.id.toDateTextView);
            leaveDurationTextView = itemView.findViewById(R.id.leaveDurationTextView);
            statusSpinner = itemView.findViewById(R.id.statusSpinner);
            statusTextView = itemView.findViewById(R.id.statusTextView);
            submitButton = itemView.findViewById(R.id.submitButton);
        }
    }
}
