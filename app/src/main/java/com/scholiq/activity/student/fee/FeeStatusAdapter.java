package com.scholiq.activity.student.fee;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.FeeDeposit;

import java.util.ArrayList;
import java.util.List;

public class FeeStatusAdapter extends RecyclerView.Adapter<FeeStatusAdapter.FeeStatusViewHolder> {

    private final List<FeeDeposit> feeDepositList;

    public FeeStatusAdapter(List<FeeDeposit> feeDepositList) {
        this.feeDepositList = filterPaidMonths(feeDepositList);
    }

    @NonNull
    @Override
    public FeeStatusViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_fee_status, parent, false);
        return new FeeStatusViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FeeStatusViewHolder holder, int position) {
        FeeDeposit feeDeposit = feeDepositList.get(position);

        // Set basic information
        holder.monthTextView.setText(feeDeposit.getSelectedFee());
        holder.statusTextView.setText(feeDeposit.getStatus());

        // Set status icon
        boolean isPaid = "Paid".equalsIgnoreCase(feeDeposit.getStatus());
        holder.statusIcon.setImageResource(isPaid ? R.drawable.ic_paid : R.drawable.ic_unpaid);

        // Set fee amounts


        if (feeDeposit.getTotalAmount() != null && !feeDeposit.getTotalAmount().isEmpty()) {
            holder.tuitionFeeText.setText(String.format("Sub-Total Fee: ₹%s", feeDeposit.getTotalAmount()));
            holder.tuitionFeeText.setVisibility(View.VISIBLE);
        } else {
            holder.tuitionFeeText.setVisibility(View.GONE);
        }

        //  totalAmount

        // Set transport fee
        if (feeDeposit.getTransportAmount() != null && !feeDeposit.getTransportAmount().isEmpty()) {
            holder.transportFeeText.setText(String.format("Transport Fee: ₹%s", feeDeposit.getTransportAmount()));
            holder.transportFeeText.setVisibility(View.VISIBLE);
        } else {
            holder.transportFeeText.setVisibility(View.GONE);
        }

        // Set late fee
        if (feeDeposit.getLateAmount() != null && !feeDeposit.getLateAmount().isEmpty()) {
            holder.lateFeeText.setText(String.format("Late Fee: ₹%s", feeDeposit.getLateAmount()));
            holder.lateFeeText.setVisibility(View.VISIBLE);
        } else {
            holder.lateFeeText.setVisibility(View.GONE);
        }

        // Set total amount
        holder.totalAmountText.setText(String.format("Total Amount: ₹%s", feeDeposit.getAllTotalAmount()));

        // Setup expand/collapse functionality
        holder.expandIcon.setOnClickListener(v -> {
            boolean isExpanded = holder.feeDetailsContainer.getVisibility() == View.VISIBLE;
            holder.feeDetailsContainer.setVisibility(isExpanded ? View.GONE : View.VISIBLE);
            holder.expandIcon.setRotation(isExpanded ? 0 : 180);
        });
    }

    @Override
    public int getItemCount() {
        return feeDepositList.size();
    }

    private List<FeeDeposit> filterPaidMonths(List<FeeDeposit> originalList) {
        List<FeeDeposit> filteredList = new ArrayList<>();
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};

        for (FeeDeposit feeDeposit : originalList) {
            for (String month : months) {
                try {
                    String methodName = "is" + month;
                    if ((boolean) FeeDeposit.class.getMethod(methodName).invoke(feeDeposit)) {
                        feeDeposit.setSelectedFee(month);
                        filteredList.add(feeDeposit);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        return filteredList;
    }

    static class FeeStatusViewHolder extends RecyclerView.ViewHolder {
        TextView monthTextView;
        TextView statusTextView;
        TextView tuitionFeeText;
        TextView transportFeeText;
        TextView lateFeeText;
        TextView totalAmountText;
        ImageView statusIcon;
        ImageView expandIcon;
        LinearLayout feeDetailsContainer;

        FeeStatusViewHolder(@NonNull View itemView) {
            super(itemView);
            monthTextView = itemView.findViewById(R.id.month_text_view);
            statusTextView = itemView.findViewById(R.id.status_text_view);
            tuitionFeeText = itemView.findViewById(R.id.tuition_fee_text);
            transportFeeText = itemView.findViewById(R.id.transport_fee_text);
            lateFeeText = itemView.findViewById(R.id.late_fee_text);
            totalAmountText = itemView.findViewById(R.id.total_amount_text);
            statusIcon = itemView.findViewById(R.id.status_icon);
            expandIcon = itemView.findViewById(R.id.expand_icon);
            feeDetailsContainer = itemView.findViewById(R.id.fee_details_container);
        }


    }
}