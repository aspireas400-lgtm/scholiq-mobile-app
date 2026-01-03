package com.scholiq.activity.common.message.chat;


import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.activity.common.message.chat.dto.Contact;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ContactsAdapter extends RecyclerView.Adapter<ContactsAdapter.ContactViewHolder> {
    private Context context;
    private List<Contact> contacts;

    public ContactsAdapter(Context context) {
        this.context = context;
        this.contacts = new ArrayList<>();
    }

    public void setContacts(List<Contact> contacts) {
        if (this.contacts.size() > 0) {
            this.contacts.addAll(contacts);
        } else {
            this.contacts = contacts;
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        Contact contact = contacts.get(position);
        holder.bind(contact);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, ChatActivity.class);
            intent.putExtra("contactId", contact.getId());
            intent.putExtra("contactName", contact.getName());
            intent.putExtra("isGroupChat", contact.getIsGroupChat());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    public void clearContacts() {
        contacts.clear();
        notifyDataSetChanged();
    }

    static class ContactViewHolder extends RecyclerView.ViewHolder {
        private TextView nameTextView;
        private TextView lastMessageTextView;
        private TextView timestampTextView;
        private View onlineIndicator;

        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.textContactName);
            lastMessageTextView = itemView.findViewById(R.id.textLastMessage);
            timestampTextView = itemView.findViewById(R.id.textTimestamp);
            onlineIndicator = itemView.findViewById(R.id.viewOnlineIndicator);
        }

        public void bind(Contact contact) {
            nameTextView.setText(contact.getName());
            lastMessageTextView.setText(contact.getLastMessage());

            // Format timestamp if it's in ISO format
            String formattedTime = "";
            if (contact.getLastMessageTime() != null && !contact.getLastMessageTime().isEmpty()) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        LocalDateTime timestamp = LocalDateTime.parse(contact.getLastMessageTime());
                        formattedTime = formatTimestamp(timestamp);
                    } else {
                        formattedTime = contact.getLastMessageTime();
                    }
                } catch (Exception e) {
                    formattedTime = contact.getLastMessageTime();
                }
            }

            timestampTextView.setText(formattedTime);
            onlineIndicator.setVisibility(contact.isOnline() ? View.VISIBLE : View.GONE);
        }

        private String formatTimestamp(LocalDateTime timestamp) {
            if (timestamp == null) {
                return "";
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm");
                return timestamp.format(formatter);
            }

            return ""; // Fallback for older versions
        }
    }
}