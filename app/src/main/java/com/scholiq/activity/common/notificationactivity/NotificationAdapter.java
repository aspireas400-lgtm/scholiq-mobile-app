package com.scholiq.activity.common.notificationactivity;

import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.textview.MaterialTextView;
import com.scholiq.R;
import com.scholiq.dto.Notification;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    private final List<Notification> notifications;
    private static final DateTimeFormatter timeFormatter = 
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
        DateTimeFormatter.ofPattern("MMM dd, yyyy • hh:mm a") : null;

    public NotificationAdapter(List<Notification> notifications) {
        this.notifications = notifications;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        Notification notification = notifications.get(position);
        
        holder.title.setText(notification.getTitle());
        holder.message.setText(notification.getMessage());
        
        // Set up the type chip
        holder.type.setText(notification.getType());
        int chipColorRes;
        switch (notification.getType().toLowerCase()) {
            case "urgent":
                chipColorRes = R.color.chip_urgent;
                break;
            case "important":
                chipColorRes = R.color.chip_important;
                break;
            default:
                chipColorRes = R.color.chip_normal;
        }
        holder.type.setChipBackgroundColorResource(chipColorRes);

        // Format and set the time
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notification.getCreationDateTime() != null) {
            String formattedTime = notification.getCreationDateTime().format(timeFormatter);
            holder.time.setText(formattedTime);
        }
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        MaterialTextView title, message, time;
        Chip type;

        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.notificationTitle);
            message = itemView.findViewById(R.id.notificationMessage);
            type = itemView.findViewById(R.id.notificationType);
            time = itemView.findViewById(R.id.notificationTime);
        }
    }
}
