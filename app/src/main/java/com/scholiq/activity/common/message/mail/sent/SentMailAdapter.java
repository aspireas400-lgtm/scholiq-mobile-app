package com.scholiq.activity.common.message.mail.sent;

import static com.scholiq.utils.MainUtils.dateFormat;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.MessageEntity;

import java.util.List;

public class SentMailAdapter extends RecyclerView.Adapter<SentMailAdapter.ViewHolder> {

    private List<MessageEntity> sentMailList;
    private Context context;
    private OnItemClickListener onItemClickListener;

    public SentMailAdapter(List<MessageEntity> sentMailList, Context context, OnItemClickListener listener) {
        this.sentMailList = sentMailList;
        this.context = context;
        this.onItemClickListener = listener;
    }

    public interface OnItemClickListener {
        void onItemClick(MessageEntity sentMail);
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvSubject, tvDate;

        public ViewHolder(View itemView) {
            super(itemView);
            tvSubject = itemView.findViewById(R.id.tvSubject);
            tvDate = itemView.findViewById(R.id.tvDate);
        }

        public void bind(MessageEntity sentMail) {
            tvSubject.setText(sentMail.getSubject());
            tvDate.setText(dateFormat.format(sentMail.getDate()));

            itemView.setOnClickListener(v -> onItemClickListener.onItemClick(sentMail));
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_sent_mail, parent, false);
        return new ViewHolder(view);
    }


    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(sentMailList.get(position));
    }

    @Override
    public int getItemCount() {
        return sentMailList.size();
    }
}
