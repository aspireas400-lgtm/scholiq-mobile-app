package com.scholiq.activity.common.leave;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.Leave;
import com.scholiq.utils.SharedService;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class LeaveApplicationsAdapter extends RecyclerView.Adapter<LeaveApplicationsAdapter.LeaveViewHolder> {

    private List<Leave> leaveApplications;
    private Context context;

    public LeaveApplicationsAdapter(List<Leave> leaveApplications, Context context) {
        this.leaveApplications = leaveApplications;
        this.context = context;
    }

    @NonNull
    @Override
    public LeaveViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_leave_application, parent, false);
        return new LeaveViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LeaveViewHolder holder, int position) {
        Leave leave = leaveApplications.get(position);
        holder.tvName.setText(leave.getName());
        holder.tvLeaveType.setText(leave.getLeaveType());
        holder.tvDuration.setText(leave.getLeaveDuration());
        holder.tvFromDate.setText(leave.getFromDate().toString());
        holder.tvToDate.setText(leave.getToDate().toString());
        holder.tvReason.setText(leave.getReason());
        holder.tvStatus.setText(leave.getStatus());

        // Show delete button only if the status is "Pending"
        if ("Pending".equalsIgnoreCase(leave.getStatus())) {
            holder.btnDelete.setVisibility(View.VISIBLE);
            holder.btnDelete.setOnClickListener(v -> deleteLeaveApplication(leave.getId(), position));
        } else {
            holder.btnDelete.setVisibility(View.GONE);
        }
    }

    private void deleteLeaveApplication(Long leaveId, int position) {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(context);

        Call<Void> call = apiService.deleteLeaveApplication(leaveId, token);
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(context, "Leave application deleted successfully", Toast.LENGTH_SHORT).show();
                    leaveApplications.remove(position);
                    notifyItemRemoved(position);
                } else {
                    Toast.makeText(context, "Failed to delete leave application", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(context, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return leaveApplications.size();
    }

    public static class LeaveViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvLeaveType, tvDuration, tvFromDate, tvToDate, tvReason, tvStatus;
        ImageView btnDelete;

        public LeaveViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvLeaveType = itemView.findViewById(R.id.tvLeaveType);
            tvDuration = itemView.findViewById(R.id.tvDuration);
            tvFromDate = itemView.findViewById(R.id.tvFromDate);
            tvToDate = itemView.findViewById(R.id.tvToDate);
            tvReason = itemView.findViewById(R.id.tvReason);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            btnDelete = itemView.findViewById(R.id.ivDeleteIcon);
        }
    }
}
