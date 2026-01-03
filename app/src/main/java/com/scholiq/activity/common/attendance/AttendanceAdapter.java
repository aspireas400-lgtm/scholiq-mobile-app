package com.scholiq.activity.common.attendance;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.Student;

import java.util.List;

public class AttendanceAdapter extends RecyclerView.Adapter<AttendanceAdapter.AttendanceViewHolder> {

    private List<Student> studentList;
    private AttendanceUpdateListener attendanceUpdateListener;
    private boolean isAllSelected = false;

    public void updateAllAttendanceStatus(String status) {
        for (Student student : studentList) {
            student.setAttendanceStatus(status);
        }
        notifyDataSetChanged();
    }

    public interface AttendanceUpdateListener {
        void onAttendanceUpdated(Student student);
    }

    public AttendanceAdapter(List<Student> studentList, AttendanceUpdateListener attendanceUpdateListener) {
        this.studentList = studentList;
        this.attendanceUpdateListener = attendanceUpdateListener;
    }

    public void selectAll(boolean select) {
        isAllSelected = select;
        for (Student student : studentList) {
            student.setSelected(select);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AttendanceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_attendance, parent, false);
        return new AttendanceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AttendanceViewHolder holder, int position) {
        Student student = studentList.get(position);
        holder.bind(student);
        holder.attendanceCheckBox.setChecked(isAllSelected || student.isSelected());
    }

    @Override
    public int getItemCount() {
        return studentList.size();
    }

    class AttendanceViewHolder extends RecyclerView.ViewHolder {
        TextView nameTextView;
        TextView rollTextView;
        TextView classSectionTextView;
        CheckBox attendanceCheckBox;
        ImageView studentPhoto;
        Spinner attendanceStatusSpinner;
        EditText reasonEditText;

        AttendanceViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            rollTextView = itemView.findViewById(R.id.rollTextView);
            classSectionTextView = itemView.findViewById(R.id.classSectionTextView);
            attendanceCheckBox = itemView.findViewById(R.id.attendanceCheckBox);
            studentPhoto = itemView.findViewById(R.id.studentPhoto);
            attendanceStatusSpinner = itemView.findViewById(R.id.attendanceStatusSpinner);
            reasonEditText = itemView.findViewById(R.id.reasonEditText);
        }

        void bind(Student student) {
            attendanceCheckBox.setChecked(student.isSelected());
            nameTextView.setText("Name: " + student.getStudentName());
            rollTextView.setText("Roll No: " + student.getRollNo());
            classSectionTextView.setText("Class: " + student.getClassName() + ", Section: " + student.getSection());

            // Set student photo if available
            byte[] photoByteArray = student.getStudentPhoto();
            if (photoByteArray != null && photoByteArray.length > 0) {
                Bitmap bitmap = BitmapFactory.decodeByteArray(photoByteArray, 0, photoByteArray.length);
                studentPhoto.setImageBitmap(bitmap);
            } else {
                studentPhoto.setImageResource(R.drawable.ic_account);
            }

            // Set spinner to reflect student's current attendance status
            ArrayAdapter<String> statusAdapter = (ArrayAdapter<String>) attendanceStatusSpinner.getAdapter();
            if (statusAdapter != null) {
                int spinnerPosition = statusAdapter.getPosition(student.getAttendanceStatus());
                attendanceStatusSpinner.setSelection(spinnerPosition);
            }

            // Update attendance status when spinner selection changes
            attendanceStatusSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    String selectedStatus = parent.getItemAtPosition(position).toString();
                    student.setAttendanceStatus(selectedStatus);
                    attendanceUpdateListener.onAttendanceUpdated(student);
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                    // No action needed
                }
            });

            // Update student selection when checkbox state changes
            attendanceCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                student.setSelected(isChecked);
                attendanceUpdateListener.onAttendanceUpdated(student);
            });
        }
    }
}
