package com.scholiq.activity.common.message.conference;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.conference.RoomInfo;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MeetingsAdapter extends RecyclerView.Adapter<MeetingsAdapter.MeetingViewHolder> {

    private static final String TAG = "MeetingsAdapter";
    private List<RoomInfo> meetingsList = new ArrayList<>();
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final Context context;
    private final String userRole;

    public MeetingsAdapter(Context context, String userRole) {
        this.context = context;
        this.userRole = userRole;
    }

    public void setMeetingsList(List<RoomInfo> meetingsList) {
        this.meetingsList = meetingsList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MeetingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_meeting, parent, false);
        return new MeetingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MeetingViewHolder holder, int position) {
        RoomInfo meeting = meetingsList.get(position);

        holder.textMeetingName.setText(meeting.getName());
        holder.textMeetingDescription.setText(meeting.getDescription());

        // Format date and time
        String timeText = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            timeText = "Time: " + meeting.getScheduledStartTime().format(dateTimeFormatter) +
                    " - " + meeting.getScheduledEndTime().format(dateTimeFormatter);
        }
        holder.textMeetingTime.setText(timeText);

        // Class and section
        String classText = "Class: " + meeting.getClassName() + " " + meeting.getSection();
        holder.textMeetingClass.setText(classText);

        // Recurring info
        StringBuilder recurringText = new StringBuilder("Recurring: ");
        if (meeting.isRecurring()) {
            recurringText.append("Yes (");
            recurringText.append(String.join(", ", meeting.getRecurringDays()));
            recurringText.append(")");

            if (meeting.getRecurringEndDate() != null) {
                recurringText.append(" until ").append(meeting.getRecurringEndDate());
            }
        } else {
            recurringText.append("No");
        }
        holder.textMeetingRecurring.setText(recurringText.toString());

        // Created by
        holder.textMeetingCreatedBy.setText("Created by: " + meeting.getCreatedBy());

        // Active status
        if (meeting.isActive()) {
            holder.textMeetingActive.setText("Active");
            holder.textMeetingActive.setBackgroundColor(holder.itemView.getContext().getResources().getColor(android.R.color.holo_green_light));
            holder.buttonJoinMeeting.setEnabled(true);
        } else {
            holder.textMeetingActive.setText("Inactive");
            holder.textMeetingActive.setBackgroundColor(holder.itemView.getContext().getResources().getColor(android.R.color.holo_red_light));
            holder.buttonJoinMeeting.setEnabled(false);
        }

        // Set up join button click listener with error handling
        final int itemPosition = position; // Capture position for use in lambda
        holder.buttonJoinMeeting.setOnClickListener(v -> {
            try {
                RoomInfo currentMeeting = meetingsList.get(itemPosition);
                Log.d(TAG, "Join button clicked for meeting: " + currentMeeting.getName());

                // Check if meeting is still active before proceeding
              /*  if (!currentMeeting.isActive()) {
                    Toast.makeText(context, "This meeting is no longer active", Toast.LENGTH_SHORT).show();
                    return;
                }*/

                // Create the intent
                Intent intent = new Intent(context, VideoConference.class);
                intent.putExtra("ROOM_ID", currentMeeting.getId());
                intent.putExtra("ROOM_NAME", currentMeeting.getName());
                intent.putExtra("USER_ROLE", userRole);

                // Add flags to create a new task if needed
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                // Start the activity
                context.startActivity(intent);

                // Optional: Show confirmation to user
                Toast.makeText(context, "Joining meeting: " + currentMeeting.getName(), Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Log.e(TAG, "Error joining meeting", e);
                Toast.makeText(context, "Error joining meeting: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        // Make the entire item clickable for better UX (optional)
        holder.itemView.setOnClickListener(v -> {
         //   if (meeting.isActive() && holder.buttonJoinMeeting.isEnabled()) {
                holder.buttonJoinMeeting.performClick();
        //    }
        });
    }

    @Override
    public int getItemCount() {
        return meetingsList.size();
    }

    static class MeetingViewHolder extends RecyclerView.ViewHolder {
        TextView textMeetingName, textMeetingDescription, textMeetingTime;
        TextView textMeetingClass, textMeetingRecurring, textMeetingCreatedBy, textMeetingActive;
        Button buttonJoinMeeting;

        public MeetingViewHolder(@NonNull View itemView) {
            super(itemView);
            textMeetingName = itemView.findViewById(R.id.textMeetingName);
            textMeetingDescription = itemView.findViewById(R.id.textMeetingDescription);
            textMeetingTime = itemView.findViewById(R.id.textMeetingTime);
            textMeetingClass = itemView.findViewById(R.id.textMeetingClass);
            textMeetingRecurring = itemView.findViewById(R.id.textMeetingRecurring);
            textMeetingCreatedBy = itemView.findViewById(R.id.textMeetingCreatedBy);
            textMeetingActive = itemView.findViewById(R.id.textMeetingActive);
            buttonJoinMeeting = itemView.findViewById(R.id.buttonJoinMeeting);
        }
    }
}