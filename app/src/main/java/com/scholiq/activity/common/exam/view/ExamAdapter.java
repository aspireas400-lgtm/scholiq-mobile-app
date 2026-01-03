package com.scholiq.activity.common.exam.view;

import android.annotation.SuppressLint;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.exam.Exam;
import com.scholiq.dto.exam.Subject;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ExamAdapter extends RecyclerView.Adapter<ExamAdapter.ViewHolder> {

    private List<Exam> examList;
    private OnItemClickListener listener;
    DateTimeFormatter dateTimeFormatter = null;

    public interface OnItemClickListener {
        void onItemClick(Exam exam);
    }

    public ExamAdapter(List<Exam> examList, OnItemClickListener listener) {
        this.examList = examList;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_exam, parent, false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a"); // 12-hour format with AM/PM

        }
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        Exam exam = examList.get(position);
        try {
            holder.bind(exam, listener);
        } catch (Exception e) {

        }
    }

    @Override
    public int getItemCount() {
        return examList.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView examName, examType, examClass, examSection, startDate, endDate;
        LinearLayout subjectsLayout;
        ImageView expandIcon;
        boolean isExpanded = false;

        public ViewHolder(View itemView) {
            super(itemView);
            examName = itemView.findViewById(R.id.examName);
            examType = itemView.findViewById(R.id.examType);
            examClass = itemView.findViewById(R.id.examClass);
            examSection = itemView.findViewById(R.id.examSection);
            startDate = itemView.findViewById(R.id.startDate);
            endDate = itemView.findViewById(R.id.endDate);
            subjectsLayout = itemView.findViewById(R.id.subjectsLayout);
            expandIcon = itemView.findViewById(R.id.expandIcon);
        }

        public void bind(final Exam exam, final OnItemClickListener listener) throws Exception {
            examName.setText(exam.getName());
            examType.setText(exam.getType());
            examClass.setText(exam.getClassName());
            examSection.setText(exam.getSection());

            // Set start and end dates
            if (exam.getStartDateTime() != null) {
                if ("M".equalsIgnoreCase(exam.getCreationTypeBy())) {
                    try {
                        startDate.setText(formatDateForMobile(exam.getStartDateTime()));
                    } catch (Exception e) {
                        startDate.setText("N/A");
                    }
                } else {
                    try {
                        startDate.setText(formatDate(exam.getStartDateTime()));
                    } catch (Exception e) {
                        startDate.setText("N/A");
                    }
                }
            } else {
                startDate.setText("N/A");
            }

            // Handle end date with null safety and default fallback
            if (exam.getEndDateTime() != null) {
                if ("M".equalsIgnoreCase(exam.getCreationTypeBy())) {
                    try {
                        endDate.setText(formatDateForMobile(exam.getEndDateTime()));
                    } catch (Exception e) {
                        endDate.setText("N/A");
                    }
                } else {
                    try {
                        endDate.setText(formatDate(exam.getEndDateTime()));
                    } catch (Exception e) {
                        endDate.setText("N/A");
                    }
                }
            } else {
                endDate.setText("N/A");
            }
            subjectsLayout.removeAllViews();
            subjectsLayout.setVisibility(View.GONE);
            expandIcon.setImageResource(R.drawable.ic_expand_more);
            // Populate subjects when expanded
            if (isExpanded) {
                subjectsLayout.setVisibility(View.VISIBLE);
                expandIcon.setImageResource(R.drawable.ic_expand_less);
                for (Subject subject : exam.getSubjects()) {
                    View subjectView = LayoutInflater.from(itemView.getContext()).inflate(R.layout.item_subject, subjectsLayout, false);
                    TextView subjectName = subjectView.findViewById(R.id.subjectName);
                    TextView subjectMarks = subjectView.findViewById(R.id.subjectMarks);

                    TextView startDate = subjectView.findViewById(R.id.startDate);
                    TextView endDate = subjectView.findViewById(R.id.endDate);

                    subjectName.setText(subject.getName());
                    subjectMarks.setText(String.format("Max: %d, Min: %d", subject.getMaxMarks(), subject.getMinMarks()));
                    if ("M".equalsIgnoreCase(exam.getCreationTypeBy())) {
                        startDate.setText(formatDateForMobile(subject.getStartDateTime()));
                    }else{
                        endDate.setText(formatDate(subject.getEndDateTime()));
                    }
                    if ("M".equalsIgnoreCase(exam.getCreationTypeBy())) {
                        endDate.setText(formatDateForMobile(subject.getEndDateTime()));
                    }else{
                        endDate.setText(formatDate(subject.getEndDateTime()));
                    }
                    subjectsLayout.addView(subjectView);
                }
            }

            // Handle expand/collapse logic
            expandIcon.setOnClickListener(v -> {
                isExpanded = !isExpanded;
                notifyItemChanged(getAdapterPosition());
            });

            // Handle item click
            itemView.setOnClickListener(v -> listener.onItemClick(exam));
        }
    }
    @SuppressLint("NewApi")
    public String formatDateForMobile(LocalDateTime startDateTime) throws Exception {
        if (startDateTime == null) {

        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a");
                //"MM/dd/yyyy hh:mm a");
        return startDateTime.format(formatter);
    }
    private String formatDate(LocalDateTime dateTime) {
        if (dateTime != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ZoneId utcZone = ZoneId.of("UTC");
                    ZoneId istZone = ZoneId.of("Asia/Kolkata");
                    ZonedDateTime istDateTime = dateTime.atZone(utcZone).withZoneSameInstant(istZone);
                    return istDateTime.format(dateTimeFormatter);
                }
            } catch (Exception e) {
                return "Invalid Date";
            }
        } else {
            return "N/A";
        }
        return null;
    }
}
