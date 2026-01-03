package com.scholiq.activity.staff.grade;

import android.annotation.SuppressLint;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.Grade;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Section;
import com.scholiq.dto.Student;
import com.scholiq.dto.exam.Exam;
import com.scholiq.dto.exam.Result;
import com.scholiq.dto.exam.Subject;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class MarksUploadActivity extends AppCompatActivity {

    private Spinner spinnerClass, spinnerSection, spinnerStudent, spinnerExamName, spinnerSubject, spinner_grade;
    private TextView text_subject_value, text_exam_name_value,
            text_max_marks_value, text_min_marks_value;
    private EditText text_theory_value, text_total_value, text_practical_value;
    private Button submitButton;
    private Map<String, List<String>> classSectionsMap;
    private String selectedClass, selectedSection;
    private List<Student> studentList;

    private List<Grade> gradList;
    ;
    private List<Exam> examList;
    private List<Subject> subjectListValue;
    ApiService apiService;
    private Student student;
    private Exam selectedExam;
    String selectedSubject;
    private Result resultResponse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_marks_upload);
        Retrofit retrofit = RetrofitClient.getClient();

        submitButton = findViewById(R.id.submit_button_marks);

        text_subject_value = findViewById(R.id.text_subject_value);
        text_exam_name_value = findViewById(R.id.text_exam_name_value);
        text_max_marks_value = findViewById(R.id.text_max_marks_value);
        text_min_marks_value = findViewById(R.id.text_min_marks_value);
        spinner_grade = findViewById(R.id.spinner_grade);
        spinnerSubject = findViewById(R.id.spinner_subject_marks);
        text_theory_value = findViewById(R.id.text_theory_value);
        text_total_value = findViewById(R.id.text_total_value);
        text_practical_value = findViewById(R.id.text_practical_value);

        apiService = retrofit.create(ApiService.class);
        spinnerClass = findViewById(R.id.spinner_class_marks);
        spinnerSection = findViewById(R.id.spinner_section_marks);
        spinnerStudent = findViewById(R.id.spinner_student_name);
        spinnerExamName = findViewById(R.id.spinner_exam_name_marks);
        spinnerSubject = findViewById(R.id.spinner_subject_marks);

        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateTotal();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };

        text_theory_value.addTextChangedListener(textWatcher);
        text_practical_value.addTextChangedListener(textWatcher);
        initializeClassSectionData();
        setupSpinners();

