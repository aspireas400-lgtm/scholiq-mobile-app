package com.scholiq.activity.common.message.mail.sent;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.scholiq.R;
import com.scholiq.dto.MessageEntity;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class SentMailDetailsFragment extends Fragment {

    private static final String ARG_SENT_MAIL = "sentMail";
    private static final String TAG = "SentMailDetailsFragment";
    private MessageEntity sentMail;

    public static SentMailDetailsFragment newInstance(MessageEntity sentMail) {
        SentMailDetailsFragment fragment = new SentMailDetailsFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_SENT_MAIL, sentMail); // Ensure MessageEntity implements Serializable
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            sentMail = (MessageEntity) getArguments().getSerializable(ARG_SENT_MAIL);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_mail_details, container, false);

        TextView tvSubject = view.findViewById(R.id.tvSubject);
        TextView tvContent = view.findViewById(R.id.tvContent);
        TextView tvRecipients = view.findViewById(R.id.tvRecipients);
        TextView tvTimestamp = view.findViewById(R.id.tvTimestamp);
        ImageView ivBack = view.findViewById(R.id.ivBack);
        TextView senderName = view.findViewById(R.id.tvSenderName);

        if (sentMail != null) {
            tvSubject.setText(sentMail.getSubject());
            tvContent.setText(sentMail.getContent());
            tvRecipients.setText(TextUtils.join(", ", sentMail.getRecipients()));
            tvRecipients.setText(sentMail.getRecipient());
            senderName.setText(TextUtils.join(", ", sentMail.getSenderName()));
            if (sentMail.getCreationDateTime() != null) {
                tvTimestamp.setText(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                        Locale.getDefault()).format(sentMail.getCreationDateTime()));
            } else {
                tvTimestamp.setText("N/A");
            }
        } else {
            Log.e(TAG, "SentMail object is null. Cannot populate details.");
        }

        // Back button click listener
        ivBack.setOnClickListener(v -> {
            Log.d(TAG, "Back button clicked. Returning to SentMailFragment.");
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            }

            // Notify SentMailFragment to handle UI state changes
            if (getParentFragment() instanceof SentMailFragment) {
                SentMailFragment parentFragment = (SentMailFragment) getParentFragment();
                parentFragment.onDetailsBackPressed();
            }
        });

        return view;
    }
}