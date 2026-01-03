package com.scholiq.activity.common.attendance;

import android.app.DatePickerDialog;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.Attendance;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Section;
import com.scholiq.dto.Student;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class TakeAttendanceFragment extends Fragment {
    private Spinner classSpinner, sectionSpinner, selectAllStatusSpinner;
    private RecyclerView recyclerView;
    private AttendanceAdapter attendanceAdapter;
    private Button saveAttendanceButton, selectDateButton;
    private CheckBox selectAllCheckBox;
    private Map<String, List<String>> classSectionsMap;
    private String selectedDate, selectedClass, selectedSection;
    private List<Student> studentList;
    private LinearLayout selectAllRow;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_take_attendance, container, false);
        recyclerView = view.findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        selectAllRow = view.findViewById(R.id.selectAllRow);
        classSpinner = view.findViewById(R.id.classSpinner);
        sectionSpinner = view.findViewById(R.id.sectionSpinner);
        selectDateButton = view.findViewById(R.id.selectDateButton);
        saveAttendanceButton = view.findViewById(R.id.saveAttendanceButton);
        selectAllCheckBox = view.findViewById(R.id.selectAllCheckBox);
        selectAllStatusSpinner = view.findViewById(R.id.selectAllStatusSpinner);
        initializeClassSectionData();
        selectDateButton.setOnClickListener(v -> showDatePicker());
        setupClassSpinner();
        setupSectionSpinner();
        setupSelectAllStatusSpinner();
        saveAttendanceButton.setOnClickListener(v -> saveAttendance());
        selectAllCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (attendanceAdapter != null) {
                attendanceAdapter.selectAll(isChecked);
            }
        });
        return view;
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(), (view, year, month, dayOfMonth) -> {
            selectedDate = year + "-" + (month + 1) + "-" + dayOfMonth;
            selectDateButton.setText(selectedDate);
            fetchStudentList();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = SharedService.getMasterDataFromSharedPreferences(getContext());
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
            Toast.makeText(getContext(), "No class sections data found.", Toast.LENGTH_SHORT).show();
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
                getContext(),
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
                fetchStudentList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupSectionSpinner() {
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, new ArrayList<>());
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sectionSpinner.setAdapter(sectionAdapter);

        sectionSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSection = parent.getItemAtPosition(position).toString();
                fetchStudentList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void updateSectionSpinner() {
        List<String> sections = classSectionsMap.get(selectedClass);
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, sections != null ? sections : new ArrayList<>());
        sectionSpinner.setAdapter(sectionAdapter);
    }

    private void fetchStudentList() {
        if (selectedDate != null && (selectedClass != null || selectedSection != null)) {
            Retrofit retrofit = RetrofitClient.getClient();
            ApiService apiService = retrofit.create(ApiService.class);
            HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
            String token = SharedService.getAuthToken(getContext());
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
                        displayStudents();
                    } else {
                        Toast.makeText(getContext(), "Failed to fetch student list", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<List<Student>> call, Throwable t) {
                    Toast.makeText(getContext(), "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            Toast.makeText(getContext(), "Please select a date, class, and section", Toast.LENGTH_SHORT).show();
        }
    }

    private void displayStudents() {
        attendanceAdapter = new AttendanceAdapter(studentList, student -> {
        });
        recyclerView.setAdapter(attendanceAdapter);
        selectAllRow.setVisibility(View.VISIBLE);
    }

    private void saveAttendance() {
        if (studentList == null || studentList.isEmpty()) {
            Toast.makeText(getContext(), "No students to save attendance for.", Toast.LENGTH_SHORT).show();
            return;
        }
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
        String token = SharedService.getAuthToken(getContext());
        List<Attendance> attendances = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            studentList.forEach(student -> {
                if (student.isSelected() && selectedDate!=null) {
                    String className=classSpinner.getSelectedItem().toString();
                    String section=sectionSpinner.getSelectedItem().toString();
                    Attendance attendance = new Attendance();
                    attendance.setStudentId(student.getId());
                    attendance.setName(student.getStudentName());
                    attendance.setStatus(student.getAttendanceStatus());
                    attendance.setDateStr(selectedDate);
                    attendance.setRollNumber(student.getRollNo());
                    attendance.setSchoolId(homeUser.getSchoolId());
                    attendance.setSession(homeUser.getSession());
                    attendance.setType("Student");
                    //  classSpinner, sectionSpinner
                    attendance.setClassName(className);
                    attendance.setSection(section);
                    attendances.add(attendance);
                }
            });
        }
        if(attendances.size()>0) {
            Call<Void> saveAttendanceCall = apiService.saveAttendance(attendances, token);
            saveAttendanceCall.enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    if (response.isSuccessful()) {
                        Toast.makeText(getContext(), "AttendanceActivity saved successfully", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Failed to save attendance", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<Void> call, Throwable t) {
                    Toast.makeText(getContext(), "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }else{
            Toast.makeText(getContext(), "Please select students for save", Toast.LENGTH_SHORT).show();

        }
    }

    private void setupSelectAllStatusSpinner() {
        selectAllStatusSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (attendanceAdapter != null) {
                    String status = parent.getItemAtPosition(position).toString();
                    attendanceAdapter.updateAllAttendanceStatus(status);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }
}
