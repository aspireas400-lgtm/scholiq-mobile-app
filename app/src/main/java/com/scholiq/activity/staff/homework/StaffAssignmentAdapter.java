package com.scholiq.activity.staff.homework;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.Assignment;

import java.util.List;

public class StaffAssignmentAdapter extends RecyclerView.Adapter<StaffAssignmentAdapter.AssignmentViewHolder> {

    private List<Assignment> assignmentList;
    private OnAssignmentClickListener listener;

    // Interface for handling clicks
    public interface OnAssignmentClickListener {
        void onAssignmentClick(Assignment assignment);
    }

    // Updated constructor to accept the listener
    public StaffAssignmentAdapter(List<Assignment> assignmentList, OnAssignmentClickListener listener) {
        this.assignmentList = assignmentList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public AssignmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_assignment, parent, false);
        return new AssignmentViewHolder(view);  // Fixed this part
    }

    @Override
    public void onBindViewHolder(@NonNull AssignmentViewHolder holder, int position) {
        Assignment assignment = assignmentList.get(position);
        holder.tvTitle.setText(assignment.getTitle());
        holder.tvSubject.setText(assignment.getSubject());
        holder.tvBatch.setText(assignment.getBatch());
        holder.tvDueDate.setText(assignment.getDueDate());

        // Set click listener on item
        holder.itemView.setOnClickListener(v -> listener.onAssignmentClick(assignment));
    }

    @Override
    public int getItemCount() {
        return assignmentList.size();
    }

    public static class AssignmentViewHolder extends RecyclerView.ViewHolder {

        TextView tvTitle, tvSubject, tvBatch, tvDueDate;

        public AssignmentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubject = itemView.findViewById(R.id.tvSubject);
            tvBatch = itemView.findViewById(R.id.tvBatch);
            tvDueDate = itemView.findViewById(R.id.tvDueDate);
        }
    }
}
