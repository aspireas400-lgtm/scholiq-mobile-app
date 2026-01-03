package com.scholiq.activity.common.message.mail.inbox;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.scholiq.R;
import com.scholiq.dto.MessageEntity;

import java.text.SimpleDateFormat;

public class MessageDetailFragment extends Fragment {

    private TextView senderTextView, subjectTextView, dateTextView, contentTextView, attachmentTextView;

    public static MessageDetailFragment newInstance(MessageEntity messageEntity) {
        MessageDetailFragment fragment = new MessageDetailFragment();
        Bundle args = new Bundle();
        args.putSerializable("message_entity", messageEntity); // Pass message as a serializable object
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_message_detail, container, false);

        // Initialize views
        senderTextView = view.findViewById(R.id.tvSenderDetail);
        subjectTextView = view.findViewById(R.id.tvSubjectDetail);
        dateTextView = view.findViewById(R.id.tvDateDetail);
        contentTextView = view.findViewById(R.id.tvContentDetail);
        attachmentTextView = view.findViewById(R.id.tvAttachmentDetail);
        // Get the message entity from the arguments  btnBackInbox
        if (getArguments() != null) {
            MessageEntity messageEntity = (MessageEntity) getArguments().getSerializable("message_entity");
            if (messageEntity != null) {
                populateMessageDetails(messageEntity);
            }
        }

        return view;
    }

    private void populateMessageDetails(MessageEntity message) {
        senderTextView.setText(message.getFromMail());
        subjectTextView.setText(message.getSubject());
        contentTextView.setText(message.getContent());
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd-MM-yyyy HH:mm");
        dateTextView.setText(dateFormat.format(message.getDate()));

        // Display attachments if present
        if (message.getAttachmentsData() != null && message.getAttachmentsData().length > 0) {
            attachmentTextView.setText("Attachments: " + message.getAttachmentsData().length + " files");
            attachmentTextView.setVisibility(View.VISIBLE);
        } else {
            attachmentTextView.setVisibility(View.GONE);
        }
    }
}
