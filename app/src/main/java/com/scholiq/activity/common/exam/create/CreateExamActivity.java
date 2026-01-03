package com.scholiq.activity.common.exam.create;// src/main/java/com/example/app/CreateExamActivity.java

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.activity.common.exam.view.ExamViwActivity;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Section;
import com.scholiq.dto.exam.Exam;
import com.scholiq.dto.exam.Subject;
import com.scholiq.utils.SharedService;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class CreateExamActivity extends AppCompatActivity {

    private EditText examName, startDateTime, endDateTime, duration, examHall;
    private Spinner examTypeSpinner, classSpinner, sectionSpinner;
    private Button addSubjectButton, saveExamButton;
    private RecyclerView subjectRecyclerView;
    private SubjectAdapter subjectAdapter;
    private List<Subject> subjects;
    private Map<String, List<String>> classSectionsMap;
    List<String> SubjectList = new ArrayList<>();
    private String selectedDate, selectedClass, selectedSection;
    private Calendar calendar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_exam);

        // Initialize views
        examName = findViewById(R.id.examName);
        examTypeSpinner = findViewById(R.id.examTypeSpinner);
        classSpinner = findViewById(R.id.classSpinner);
        sectionSpinner = findViewById(R.id.sectionSpinner);
        addSubjectButton = findViewById(R.id.addSubjectButton);
        subjectRecyclerView = findViewById(R.id.subjectRecyclerView);
        startDateTime = findViewById(R.id.startDateTime);
        endDateTime = findViewById(R.id.endDateTime);
        duration = findViewById(R.id.duration);
        examHall = findViewById(R.id.examHall);
        saveExamButton = findViewById(R.id.saveExamButton);

        // Initialize subject list and adapter

        initializeClassSectionData();
        setupClassSpinner();
        setupSectionSpinner();
        subjects = new ArrayList<>();
        subjectAdapter = new SubjectAdapter(this, subjects, SubjectList, position -> {
            subjects.remove(position);
            subjectAdapter.notifyItemRemoved(position);
        });
        subjectRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        subjectRecyclerView.setAdapter(subjectAdapter);

        // Handle adding new subject entries
        addSubjectButton.setOnClickListener(v -> {
            subjects.add(new Subject()); // Add a blank subject entry
            subjectAdapter.notifyItemInserted(subjects.size() - 1);
        });

        startDateTime.setOnClickListener(v -> showDateTimePicker(startDateTime));
        endDateTime.setOnClickListener(v -> showDateTimePicker(endDateTime));

        // Handle save exam button
        saveExamButton.setOnClickListener(v -> saveExamData());
    }

    private void initializeClassSectionData() {
        ArrayAdapter<String> examTypeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, Arrays.asList("Written", "Practical", "Oral"));
        examTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        examTypeSpinner.setAdapter(examTypeAdapter);
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = SharedService.getMasterDataFromSharedPreferences(this);
        if (masterData != null && masterData.containsKey("classSections")) {
            Gson gson = new Gson();
            String classSectionsJson = gson.toJson(masterData.get("classSections"));
            List<ClassSection> classSections = gson.fromJson(classSectionsJson, new TypeToken<List<ClassSection>>() {
            }.getType());

            for (ClassSection classSection : classSections) {
                List<String> sectionNames = new ArrayList<>();
                if (classSection.getSections() != null) {
                    for (Section section : classSection.getSections()) {
                        sectionNames.add(section.getName());
                    }
                }
                classSectionsMap.put(classSection.getName(), sectionNames);
            }
        } else {
            Toast.makeText(this, "No class sections data found.", Toast.LENGTH_SHORT).show();
        }

        if (masterData != null && masterData.containsKey("subjects")) {
            Gson gson = new Gson();
            String subjects = gson.toJson(masterData.get("subjects"));
            List<com.scholiq.dto.Subject> classSections = gson.fromJson(subjects, new TypeToken<List<com.scholiq.dto.Subject>>() {
            }.getType());

            for (com.scholiq.dto.Subject subject : classSections) {
                if (subject.getName() != null && !subject.getName().isEmpty()) {
                    SubjectList.add(subject.getName());
                }
            }
        } else {
            Toast.makeText(this, "No Subjects data found.", Toast.LENGTH_SHORT).show();
        }
    }


    private void setupClassSpinner() {
        List<String> sortedKeys;
        if (classSectionsMap == null || classSectionsMap.isEmpty()) {
            sortedKeys = new ArrayList<>();
            sortedKeys.add("No classes available");
        } else {
            sortedKeys = new ArrayList<>(classSectionsMap.keySet());
            Collections.sort(sortedKeys);
        }
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                sortedKeys
        );
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        classSpinner.setAdapter(classAdapter);

        classSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedClass = parent.getItemAtPosition(position).toString();
                updateSectionSpinner();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupSectionSpinner() {
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>());
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sectionSpinner.setAdapter(sectionAdapter);

        sectionSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSection = parent.getItemAtPosition(position).toString();

            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void updateSectionSpinner() {
        List<String> sections = classSectionsMap.get(selectedClass);
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, sections != null ? sections : new ArrayList<>());
        sectionSpinner.setAdapter(sectionAdapter);
    }

    private void showDateTimePicker(EditText dateTimeField) {
        calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    // Show time picker after date selection
                    TimePickerDialog timePickerDialog = new TimePickerDialog(this,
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

    private void saveExamData() {
        String examNameText = examName.getText().toString().trim();
        String examType = examTypeSpinner.getSelectedItem() != null ? examTypeSpinner.getSelectedItem().toString() : "";
        String className = classSpinner.getSelectedItem() != null ? classSpinner.getSelectedItem().toString() : "";
        String sectionName = sectionSpinner.getSelectedItem() != null ? sectionSpinner.getSelectedItem().toString() : "";
        String startDateTimeText = startDateTime.getText().toString().trim();
        String endDateTimeText = endDateTime.getText().toString().trim();
        String durationText = duration.getText().toString().trim();
        String examHallText = examHall.getText().toString().trim();

        if (examNameText.isEmpty() || examType.isEmpty() || className.isEmpty() || sectionName.isEmpty() ||
                startDateTimeText.isEmpty() || endDateTimeText.isEmpty() || durationText.isEmpty() || examHallText.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (subjects == null || subjects.isEmpty()) {
            Toast.makeText(this, "Please add at least one subject.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int durationValue = Integer.parseInt(durationText);

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            dateFormat.setLenient(false);
            List<Subject> subjects = subjectAdapter.getSubjects();
            for (Subject subject : subjects) {
                Log.d("Subject Data", "Subject: " + subject.getSelectedSubject() +
                        ", Max Marks: " + subject.getMaxMarks() +
                        ", Min Marks: " + subject.getMinMarks() +
                        ", Start Time: " + subject.getStartDateTime() +
                        ", End Time: " + subject.getEndDateTime() +
                        ", Room: " + subject.getRoomNo());
            }

            // Reset form fields
            examName.setText("");
            duration.setText("");
            examHall.setText("");
            Retrofit retrofit = RetrofitClient.getClient();
            ApiService apiService = retrofit.create(ApiService.class);
            String token = SharedService.getAuthToken(this);
            HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
            Exam exam = new Exam();
            // Define the date-time format
            DateTimeFormatter formatter = null;  // or a custom format like: DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            }

// Convert the Strings to LocalDateTime
            LocalDateTime startDateTime = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startDateTime = LocalDateTime.parse(startDateTimeText, formatter);
            }
            LocalDateTime endDateTime = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                endDateTime = LocalDateTime.parse(endDateTimeText, formatter);
            }
            exam.setName(examNameText);
            exam.setType(examType);
            exam.setClassName(className);
            exam.setSection(sectionName);
            exam.setSchoolId(homeUser.getSchoolId());
            exam.setSession(homeUser.getSession());
            exam.setStartDate(startDateTimeText);
            exam.setEndDate(endDateTimeText);
            exam.setStartDateTime(startDateTime);
            exam.setEndDateTime(endDateTime);
            exam.setDuration(durationValue);
            exam.setExamHall(examHallText);
            exam.setSubjects(subjects);
            apiService.createExam(exam, token)
                    .enqueue(new Callback<Exam>() {
                        @Override
                        public void onResponse(Call<Exam> call, Response<Exam> response) {
                            if (response.isSuccessful()) {
                                Log.d("Success", "Exam created successfully: " + response.body());
                                Toast.makeText(getApplicationContext(), "Exam created successfully!", Toast.LENGTH_SHORT).show();
                                Intent intent = new Intent(CreateExamActivity.this, ExamViwActivity.class);
                                startActivity(intent);  // Start the new activity
                                finish();
                            } else {
                                Log.e("Error", "Failed to create exam: " + response.message());
                                Toast.makeText(getApplicationContext(), "Failed to create exam. Please try again.", Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<Exam> call, Throwable t) {
                            Log.e("Failure", "Error creating exam: " + t.getMessage());
                            Toast.makeText(getApplicationContext(), "Error creating exam. Check your internet connection.", Toast.LENGTH_SHORT).show();
                        }
                    });
            subjects.clear();
            subjectAdapter.notifyDataSetChanged();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid duration value. Please enter a valid number.", Toast.LENGTH_SHORT).show();
            Log.e("NumberFormatException", "Error parsing duration: " + e.getMessage());
        } catch (Exception e) {
            Toast.makeText(this, "An unexpected error occurred. Please try again.", Toast.LENGTH_SHORT).show();
            Log.e("Exception", "Unexpected error: " + e.getMessage());
        }
    }
}
