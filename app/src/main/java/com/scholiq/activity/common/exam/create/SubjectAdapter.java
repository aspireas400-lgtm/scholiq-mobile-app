package com.scholiq.activity.common.exam.create;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.exam.Subject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

public class SubjectAdapter extends RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder> {
    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm");
    private final List<Subject> subjects;
    private final Context context;
    private final OnDeleteClickListener deleteClickListener;
    private final List<String> subjectList;
    private Calendar calendar;
    DateTimeFormatter dateTimeFormatter =null;

    public SubjectAdapter(Context context, List<Subject> subjects, List<String> subjectList, OnDeleteClickListener deleteClickListener) {
        this.context = context;
        this.subjects = subjects;
        this.subjectList = subjectList;
        this.deleteClickListener = deleteClickListener;
    }

    private void showDateTimePicker(EditText dateTimeField) {
        calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(context,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    // Show time picker after date selection
                    TimePickerDialog timePickerDialog = new TimePickerDialog(context,
                            (timeView, hourOfDay, minute) -> {
                                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                calendar.set(Calendar.MINUTE, minute);

                                // Format the selected date and time
                                String formattedDateTime = android.text.format.DateFormat.format("yyyy-MM-dd HH:mm", calendar).toString();
                                dateTimeField.setText(formattedDateTime);
                            },
                            calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true);
                    timePickerDialog.show();
                },
                calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    @NonNull
    @Override
    public SubjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_subject_exam, parent, false);
        return new SubjectViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SubjectViewHolder holder, int position) {
        Subject subject = subjects.get(position);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            dateTimeFormatter=  DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, subjectList);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        holder.subjectSpinner.setAdapter(adapter);
        // Define the date-time format

        LocalDateTime startDateTime = null;

        LocalDateTime endDateTime = null;

        // Set spinner selection based on saved subject
        if (subject.getSelectedSubject() != null) {
            int spinnerPosition = adapter.getPosition(subject.getSelectedSubject());
            holder.subjectSpinner.setSelection(spinnerPosition);
        }

        holder.subjectSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                subject.setName(parent.getItemAtPosition(pos).toString());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Add TextWatchers for each EditText to update Subject fields immediately
        holder.maxMarks.addTextChangedListener(new SimpleTextWatcher(text -> subject.setMaxMarks(Integer.parseInt(text))));
        holder.minMarks.addTextChangedListener(new SimpleTextWatcher(text -> subject.setMinMarks(Integer.parseInt(text))));

        // Handle Date inputs
        holder.startDateTime.addTextChangedListener(new SimpleTextWatcher(text -> {
            try {
                Date date = dateFormat.parse(text); // Convert to Date object
            //    subject.setStartDateTime(date);
                subject.setStartDate(text);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    subject.setStartDateTime( LocalDateTime.parse(text, dateTimeFormatter));
                }
            } catch (ParseException e) {
                e.printStackTrace(); // Handle parse error
            }
        }));

        holder.endDateTime.addTextChangedListener(new SimpleTextWatcher(text -> {
            try {
                Date date = dateFormat.parse(text); // Convert to Date object
              //  subject.setEndDateTime(date);
                subject.setEndDate(text);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    subject.setEndDateTime( LocalDateTime.parse(text, dateTimeFormatter));
                }
            } catch (ParseException e) {
                e.printStackTrace(); // Handle parse error
            }
        }));

        holder.roomNumber.addTextChangedListener(new SimpleTextWatcher(text -> subject.setRoomNo(text)));

        holder.deleteButton.setOnClickListener(v -> {
            subjects.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, subjects.size());
            deleteClickListener.onDeleteClick(position);
        });

        // Use this to reference the non-static method
        holder.startDateTime.setOnClickListener(v -> showDateTimePicker(holder.startDateTime));
        holder.endDateTime.setOnClickListener(v -> showDateTimePicker(holder.endDateTime));
    }

    @Override
    public int getItemCount() {
        return subjects.size();
    }

    public List<Subject> getSubjects() {
        return subjects;
    }

    public static class SubjectViewHolder extends RecyclerView.ViewHolder {
        Spinner subjectSpinner;
        EditText maxMarks, minMarks, startDateTime, endDateTime, roomNumber;
        Button deleteButton;

        public SubjectViewHolder(View itemView) {
            super(itemView);
            subjectSpinner = itemView.findViewById(R.id.subjectSpinner);
            maxMarks = itemView.findViewById(R.id.maxMarks);
            minMarks = itemView.findViewById(R.id.minMarks);
            startDateTime = itemView.findViewById(R.id.startDateTime);
            endDateTime = itemView.findViewById(R.id.endDateTime);
            roomNumber = itemView.findViewById(R.id.roomNumber);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }
    }

    // SimpleTextWatcher class to handle TextWatcher for EditText fields
    private static class SimpleTextWatcher implements TextWatcher {
        private final Consumer<String> onTextChanged;

        public SimpleTextWatcher(Consumer<String> onTextChanged) {
            this.onTextChanged = onTextChanged;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                onTextChanged.accept(s.toString());
            }
        }

        @Override
        public void afterTextChanged(Editable s) {
        }
    }

    public interface OnDeleteClickListener {
        void onDeleteClick(int position);
    }
}
