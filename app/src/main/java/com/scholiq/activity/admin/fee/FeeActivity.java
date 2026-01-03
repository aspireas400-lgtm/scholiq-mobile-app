package com.scholiq.activity.admin.fee;

import static com.scholiq.utils.SharedService.getMasterDataFromSharedPreferences;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.activity.student.fee.FeeStatusAdapter;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.FeeDeposit;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Section;
import com.scholiq.dto.Student;
import com.scholiq.dto.Subject;
import com.scholiq.utils.SharedService;

import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class FeeActivity extends AppCompatActivity {
    private ApiService apiService;
    private HomeUser homeUser;
    private RecyclerView feeStatusRecyclerView;
    private FeeStatusAdapter feeStatusAdapter;
    private Spinner spinnerClass, spinnerSection, spinnerMonth;
    private AutoCompleteTextView autoCompleteStudentName;
    private RecyclerView recyclerViewFees;
    private ProgressBar progressBar;

    private Map<String, List<String>> classSectionsMap;
    private String selectedClass = "";
    private String selectedSection = "";
    private String selectedMonth = "";
    private List<String> subjects = new ArrayList<>();
    private List<Student> studentList = new ArrayList<>();
    private ArrayAdapter<String> classAdapter;
    private ArrayAdapter<String> sectionAdapter;
    private ArrayAdapter<String> monthAdapter;
    private ArrayAdapter<String> studentAdapter;
    private Student selectedStudent = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fee);

        initializeViews();
        initializeClassSectionData();
        setupSpinners();
        setupAutoComplete();
        setupListeners();
    }

    private void initializeViews() {
        spinnerClass = findViewById(R.id.spinnerClass);
        spinnerSection = findViewById(R.id.spinnerSection);
        spinnerMonth = findViewById(R.id.spinnerMonth);
        autoCompleteStudentName = findViewById(R.id.autoCompleteStudentName);
        recyclerViewFees = findViewById(R.id.recyclerViewFees);
        progressBar = findViewById(R.id.progressBar);

        recyclerViewFees.setLayoutManager(new LinearLayoutManager(this));


        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        apiService.getAllStudentBySchoolIdAndSession(
                homeUser.getSchoolId(),
                homeUser.getSession(),
                token
        ).enqueue(new Callback<List<Student>>() {
            @Override
            public void onResponse(Call<List<Student>> call, Response<List<Student>> response) {
                hideLoading();
                if (response.isSuccessful() && response.body() != null) {
                    studentList = response.body();
                }
            }

            @Override
            public void onFailure(Call<List<Student>> call, Throwable t) {
                hideLoading();
            }
        });
    }

    private void setupSpinners() {
        // Setup Class Spinner with data from classSectionsMap
        List<String> classes = new ArrayList<>();
        classes.add("Select Class");
        classes.addAll(classSectionsMap.keySet());
        classAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, classes);
        spinnerClass.setAdapter(classAdapter);

        // Setup Section Spinner (initially empty)
        sectionAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new ArrayList<>());
        spinnerSection.setAdapter(sectionAdapter);

        // Setup Month Spinner
        List<String> months = Arrays.asList("Select Month", "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December");
        monthAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, months);
        spinnerMonth.setAdapter(monthAdapter);
    }

    private void setupAutoComplete() {
        studentAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
        autoCompleteStudentName.setAdapter(studentAdapter);
        autoCompleteStudentName.setThreshold(1);

        // Add TextWatcher for real-time filtering
        autoCompleteStudentName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Show dropdown when user starts typing or when the field is clicked
                if (autoCompleteStudentName.isPerformingCompletion()) {
                    return;
                }
                updateStudentSuggestions(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Show all suggestions when the field is clicked
        autoCompleteStudentName.setOnClickListener(v -> {
            if (autoCompleteStudentName.getText().toString().isEmpty()) {
                autoCompleteStudentName.showDropDown();
                updateStudentSuggestions("");
            }
        });
    }

    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = getMasterDataFromSharedPreferences(this);

        if (masterData == null) {
            Toast.makeText(this, "No master data found.", Toast.LENGTH_SHORT).show();
            return;
        }

        Gson gson = new Gson();

        // Initialize Class Sections
        if (masterData.containsKey("classSections")) {
            String classSectionsJson = gson.toJson(masterData.get("classSections"));
            List<ClassSection> classSections = gson.fromJson(classSectionsJson,
                    new TypeToken<List<ClassSection>>() {
                    }.getType());

            if (classSections != null) {
                for (ClassSection classSection : classSections) {
                    if (classSection != null && classSection.getName() != null) {
                        List<String> sectionNames = new ArrayList<>();
                        if (classSection.getSections() != null) {
                            for (Section section : classSection.getSections()) {
                                if (section != null && StringUtils.isNotEmpty(section.getName())) {
                                    sectionNames.add(section.getName());
                                }
                            }
                        }
                        classSectionsMap.put(classSection.getName(), sectionNames);
                    }
                }
            }
        }

        // Initialize Subjects
        if (masterData.containsKey("subjects")) {
            String subjectJson = gson.toJson(masterData.get("subjects"));
            List<Subject> subjectList = gson.fromJson(subjectJson,
                    new TypeToken<List<Subject>>() {
                    }.getType());

            if (subjectList != null) {
                for (Subject subject : subjectList) {
                    if (subject != null && StringUtils.isNotEmpty(subject.getName())) {
                        subjects.add(subject.getName());
                    }
                }
            }
        }
    }

    @SuppressLint("NewApi")
    private void setupListeners() {
        spinnerClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedClassName = parent.getItemAtPosition(position).toString();
                if (!"Select Class".equals(selectedClassName)) {
                    selectedClass = selectedClassName;
                    updateSectionSpinner(selectedClassName);
                    fetchStudentsForClass();
                } else {
                    // Reset section spinner
                    sectionAdapter.clear();
                    sectionAdapter.add("Select Section");
                    sectionAdapter.notifyDataSetChanged();
                    selectedClass = "";
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedClass = "";
            }
        });

        spinnerSection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedSectionName = parent.getItemAtPosition(position).toString();
                if (!"Select Section".equals(selectedSectionName)) {
                    selectedSection = selectedSectionName;
                    fetchStudentsForClassAndSection();
                } else {
                    selectedSection = "";
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedSection = "";
            }
        });

        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedMonthName = parent.getItemAtPosition(position).toString();
                if (!"Select Month".equals(selectedMonthName)) {
                    selectedMonth = selectedMonthName;
                    fetchFeeDetails();
                } else {
                    selectedMonth = "";
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedMonth = "";
            }
        });

        autoCompleteStudentName.setOnItemClickListener((parent, view, position, id) -> {
            String selectedStudentInfo = parent.getItemAtPosition(position).toString();
            String[] parts = selectedStudentInfo.split(" - ");
            if (parts.length >= 3) {
                String studentName = parts[0];

                // Find and store the selected student
                selectedStudent = studentList.stream()
                        .filter(student -> student.getStudentName().equals(studentName))
                        .findFirst()
                        .orElse(null);

                if (selectedStudent != null) {
                    fetchFeeDeposits();
                    // Update spinners
                    int classPosition = classAdapter.getPosition(selectedStudent.getClassName());
                    if (classPosition != -1) {
                        spinnerClass.setSelection(classPosition);
                        selectedClass = selectedStudent.getClassName();

                        updateSectionSpinner(selectedClass);
                        int sectionPosition = sectionAdapter.getPosition(selectedStudent.getSection());
                        if (sectionPosition != -1) {
                            spinnerSection.setSelection(sectionPosition);
                            selectedSection = selectedStudent.getSection();
                        }
                    }

                    // If month is already selected, fetch fee details
                    if (!selectedMonth.isEmpty() && !selectedMonth.equals("Select Month")) {
                        fetchFeeDetailsForStudent(selectedStudent);
                    } else {
                        Toast.makeText(FeeActivity.this,
                                "Please select a month to view fee details",
                                Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });


    }

    private void updateSectionSpinner(String className) {
        sectionAdapter.clear();
        sectionAdapter.add("Select Section");
        List<String> sections = classSectionsMap.get(className);
        if (sections != null && !sections.isEmpty()) {
            sectionAdapter.addAll(sections);
        }
        sectionAdapter.notifyDataSetChanged();
        spinnerSection.setSelection(0);
    }

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
    }

    private void hideLoading() {
        progressBar.setVisibility(View.GONE);
    }

    private void fetchStudentsForClass() {
        if (selectedClass.isEmpty()) {
            return;
        }
        showLoading();

        hideLoading();
    }


    private void fetchFeeDeposits() {
        apiService = RetrofitClient.getClient().create(ApiService.class);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<List<FeeDeposit>> call = apiService.getFeeDeposits(homeUser.getSchoolId(), homeUser.getSession(), selectedStudent.getId(), token); // Replace with actual values

        call.enqueue(new Callback<List<FeeDeposit>>() {
            @Override
            public void onResponse(Call<List<FeeDeposit>> call, Response<List<FeeDeposit>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<FeeDeposit> feeDeposits = response.body();
                    feeStatusAdapter = new FeeStatusAdapter(feeDeposits);
                    recyclerViewFees.setAdapter(feeStatusAdapter);
                } else {
                    Toast.makeText(FeeActivity.this, "No data found", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<FeeDeposit>> call, Throwable t) {
                Log.e("FeesStudentActivity", "Error fetching fee deposits", t);
                Toast.makeText(FeeActivity.this, "Failed to fetch data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchStudentsForClassAndSection() {
        if (selectedClass.isEmpty() || selectedSection.isEmpty()) {
            return;
        }
        showLoading();
        // TODO: Implement API call to fetch students for selected class and section
        hideLoading();
    }

    private void fetchFeeDetails() {
        if (selectedClass.isEmpty() || selectedSection.isEmpty() || selectedMonth.isEmpty()) {
            Toast.makeText(this, "Please select all fields", Toast.LENGTH_SHORT).show();
            return;
        }
        showLoading();
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        apiService.getFeeDetails(
                homeUser.getSchoolId(),
                homeUser.getSession(),
                selectedMonth,
                selectedClass,
                selectedSection, token
        ).enqueue(new Callback<List<FeeDeposit>>() {
            @Override
            public void onResponse(Call<List<FeeDeposit>> call, Response<List<FeeDeposit>> response) {
                hideLoading();
                if (response.isSuccessful() && response.body() != null) {
                    List<FeeDeposit> feeDeposits = response.body();
                    feeStatusAdapter = new FeeStatusAdapter(feeDeposits);
                    recyclerViewFees.setAdapter(feeStatusAdapter);
                    if (response.body().isEmpty()) {
                        Toast.makeText(FeeActivity.this, "No fee records found", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(FeeActivity.this, "Failed to fetch fee details", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<FeeDeposit>> call, Throwable t) {
                hideLoading();
                Toast.makeText(FeeActivity.this,
                        "Error: " + t.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        hideLoading();
    }

    @SuppressLint("NewApi")
    private void updateStudentSuggestions(String query) {
        if (studentList == null || studentList.isEmpty()) {
            return;
        }
        List<String> suggestions = studentList.stream()
                .filter(student ->
                        query.isEmpty() || // Show all when query is empty
                                student.getStudentName().toLowerCase().contains(query.toLowerCase()) ||
                                student.getClassName().toLowerCase().contains(query.toLowerCase()) ||
                                student.getSection().toLowerCase().contains(query.toLowerCase()))
                .map(student ->
                        String.format("%s - %s - %s",
                                student.getStudentName(),
                                student.getClassName(),
                                student.getSection()))
                .collect(Collectors.toList());
        studentAdapter.clear();
        studentAdapter.addAll(suggestions);
        studentAdapter.notifyDataSetChanged();
        if (!autoCompleteStudentName.isPopupShowing() && !suggestions.isEmpty()) {
            autoCompleteStudentName.showDropDown();
        }
    }

    @SuppressLint("NewApi")
    private void fetchFeeDetailsForStudent(Student student) {
        if (student == null || selectedMonth.isEmpty()) {
            Toast.makeText(this, "Please select month", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading();
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        apiService.getFeeDetails(
                homeUser.getSchoolId(),
                homeUser.getSession(),
                selectedMonth,
                student.getClassName(),
                student.getSection(),
                token
        ).enqueue(new Callback<List<FeeDeposit>>() {
            @Override
            public void onResponse(Call<List<FeeDeposit>> call, Response<List<FeeDeposit>> response) {
                hideLoading();
                if (response.isSuccessful() && response.body() != null) {
                    List<FeeDeposit> feeDeposits = response.body();
                    // Filter fee deposits for the selected student
                    List<FeeDeposit> studentFeeDeposits = feeDeposits.stream()
                            .filter(deposit -> deposit.getStudentName().equals(student.getStudentName()))
                            .collect(Collectors.toList());

                    feeStatusAdapter = new FeeStatusAdapter(studentFeeDeposits);
                    recyclerViewFees.setAdapter(feeStatusAdapter);

                    if (studentFeeDeposits.isEmpty()) {
                        Toast.makeText(FeeActivity.this,
                                "No fee records found for " + student.getStudentName(),
                                Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(FeeActivity.this, "Failed to fetch fee details", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<FeeDeposit>> call, Throwable t) {
                hideLoading();
                Toast.makeText(FeeActivity.this,
                        "Error: " + t.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

}