package com.scholiq.activity.common.attendance;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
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
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
public class ViewAttendanceFragment extends Fragment {
    private RecyclerView recyclerView;
    private AttendanceViewAdapter attendanceAdapter;
    private List<Attendance> studentList;
    private Spinner spinnerMonth, spinnerClass, spinnerSection;
    private String selectedMonth, selectedClass, selectedSection;
    private Map<String, List<String>> classSectionsMap;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_view_attendance, container, false);
        // Initialize Views
        recyclerView = view.findViewById(R.id.recyclerViewAttendance);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        spinnerMonth = view.findViewById(R.id.spinnerMonth);
        spinnerClass = view.findViewById(R.id.spinnerClass);
        spinnerSection = view.findViewById(R.id.spinnerSection);
        // Initialize Data Structures and Adapter
        studentList = new ArrayList<>();
        attendanceAdapter = new AttendanceViewAdapter(studentList, getContext());
        recyclerView.setAdapter(attendanceAdapter);
        // Initialize Data and Spinners
        initializeClassSectionData();
        setupSpinners();
        return view;
    }
    private void setupSpinners() {
        setupClassSpinner();
        setupSectionSpinner();
        setupMonthSpinner();
    }
    private void setupClassSpinner() {
        List<String> sortedKeys = new ArrayList<>(classSectionsMap.keySet());
        Collections.sort(sortedKeys);
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, sortedKeys);
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClass.setAdapter(classAdapter);
        spinnerClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedClass = parent.getItemAtPosition(position).toString();
                updateSectionSpinner();
                fetchAttendanceData();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }
    private void setupSectionSpinner() {
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, new ArrayList<>());
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSection.setAdapter(sectionAdapter);
        spinnerSection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSection = parent.getItemAtPosition(position).toString();
                fetchAttendanceData();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }
    private void setupMonthSpinner() {
        // Create an ArrayAdapter with a list of months
        ArrayAdapter<CharSequence> monthAdapter = ArrayAdapter.createFromResource(
                getContext(),
                R.array.months_array, // Assuming you have an array of months in your resources (e.g., January, February, etc.)
                android.R.layout.simple_spinner_item
        );
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);
        // Set an item selected listener to trigger fetchAttendanceData on month change
        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Get the selected month from the spinner
                selectedMonth = parent.getItemAtPosition(position).toString();
                // Trigger the fetchAttendanceData() API call immediately after month selection changes
                fetchAttendanceData();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // No action needed here
            }
        });
    }
    private void updateSectionSpinner() {
        List<String> sections = classSectionsMap.get(selectedClass);
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, sections != null ? sections : new ArrayList<>());
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSection.setAdapter(sectionAdapter);
    }
    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = SharedService.getMasterDataFromSharedPreferences(getContext());
        if (masterData != null && masterData.containsKey("classSections")) {
            String classSectionsJson = new Gson().toJson(masterData.get("classSections"));
            List<ClassSection> classSections = new Gson().fromJson(classSectionsJson, new TypeToken<List<ClassSection>>() {}.getType());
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
    private void fetchAttendanceData() {
        selectedMonth = (String) spinnerMonth.getSelectedItem();
        selectedClass = (String) spinnerClass.getSelectedItem();
        selectedSection = (String) spinnerSection.getSelectedItem();
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(getContext());
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
        apiService.fetchAttendance(homeUser.getSchoolId(), homeUser.getSession(), selectedMonth, selectedClass, selectedSection, token)
                .enqueue(new Callback<List<Attendance>>() {
                    @Override
                    public void onResponse(Call<List<Attendance>> call, Response<List<Attendance>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<Attendance> attendanceList = response.body();
                            Collections.sort(attendanceList, new Comparator<Attendance>() {
                                @Override
                                public int compare(Attendance a1, Attendance a2) {
                                    // Assuming date is in a format that can be compared as String, e.g., "YYYY-MM-DD"
                                    return a1.getDate().compareTo(a2.getDate());
                                }
                            });
                            attendanceAdapter.updateData(attendanceList);
                            Toast.makeText(getContext(), "Data Loaded: " + response.body().size() + " items", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(getContext(), "Failed to fetch attendance data.", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onFailure(Call<List<Attendance>> call, Throwable t) {
                        Toast.makeText(getContext(), "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }});
    }
}