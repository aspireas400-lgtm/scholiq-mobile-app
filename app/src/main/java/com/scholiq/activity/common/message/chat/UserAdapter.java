package com.scholiq.activity.common.message.chat;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.SchoolDetails;

import java.util.ArrayList;
import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
    private List<SchoolDetails> allUsers = new ArrayList<>();
    private List<SchoolDetails> filteredUsers = new ArrayList<>();
    private boolean isGroupMode = false;
    private List<SchoolDetails> selectedUsers = new ArrayList<>();
    private OnUserSelectedListener listener;

    public interface OnUserSelectedListener {
        void onUserSelected(SchoolDetails user, boolean isSelected);
    }

    public UserAdapter(boolean isGroupMode, OnUserSelectedListener listener) {
        this.isGroupMode = isGroupMode;
        this.listener = listener;
    }

    public void setOnUserSelectedListener(OnUserSelectedListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        SchoolDetails user = filteredUsers.get(position);
        holder.bind(user);
    }

    @Override
    public int getItemCount() {
        return filteredUsers.size();
    }

    public void setUsers(List<SchoolDetails> users) {
        this.allUsers = users;
        this.filteredUsers = new ArrayList<>(users);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        filteredUsers.clear();
        if (query.isEmpty()) {
            filteredUsers.addAll(allUsers);
        } else {
            String lowerCaseQuery = query.toLowerCase();
            for (SchoolDetails user : allUsers) {
                if (user.getName().toLowerCase().contains(lowerCaseQuery)) {
                    filteredUsers.add(user);
                }
            }
        }
        notifyDataSetChanged();
    }

    public List<SchoolDetails> getSelectedUsers() {
        return selectedUsers;
    }

    class UserViewHolder extends RecyclerView.ViewHolder {
        private TextView avatarText;
        private TextView nameText;
        private TextView detailsText;
        private CheckBox checkBox;
        private static final String[] COLORS = {
            "#1976D2", "#388E3C", "#D32F2F", "#7B1FA2", 
            "#C2185B", "#00796B", "#FFA000"
        };

        UserViewHolder(@NonNull View itemView) {
            super(itemView);
            avatarText = itemView.findViewById(R.id.avatarText);
            nameText = itemView.findViewById(R.id.nameText);
            detailsText = itemView.findViewById(R.id.detailsText);
            checkBox = itemView.findViewById(R.id.checkBox);

            if (isGroupMode) {
                checkBox.setVisibility(View.VISIBLE);
            }

            View.OnClickListener clickListener = v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    SchoolDetails user = filteredUsers.get(position);
                    if (isGroupMode) {
                        boolean isChecked = !checkBox.isChecked();
                        checkBox.setChecked(isChecked);
                        if (isChecked) {
                            selectedUsers.add(user);
                        } else {
                            selectedUsers.remove(user);
                        }
                        if (listener != null) {
                            listener.onUserSelected(user, isChecked);
                        }
                    } else if (listener != null) {
                        listener.onUserSelected(user, true);
                    }
                }
            };

            // Set click listener for both the item view and checkbox
            itemView.setOnClickListener(clickListener);
            if (checkBox != null) {
                checkBox.setOnClickListener(clickListener);
            }
        }

        void bind(SchoolDetails user) {
            String name = user.getName();
            nameText.setText(name);
            detailsText.setText(user.getClassName() + " " + user.getSection());
            
            // Set avatar text and background color
            if (name != null && !name.isEmpty()) {
                String initial = name.substring(0, 1).toUpperCase();
                avatarText.setText(initial);
                int colorIndex = Math.abs(name.hashCode() % COLORS.length);
                avatarText.setBackgroundColor(Color.parseColor(COLORS[colorIndex]));
            }

            if (isGroupMode) {
                checkBox.setChecked(selectedUsers.contains(user));
            }
        }
    }
} 