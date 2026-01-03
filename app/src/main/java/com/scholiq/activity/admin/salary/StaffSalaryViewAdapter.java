package com.scholiq.activity.admin.salary;


import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.StaffSalary;

import java.util.List;

public class StaffSalaryViewAdapter extends RecyclerView.Adapter<StaffSalaryViewAdapter.ViewHolder> {

    private List<StaffSalary> staffSalaryList;
    private Context context;

    public void setStaffSalaryList(List<StaffSalary> staffSalaryList) {
        this.staffSalaryList = staffSalaryList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_staff_salary, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StaffSalary salary = staffSalaryList.get(position);
        holder.txtBasicSalary.setText("Basic Salary: " + salary.getBasicSalary());
        holder.txtDeductions.setText("Deductions: " + salary.getDeductions());
        holder.txtNetSalary.setText("Net Salary: " + salary.getNetSalary());
        holder.txtTransactionId.setText("Transaction ID: " + salary.getTransactionId());
        holder.txtComment.setText("Comment: " + salary.getComment());

        holder.btnDownload.setOnClickListener(v -> {
           /* if (salary.getUploadedFile() != null) {
                byte[] fileData = Base64.decode(salary.getUploadedFile(), Base64.DEFAULT);
                // Implement file saving logic here
            }*/
        });
    }

    @Override
    public int getItemCount() {
        return staffSalaryList != null ? staffSalaryList.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtBasicSalary, txtDeductions, txtNetSalary, txtTransactionId, txtComment;
        ImageButton btnDownload;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtBasicSalary = itemView.findViewById(R.id.txtBasicSalary);
            txtDeductions = itemView.findViewById(R.id.txtDeductions);
            txtNetSalary = itemView.findViewById(R.id.txtNetSalary);
            txtTransactionId = itemView.findViewById(R.id.txtTransactionId);
            txtComment = itemView.findViewById(R.id.txtComment);
            btnDownload = itemView.findViewById(R.id.btnDownload);
        }
    }
}
