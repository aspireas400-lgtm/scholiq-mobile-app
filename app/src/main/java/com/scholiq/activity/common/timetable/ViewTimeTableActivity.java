package com.scholiq.activity.common.timetable;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Section;
import com.scholiq.dto.Staff;
import com.scholiq.dto.TimeTable;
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

public class ViewTimeTableActivity extends AppCompatActivity {
    private EditText etSearch;
    private Spinner spinnerClass, spinnerSection, spinnerTeacher;
    private RecyclerView recyclerView;
    private ViewTimeTableAdapter adapter;
    private List<TimeTable> timeTableList = new ArrayList<>();
    private List<TimeTable> filteredTimeTableList = new ArrayList<>();
    private Map<String, List<String>> classSectionsMap;
    private String selectedClass = "", selectedSection = "", selectedTeacher = "";
    List<String> TeacherList = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_time_table);
        initViews();
        setupRecyclerView();
        loadData();
        initializeClassSectionData();
        setupClassSpinner();
        setupSectionSpinner();
    }

    private void initViews() {
        etSearch = findViewById(R.id.et_search);
        spinnerClass = findViewById(R.id.spinner_class);
        spinnerSection = findViewById(R.id.spinner_section);
        spinnerTeacher = findViewById(R.id.spinner_teacher);
        recyclerView = findViewById(R.id.recyclerView_time_table);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterTimeTable(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void setupRecyclerView() {
        timeTableList = new ArrayList<>();
        adapter = new ViewTimeTableAdapter(filteredTimeTableList); // Use the filtered list for the adapter
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void loadData() {
        Retrofit retrofit = RetrofitClient.getClient();
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        Call<List<TimeTable>> call = apiService.getTimeTableBySchoolIdAndSession(token,
                homeUser.getSchoolId(),
                homeUser.getSession());
        call.enqueue(new Callback<List<TimeTable>>() {
            @Override
            public void onResponse(Call<List<TimeTable>> call, Response<List<TimeTable>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    timeTableList.clear();
                    timeTableList.addAll(response.body());
                    filteredTimeTableList.addAll(timeTableList);
                    adapter.notifyDataSetChanged();
                } else {
                    Toast.makeText(ViewTimeTableActivity.this, "Failed to load timetable", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<TimeTable>> call, Throwable t) {
                Log.e("ViewTimeTableActivity", "API call failed", t);
                Toast.makeText(ViewTimeTableActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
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
                filterTimeTableList();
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
        spinnerSection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSection = position == 0 ? "" : parent.getItemAtPosition(position).toString();
                filterTimeTableList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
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
        if (masterData != null && masterData.containsKey("staff")) {
            Gson gson = new Gson();
            String staffJson = gson.toJson(masterData.get("staff"));
            List<Staff> staff = gson.fromJson(staffJson, new TypeToken<List<Staff>>() {
            }.getType());
            for (Staff staffMember : staff) {
                if (staffMember.getName() != null && !staffMember.getName().isEmpty()) {
                    TeacherList.add(staffMember.getName());
                }
            }
            ArrayAdapter<String> teacherAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, TeacherList);
            teacherAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerTeacher.setAdapter(teacherAdapter);

            spinnerTeacher.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    selectedTeacher = position == 0 ? "" : parent.getItemAtPosition(position).toString();
                    filterTimeTableList();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
        }
    }

    private void filterTimeTable(String query) {
        List<TimeTable> filteredList = new ArrayList<>();
        for (TimeTable item : timeTableList) {
            if ((item.getSubject() != null && item.getSubject().toLowerCase().contains(query.toLowerCase()))
                    || (item.getClassName() != null && item.getClassName().toLowerCase().contains(query.toLowerCase()))
                    || (item.getSection() != null && item.getSection().toLowerCase().contains(query.toLowerCase()))
                    || (item.getTeacher() != null && item.getTeacher().toLowerCase().contains(query.toLowerCase()))) {
                filteredList.add(item);
            }
        }
        updateData(filteredList);
    }

    public void updateData(List<TimeTable> newData) {
        filteredTimeTableList.clear();
        filteredTimeTableList.addAll(newData);
        adapter.notifyDataSetChanged();
    }


    private void filterTimeTableList() {
        filteredTimeTableList.clear();
        List<TimeTable> actualTimeTable=new ArrayList<>();
        for (TimeTable item : timeTableList) {
            boolean matchesClass = selectedClass.isEmpty() || item.getClassName().equals(selectedClass);
            boolean matchesSection = selectedSection.isEmpty() || item.getSection().equals(selectedSection);
            boolean matchesTeacher = selectedTeacher.isEmpty() || item.getTeacher().equals(selectedTeacher);

            if (matchesClass && matchesSection && matchesTeacher) {
                actualTimeTable.add(item);
            }
        }
        updateData(actualTimeTable);
        adapter.notifyDataSetChanged();
    }
}
