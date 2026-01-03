package com.scholiq.activity.common.leave;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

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
import com.scholiq.dto.Leave;
import com.scholiq.dto.Section;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ApprovedLeaveForStaffActivity extends AppCompatActivity {
    private RecyclerView leaveApplicationsRecyclerView;
    private TextView noDataText;
    private LeaveApproveApplicationsAdapter adapter;
    private HomeUser homeUser;
    private Map<String, List<String>> classSectionsMap;
    private Spinner typeSpinner, classSpinner, sectionSpinner;
    private LinearLayout skeletonLoader; // Added skeleton loader view
    private String selectedClass = null;
    private String selectedSection = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_approved_leave_for_staff);

        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        // Initialize views
        typeSpinner = findViewById(R.id.typeSpinner);
        classSpinner = findViewById(R.id.classSpinner);
        sectionSpinner = findViewById(R.id.sectionSpinner);
        leaveApplicationsRecyclerView = findViewById(R.id.leaveApplicationsRecyclerView);
        noDataText = findViewById(R.id.noDataText);
        skeletonLoader = findViewById(R.id.skeletonLoader); // Initialize skeleton loader

        initializeClassSectionData();
        setupTypeSpinner();
        setupClassSpinner();
        setupSectionSpinner();
    }

    private void setupTypeSpinner() {
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{"Student", "Staff"});
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        typeSpinner.setAdapter(typeAdapter);

        typeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedType = parent.getItemAtPosition(position).toString();

                if ("Student".equals(selectedType)) {
                    classSpinner.setVisibility(View.VISIBLE);
                    sectionSpinner.setVisibility(View.VISIBLE);
                } else {
                    classSpinner.setVisibility(View.GONE);
                    sectionSpinner.setVisibility(View.GONE);
                    fetchLeaveApplications("Staff", null, null);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupClassSpinner() {
        List<String> sortedKeys = new ArrayList<>(classSectionsMap.keySet());
        Collections.sort(sortedKeys);
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>(sortedKeys));
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        classSpinner.setAdapter(classAdapter);

        classSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedClass = parent.getItemAtPosition(position).toString();
                updateSectionSpinner();
                fetchLeaveApplications("Student", selectedClass, selectedSection);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupSectionSpinner() {
        sectionSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSection = parent.getItemAtPosition(position).toString();
                fetchLeaveApplications("Student", selectedClass, selectedSection);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void fetchLeaveApplications(String type, String className, String sectionName) {

        skeletonLoader.setVisibility(View.VISIBLE); // Show skeleton loader
        leaveApplicationsRecyclerView.setVisibility(View.GONE); // Hide RecyclerView

        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        String token = SharedService.getAuthToken(this);

        Call<List<Leave>> call = apiService.getPendingLeavesBySchoolAndSessionType(
                homeUser.getSchoolId(),
                homeUser.getSession(),
                type,
                className,
                sectionName,
                token
        );

        call.enqueue(new Callback<List<Leave>>() {
            @Override
            public void onResponse(Call<List<Leave>> call, Response<List<Leave>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Leave> leaveApplications = response.body();
                    if (!leaveApplications.isEmpty()) {
                        noDataText.setVisibility(View.GONE);
                        setupRecyclerView(leaveApplications);
                    } else {
                        clearRecyclerView();
                    }
                } else {
                    clearRecyclerView();
                    Toast.makeText(ApprovedLeaveForStaffActivity.this, "No pending leaves found", Toast.LENGTH_SHORT).show();
                }
                skeletonLoader.setVisibility(View.GONE); // Hide skeleton loader
                leaveApplicationsRecyclerView.setVisibility(View.VISIBLE); // Show RecyclerView

            }

            @Override
            public void onFailure(Call<List<Leave>> call, Throwable t) {
                clearRecyclerView();
                Toast.makeText(ApprovedLeaveForStaffActivity.this, "Failed to fetch data", Toast.LENGTH_SHORT).show();
                skeletonLoader.setVisibility(View.GONE); // Hide skeleton loader }
            }
        });
    }

    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = SharedService.getMasterDataFromSharedPreferences(this);
        if (masterData != null && masterData.containsKey("classSections")) {
            Gson gson = new Gson();
            String classSectionsJson = gson.toJson(masterData.get("classSections"));
            List<ClassSection> classSections = gson.fromJson(classSectionsJson, new TypeToken<List<ClassSection>>() {}.getType());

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
    }

    private void updateSectionSpinner() {
        List<String> sections = classSectionsMap.get(selectedClass);
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, sections != null ? sections : new ArrayList<>());
        sectionSpinner.setAdapter(sectionAdapter);
    }

    private void setupRecyclerView(List<Leave> leaveApplications) {
        adapter = new LeaveApproveApplicationsAdapter(leaveApplications, (leave, newStatus) -> updateLeaveStatus(leave.getId(), newStatus));
        leaveApplicationsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        leaveApplicationsRecyclerView.setAdapter(adapter);
    }

    private void clearRecyclerView() {
        if (adapter != null) {
            adapter.clearData();
        }
        noDataText.setVisibility(View.VISIBLE);
    }

    private void updateLeaveStatus(Long leaveId, String status) {
        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        Call<Void> call = apiService.updateLeaveStatus(leaveId, status, SharedService.getAuthToken(this));

        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(ApprovedLeaveForStaffActivity.this, "Leave status updated to " + status, Toast.LENGTH_SHORT).show();
                    if(typeSpinner.getSelectedItem().toString().equalsIgnoreCase("Staff")){
                        fetchLeaveApplications(typeSpinner.getSelectedItem().toString(), null, null);
                    }else if(typeSpinner.getSelectedItem().toString().equalsIgnoreCase("Student")) {
                        fetchLeaveApplications(typeSpinner.getSelectedItem().toString(), selectedClass, selectedSection);
                    }
                } else {
                    Toast.makeText(ApprovedLeaveForStaffActivity.this, "Failed to update status", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(ApprovedLeaveForStaffActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
