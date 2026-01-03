package com.scholiq.activity.common.message.mail.inbox;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.MessageEntity;

import java.text.SimpleDateFormat;
import java.util.List;

public class InboxMailAdapter extends RecyclerView.Adapter<InboxMailAdapter.MailViewHolder> {

    private List<MessageEntity> messageList;
    private Context context;
    private OnItemClickListener onItemClickListener;

    // Constructor to receive message list, context, and the click listener
    public InboxMailAdapter(List<MessageEntity> messageList, Context context, OnItemClickListener listener) {
        this.messageList = messageList;
        this.context = context;
        this.onItemClickListener = listener;
    }

    // Click listener interface
    public interface OnItemClickListener {
        void onItemClick(MessageEntity message);
    }

    // ViewHolder creation
    @NonNull
    @Override
    public MailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mail, parent, false);
        return new MailViewHolder(view);
    }

    // Binding data to the ViewHolder
    @Override
    public void onBindViewHolder(@NonNull MailViewHolder holder, int position) {
        MessageEntity message = messageList.get(position);
        holder.senderTextView.setText(message.getFromMail());
        holder.subjectTextView.setText(message.getSubject());
        holder.snippetTextView.setText(message.getContent());

        // Format the date
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy HH:mm");
        String formattedDate = dateFormat.format(message.getDate());
        holder.dateTextView.setText(formattedDate);

        // Handle attachments
        if (message.getAttachmentsData() != null && message.getAttachmentsData().length > 0) {
            holder.attachmentTextView.setText("Attachments: " + message.getAttachmentsData().length + " files");
            holder.attachmentTextView.setVisibility(View.VISIBLE);
        } else {
            holder.attachmentTextView.setVisibility(View.GONE);
        }

        // Set an onClickListener to open the message details when an item is clicked
        holder.itemView.setOnClickListener(v -> onItemClickListener.onItemClick(message));
    }

    // Item count
    @Override
    public int getItemCount() {
        return messageList.size();
    }

    // ViewHolder class
    static class MailViewHolder extends RecyclerView.ViewHolder {
        TextView senderTextView;
        TextView subjectTextView;
        TextView snippetTextView;
        TextView dateTextView;
        TextView attachmentTextView;

        public MailViewHolder(@NonNull View itemView) {
            super(itemView);
            senderTextView = itemView.findViewById(R.id.tvSender);
            subjectTextView = itemView.findViewById(R.id.tvSubject);
            snippetTextView = itemView.findViewById(R.id.tvSnippet);
            dateTextView = itemView.findViewById(R.id.tvDate);
            attachmentTextView = itemView.findViewById(R.id.tvAttachments);
        }
    }
}