// Define the payload
        handleForSubmitButton();
    }

    private void handleForSubmitButton() {

        submitButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Subject subject = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    subject = examList.stream()
                            .filter(exam -> exam.getName().equals(selectedExam.getName()))
                            .findFirst()
                            .orElseThrow(() -> new RuntimeException("Exam not found"))
                            .getSubjects().stream()
                            .filter(sub -> sub.getName().equals(selectedSubject))
                            .findFirst()
                            .orElseThrow(() -> new RuntimeException("Subject not found"));
                }
                String token = SharedService.getAuthToken(MarksUploadActivity.this);
                HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(MarksUploadActivity.this);
                Result result = new Result();
                result.setSubject(selectedSubject);
                result.setName(selectedExam.getName());
                if (subject != null) {
                    result.setMaxMarks(String.valueOf(subject.getMaxMarks()));
                    result.setMinMarks(String.valueOf(subject.getMinMarks()));
                }
                if (!text_theory_value.getText().toString().isEmpty()) {
                    result.setTheory(text_theory_value.getText().toString());
                }
                if (!text_practical_value.getText().toString().isEmpty()) {
                    result.setPractical(text_practical_value.getText().toString());
                }
                if (!text_total_value.getText().toString().isEmpty()) {
                    result.setTotal(text_total_value.getText().toString());
                }
                if (spinner_grade.getSelectedItem() != null) {
                    result.setGrade(spinner_grade.getSelectedItem().toString());
                } else {
                    result.setGrade(""); // or handle as needed
                }
                result.setClassName(student.getClassName());
                result.setSection(student.getSection());
                result.setAdmissionNo(student.getAdmissionNo());
                result.setStudentName(student.getStudentName());
                result.setStudentId(student.getId());
                result.setRollNumber(student.getRollNo());
                result.setSchoolId(homeUser.getSchoolId());
                result.setSession(homeUser.getSession());
                if (resultResponse != null) {
                    result.setId(resultResponse.getId());
                }
                Call<Result> call = apiService.updateResults(result, token);
                call.enqueue(new Callback<Result>() {
                    @Override
                    public void onResponse(Call<Result> call, Response<Result> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(MarksUploadActivity.this, "Marks uploaded successfully!", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(MarksUploadActivity.this, "Failed to upload marks. Please try again.", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Result> call, Throwable t) {
                        Toast.makeText(MarksUploadActivity.this, "Marks saving failure", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void setupSpinners() {
        setupClassSpinner();
        setupSectionSpinner();
        setupExamSpinner(); // Setting up the exam spinner
        setupSubjectSpinner();
        setupSubjectSpinnerListener();
        setupStudentSpinnerListener();
    }


    private void updateTotal() {
        String theoryText = text_theory_value.getText().toString();
        String practicalText = text_practical_value.getText().toString();

        int theoryValue = theoryText.isEmpty() ? 0 : Integer.parseInt(theoryText);
        int practicalValue = practicalText.isEmpty() ? 0 : Integer.parseInt(practicalText);

        int totalValue = theoryValue + practicalValue;
        text_total_value.setText(String.valueOf(totalValue));
    }

    private void setupSubjectSpinnerListener() {
        spinnerSubject.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSubject = parent.getItemAtPosition(position).toString();
                text_subject_value.setText(selectedSubject);
                Toast.makeText(MarksUploadActivity.this, "Selected Subject: " + selectedSubject, Toast.LENGTH_SHORT).show();
                checkForExistResultPresentOrNotBasedOnStudentAndExam();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupSubjectSpinner() {
        // Initial empty adapter for subject spinner
        ArrayAdapter<String> subjectAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>());
        subjectAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSubject.setAdapter(subjectAdapter);
    }

    private void setupClassSpinner() {
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>(classSectionsMap.keySet()));
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClass.setAdapter(classAdapter);
        spinnerClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedClass = parent.getItemAtPosition(position).toString();
                updateSectionSpinner();
                fetchStudentAndExamDetails();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupSectionSpinner() {
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>());
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSection.setAdapter(sectionAdapter);
        spinnerSection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSection = parent.getItemAtPosition(position).toString();
                fetchStudentAndExamDetails();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupStudentSpinnerListener() {
        spinnerStudent.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedStudent = parent.getItemAtPosition(position).toString();
                Toast.makeText(MarksUploadActivity.this, "Selected Student: " + selectedStudent, Toast.LENGTH_SHORT).show();
                String[] studentDetails = selectedStudent.split("/");
                String admissionNo = studentDetails[0]; // Assuming admission number is the first part of the string
                String rollNo = studentDetails[1]; // Assuming roll number is the second part of the string
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    student = studentList.stream()
                            .filter(s -> (admissionNo.isEmpty() || s.getAdmissionNo().equals(admissionNo)) &&
                                    (rollNo.isEmpty() || s.getRollNo().equals(rollNo)))
                            .findFirst()
                            .orElse(null);
                }
                checkForExistResultPresentOrNotBasedOnStudentAndExam();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void updateSectionSpinner() {
        List<String> sections = classSectionsMap.get(selectedClass);
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, sections != null ? sections : new ArrayList<>());
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSection.setAdapter(sectionAdapter);
    }

    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = SharedService.getMasterDataFromSharedPreferences(this);
        if (masterData != null && masterData.containsKey("classSections")) {
            String classSectionsJson = new Gson().toJson(masterData.get("classSections"));
            List<ClassSection> classSections = new Gson().fromJson(classSectionsJson, new TypeToken<List<ClassSection>>() {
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
        }
        if (masterData != null && masterData.containsKey("grade")) {
            String gradesJson = new Gson().toJson(masterData.get("grade"));
            gradList = new Gson().fromJson(gradesJson, new TypeToken<List<Grade>>() {
            }.getType());
            List<String> gradeNames = new ArrayList<>();
            if (gradList != null) {
                for (Grade grade : gradList) {
                    gradeNames.add(grade.getName());
                }
                Collections.sort(gradeNames); // Sort the grade names
            }
            ArrayAdapter<String> gradeAdapter = new ArrayAdapter<>(MarksUploadActivity.this, android.R.layout.simple_spinner_item, gradeNames);
            gradeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner_grade.setAdapter(gradeAdapter);
        }
    }


    private void fetchStudentAndExamDetails() {
        selectedClass = (String) spinnerClass.getSelectedItem();
        selectedSection = (String) spinnerSection.getSelectedItem();
        String token = SharedService.getAuthToken(this);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        if (selectedClass != null && !selectedClass.isEmpty()) {
            fetchExamsByClassSectionSession(selectedClass, selectedSection, homeUser.getSession(), homeUser.getSchoolId(), token);
        } else {
            fetchExamsBySessionAndSchool(homeUser.getSession(), homeUser.getSchoolId(), token);
        }
        Call<List<Student>> studentCall = apiService.getStudentList(
                selectedClass,
                selectedSection,
                homeUser.getSchoolId(),
                homeUser.getSession(),
                token
        );
        studentCall.enqueue(new Callback<List<Student>>() {
            @Override
            public void onResponse(Call<List<Student>> call, Response<List<Student>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    studentList = response.body();
                    List<String> studentNames = new ArrayList<>();
                    for (Student student : studentList) {
                        if (student.getClassName() != null && selectedClass != null && student.getClassName().trim().equals(selectedClass.trim())) {
                            if (student.getSection() != null && selectedSection != null && student.getSection().trim().equals(selectedSection.trim())) {
                                // Case 1: Class and section match
                                studentNames.add(student.getAdmissionNo() + "/" + student.getRollNo() + "/" + student.getStudentName() + "/" + student.getClassName() + "/" + student.getSection());
                            } else {
                                // Case 2: Only class matches
                                studentNames.add(student.getRollNo() + " " + student.getStudentName() + " " + student.getClassName() + " " + student.getSection());
                            }
                        } else {
                            // Case 3: Class and section don't match or class is null/empty
                            studentNames.add(student.getRollNo() + " " + student.getStudentName() + " " + student.getClassName() + " " + student.getSection());
                        }
                    }
                    ArrayAdapter<String> studentAdapter = new ArrayAdapter<>(MarksUploadActivity.this, android.R.layout.simple_spinner_item, studentNames);
                    studentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerStudent.setAdapter(studentAdapter);
                }
            }

            @Override
            public void onFailure(Call<List<Student>> call, Throwable t) {
                System.out.println("Error: " + t.getMessage());
            }
        });
    }


    private void fetchExamsByClassSectionSession(String className, String section, String session, Long schoolId, String token) {
        Call<List<Exam>> call = apiService.getExamsByClassSectionSession(className, section, session, schoolId, token);
        call.enqueue(new Callback<List<Exam>>() {
            @Override
            public void onResponse(Call<List<Exam>> call, Response<List<Exam>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    examList = response.body();
                    List<String> studentNames = new ArrayList<>();
                    for (Exam student : examList) {
                        studentNames.add(student.getName() + " - " + student.getType());
                    }

                    ArrayAdapter<String> studentAdapter = new ArrayAdapter<>(MarksUploadActivity.this, android.R.layout.simple_spinner_item, studentNames);
                    studentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerExamName.setAdapter(studentAdapter);
                }
            }

            @Override
            public void onFailure(Call<List<Exam>> call, Throwable t) {
            }
        });
    }

    private void fetchExamsBySessionAndSchool(String session, Long schoolId, String token) {
        Call<List<Exam>> call = apiService.getExamsBySessionAndSchool(session, schoolId, token);
        call.enqueue(new Callback<List<Exam>>() {
            @Override
            public void onResponse(Call<List<Exam>> call, Response<List<Exam>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    examList = response.body();
                    List<String> studentNames = new ArrayList<>();
                    for (Exam student : examList) {
                        studentNames.add(student.getName() + " - " + student.getType());
                    }

                    ArrayAdapter<String> studentAdapter = new ArrayAdapter<>(MarksUploadActivity.this, android.R.layout.simple_spinner_item, studentNames);
                    studentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerExamName.setAdapter(studentAdapter);
                }
            }

            @Override
            public void onFailure(Call<List<Exam>> call, Throwable t) {
            }
        });
    }

    private void setupExamSpinner() {
        spinnerExamName.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (examList != null && position < examList.size()) {
                    selectedExam = examList.get(position);
                    updateSubjectSpinner(selectedExam); // Update subjects based on selected exam
                    text_exam_name_value.setText(selectedExam.getName());
                    checkForExistResultPresentOrNotBasedOnStudentAndExam();
                }

            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void updateSubjectSpinner(Exam selectedExam) {
        List<String> subjectNames = new ArrayList<>();
        for (Subject subject : selectedExam.getSubjects()) {
            subjectNames.add(subject.getName());
            text_max_marks_value.setText(String.valueOf(subject.getMaxMarks()));
            text_min_marks_value.setText(String.valueOf(subject.getMinMarks()));
        }
        ArrayAdapter<String> subjectAdapter = new ArrayAdapter<>(MarksUploadActivity.this, android.R.layout.simple_spinner_item, subjectNames);
        subjectAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSubject.setAdapter(subjectAdapter);
    }


    private void checkForExistResultPresentOrNotBasedOnStudentAndExam() {
        try {
            String token = SharedService.getAuthToken(this);
            HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
            if (selectedSubject != null && selectedExam != null && student != null) {
                Call<Result> call = apiService.getResultByStudentAndExam(student.getId(), selectedExam.getName(), selectedSubject, homeUser.getSchoolId(), homeUser.getSession(), token);
                call.enqueue(new Callback<Result>() {
                    @SuppressLint("SetTextI18n")
                    @Override
                    public void onResponse(Call<Result> call, Response<Result> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            resultResponse = response.body();
                            if (resultResponse != null) {
                                if (resultResponse.getTheory() != null) {
                                    try {
                                        text_theory_value.setText(resultResponse.getTheory());
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        text_theory_value.setText("0"); // Or handle as needed
                                    }
                                }

                                if (resultResponse.getPractical() != null) {
                                    try {
                                        text_practical_value.setText(resultResponse.getPractical());
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        text_practical_value.setText("0"); // Or handle as needed
                                    }
                                }

                                if (resultResponse.getTotal() != null) {
                                    try {
                                        text_total_value.setText(resultResponse.getTotal());
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        text_total_value.setText("0"); // Or handle as needed
                                    }
                                }
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<Result> call, Throwable t) {
                    }
                });
            }
        } catch (Exception exception) {
            System.out.println(exception);
        }
    }
}
