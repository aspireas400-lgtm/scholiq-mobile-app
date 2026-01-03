package com.scholiq.activity.common.timetable;

import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Period;
import com.scholiq.dto.Section;
import com.scholiq.dto.Staff;
import com.scholiq.dto.TimeDetails;
import com.scholiq.dto.TimeTable;
import com.scholiq.utils.SharedService;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class CreateTimeTableActivity extends AppCompatActivity {

    private Spinner spinnerClass, spinnerSection, spinnerTeacher, spinnerDay, spinnerPeriod, spinner_subject;
    private EditText etTimeFrom, etTimeTo, etDate, etTask;
    private Button btnSave, btnClear;
    private Map<String, List<String>> classSectionsMap;
    private String selectedDate, selectedClass, selectedSection;
    List<String> periodNames = new ArrayList<>();
    List<String> SubjectList = new ArrayList<>();
    List<String> TeacherList = new ArrayList<>();
    List<Staff> staff=new ArrayList<>();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_time_table);
        initViews();
        setupDateField();
        setupButtonListeners();
        initializeClassSectionData();
        setupClassSpinner();
        setupSectionSpinner();
        setupDaySpinner();
    }

    private void setupDaySpinner() {
        String[] daysOfWeek = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, daysOfWeek);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDay.setAdapter(dayAdapter);
    }

    private void initViews() {
        spinnerClass = findViewById(R.id.spinner_class);
        spinnerSection = findViewById(R.id.spinner_section);
        spinnerTeacher = findViewById(R.id.spinner_teacher);
        spinnerDay = findViewById(R.id.spinner_day);
        spinnerPeriod = findViewById(R.id.spinner_period);
        spinner_subject = findViewById(R.id.spinner_subject);

        etTimeFrom = findViewById(R.id.et_time_from);
        etTimeTo = findViewById(R.id.et_time_to);
        etDate = findViewById(R.id.et_date);
        etTask = findViewById(R.id.et_task);  // New field for Today's Task

        btnSave = findViewById(R.id.btn_save);
        btnClear = findViewById(R.id.btn_clear);

        etTimeFrom.setOnClickListener(v -> showTimePickerDialog(etTimeFrom));
        etTimeTo.setOnClickListener(v -> showTimePickerDialog(etTimeTo));

        etDate.setOnClickListener(v -> setupDateField());
    }


    private void showTimePickerDialog(EditText timeField) {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                (view, hourOfDay, minuteOfHour) -> {
                    String amPm = (hourOfDay < 12) ? "AM" : "PM";
                    int hourIn12Format = (hourOfDay == 0) ? 12 : (hourOfDay > 12) ? hourOfDay - 12 : hourOfDay;
                    timeField.setText(String.format(Locale.getDefault(), "%02d:%02d %s", hourIn12Format, minuteOfHour, amPm));
                }, hour, minute, false);
        timePickerDialog.show();
    }

    private void setupDateField() {
        etDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog datePickerDialog = new DatePickerDialog(CreateTimeTableActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        // Use SimpleDateFormat for better date formatting
                        Calendar selectedDate = Calendar.getInstance();
                        selectedDate.set(year, month, dayOfMonth);
                        java.text.SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
                        etDate.setText(sdf.format(selectedDate.getTime()));
                    },
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            datePickerDialog.show();
        });
    }

    @SuppressLint("NewApi")
    private void setupButtonListeners() {
        btnSave.setOnClickListener(v -> {
            // if (validateForm()) {
            if (true) {
                Retrofit retrofit = RetrofitClient.getClient();
                ApiService apiService = retrofit.create(ApiService.class);
                HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
                String token = SharedService.getAuthToken(this);

                TimeTable request = new TimeTable();
                request.setSchoolId(homeUser.getSchoolId());  // Example school ID
                request.setSession(homeUser.getSession());  // Example session
                request.setClassName(selectedClass);
                request.setSection(selectedSection);
                String staffName=spinnerTeacher.getSelectedItem().toString();
                request.setTeacher(staffName);
                Optional<Staff> staffList = staff.stream().filter(x -> x.getName().equalsIgnoreCase(staffName)).findFirst();
                if(staffList.isPresent()){
                    request.setTeacherId(staffList.get().getId());
                }
                request.setDay(spinnerDay.getSelectedItem().toString());
                request.setPeriods(spinnerPeriod.getSelectedItem().toString());
                request.setSubject(spinner_subject.getSelectedItem().toString());
                TimeDetails timeFrom = new TimeDetails();
                timeFrom.setHours(etTimeFrom.getText().toString().split(":")[0]);
                timeFrom.setMinutes(etTimeFrom.getText().toString().split(":")[1]);
                timeFrom.setPeriod(etTimeFrom.getText().toString().split(" ")[1]);

                request.setTimeFrom(timeFrom);
                TimeDetails timeTo = new TimeDetails();
                timeTo.setHours(etTimeTo.getText().toString().split(":")[0]);
                timeTo.setMinutes(etTimeTo.getText().toString().split(":")[1]);
                timeTo.setPeriod(etTimeTo.getText().toString().split(" ")[1]);
                request.setTimeTo(timeTo);

                request.setToday(etDate.getText().toString());

                request.setTask(etTask.getText().toString());

                Call<TimeTable> call = apiService.saveTimetable(request, token);

                call.enqueue(new Callback<TimeTable>() {
                    @Override
                    public void onResponse(Call<TimeTable> call, Response<TimeTable> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(CreateTimeTableActivity.this, "Timetable saved successfully!", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(CreateTimeTableActivity.this, "Failed to save timetable", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<TimeTable> call, Throwable t) {
                        Toast.makeText(CreateTimeTableActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        btnClear.setOnClickListener(v -> clearForm());
    }


    private boolean validateForm() {
        if (spinnerClass.getSelectedItem() == null || spinnerSection.getSelectedItem() == null ||
                spinnerTeacher.getSelectedItem() == null || spinnerDay.getSelectedItem() == null ||
                spinnerPeriod.getSelectedItem() == null || etTimeFrom.getText().toString().isEmpty() ||
                etTimeTo.getText().toString().isEmpty() || etDate.getText().toString().isEmpty() ||
                etTask.getText().toString().isEmpty()) {  // Validate Today's Task field
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void initializeClassSectionData() {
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

        if (masterData != null && masterData.containsKey("periods")) {
            Gson gson = new Gson();
            String classSectionsJson = gson.toJson(masterData.get("periods"));
            List<Period> periods = gson.fromJson(classSectionsJson, new TypeToken<List<Period>>() {
            }.getType());

            for (Period period : periods) {
                periodNames.add(period.getName());
            }
            ArrayAdapter<String> periodsAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, periodNames);
            periodsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerPeriod.setAdapter(periodsAdapter);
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
            ArrayAdapter<String> subjectAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, SubjectList);
            subjectAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner_subject.setAdapter(subjectAdapter);

        } else {
            Toast.makeText(this, "No Subjects data found.", Toast.LENGTH_SHORT).show();
        }

        if (masterData != null && masterData.containsKey("staff")) {
            Gson gson = new Gson();
            String staffJson = gson.toJson(masterData.get("staff"));
            staff = gson.fromJson(staffJson, new TypeToken<List<Staff>>() {
            }.getType());
            for (Staff staffMember : staff) {
                if (staffMember.getName() != null && !staffMember.getName().isEmpty()) {
                    TeacherList.add(staffMember.getName());
                }
            }
            ArrayAdapter<String> teacherAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, TeacherList);
            teacherAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerTeacher.setAdapter(teacherAdapter);
        }
    }

    private void setupClassSpinner() {
        List<String> sortedKeys = new ArrayList<>(classSectionsMap.keySet());
        Collections.sort(sortedKeys);
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, sortedKeys);
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClass.setAdapter(classAdapter);

        spinnerClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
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
        spinnerSection.setAdapter(sectionAdapter);

        spinnerSection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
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
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, sections != null ? sections : new ArrayList<>());
        spinnerSection.setAdapter(sectionAdapter);
    }

    private void clearForm() {
        spinnerClass.setSelection(0);
        spinnerSection.setSelection(0);
        spinnerTeacher.setSelection(0);
        spinnerDay.setSelection(0);
        spinnerPeriod.setSelection(0);
        etTimeFrom.setText("");
        etTimeTo.setText("");
        etDate.setText("");
        etTask.setText("");  // Clear Today's Task field
    }
}
