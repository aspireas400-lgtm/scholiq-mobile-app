package com.scholiq.activity.admin.salary;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Staff;
import com.scholiq.dto.StaffSalary;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ViewSalaryActivity extends AppCompatActivity {

    private Spinner spinnerSession, spinnerMonth, spinnerStaff;
    private Button btnFilter;
    private RecyclerView recyclerViewSalary;
    private StaffSalaryViewAdapter salaryAdapter;
    private List<StaffSalary> allStaffSalaryList = new ArrayList<>();
    private List<StaffSalary> filteredSalaryList = new ArrayList<>();
    private List<String> monthList = new ArrayList<>();
    private HomeUser homeUser;
    List<Staff> staffList = new ArrayList<>();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_salary);

        // Initialize views
        spinnerSession = findViewById(R.id.spinnerSession);
        spinnerMonth = findViewById(R.id.spinnerMonth);
        spinnerStaff = findViewById(R.id.spinnerStaff);
        recyclerViewSalary = findViewById(R.id.recyclerViewSalary);

        // Set up RecyclerView
        recyclerViewSalary.setLayoutManager(new LinearLayoutManager(this));
        salaryAdapter = new StaffSalaryViewAdapter();
        recyclerViewSalary.setAdapter(salaryAdapter);

        // Fetch initial data
        fetchInitialData();
        loadDropdownData();

        // Set OnItemSelectedListener for each spinner
        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilters(); // Apply filters on selection
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // No action needed
            }
        };

        spinnerSession.setOnItemSelectedListener(filterListener);
        spinnerMonth.setOnItemSelectedListener(filterListener);
        spinnerStaff.setOnItemSelectedListener(filterListener);

        // Button click listener for manual filtering
  //      btnFilter.setOnClickListener(v -> applyFilters());
    }

    private void fetchInitialData() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);

        apiService.getFilteredStaffSalary(token, homeUser.getSchoolId(), homeUser.getSession()).enqueue(new Callback<List<StaffSalary>>() {
            @Override
            public void onResponse(Call<List<StaffSalary>> call, Response<List<StaffSalary>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    allStaffSalaryList = response.body();
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        allStaffSalaryList.sort((s1, s2) -> s2.getCreationDateTime().compareTo(s1.getCreationDateTime()));
                    }
                    filteredSalaryList = new ArrayList<>(allStaffSalaryList); // Initially show all data
                    salaryAdapter.setStaffSalaryList(filteredSalaryList);
                    loadDropdownData();
                } else {
                    Toast.makeText(ViewSalaryActivity.this, "No salary data available", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<StaffSalary>> call, Throwable t) {
                Toast.makeText(ViewSalaryActivity.this, "Error fetching data: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });


        Map<String, Object> masterData = SharedService.getMasterDataFromSharedPreferences(this);
        if (masterData != null && masterData.containsKey("staff")) {
            Gson gson = new Gson();
            String staffSectionsJson = gson.toJson(masterData.get("staff"));
            staffList = gson.fromJson(staffSectionsJson, new TypeToken<List<Staff>>() {
            }.getType());
        }
    }

    private void loadDropdownData() {
        // Populate session spinner with unique session values
        Retrofit retrofit = RetrofitClient.getClient();
        List<String> sessionList = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            sessionList = allStaffSalaryList.stream().map(StaffSalary::getSession).distinct().collect(Collectors.toList());
            ArrayAdapter<String> adapter = new ArrayAdapter<>(ViewSalaryActivity.this,
                    android.R.layout.simple_spinner_item, sessionList);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerSession.setAdapter(adapter);
        }

        // Populate month spinner
        monthList = getMonths();
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, monthList);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);
        List<String> staffNameList = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            staffNameList = allStaffSalaryList.stream().map(StaffSalary::getName).distinct().collect(Collectors.toList());
        }
        ArrayAdapter<String> staffAdapter = new ArrayAdapter<>(ViewSalaryActivity.this,
                android.R.layout.simple_spinner_item, staffNameList);
        staffAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStaff.setAdapter(staffAdapter);
    }

    private List<String> getMonths() {
        // Return a list of month names
        List<String> months = new ArrayList<>();
        months.add("January");
        months.add("February");
        months.add("March");
        months.add("April");
        months.add("May");
        months.add("June");
        months.add("July");
        months.add("August");
        months.add("September");
        months.add("October");
        months.add("November");
        months.add("December");
        return months;
    }

    private void applyFilters() {
        // Get selected filter values
        String selectedSession = spinnerSession.getSelectedItem() != null
                ? spinnerSession.getSelectedItem().toString() : "";
        String selectedMonth = spinnerMonth.getSelectedItem() != null
                ? spinnerMonth.getSelectedItem().toString() : "";
        String selectedStaff = spinnerStaff.getSelectedItem() != null
                ? spinnerStaff.getSelectedItem().toString() : "";

        // Apply filtering using streams (for API 24+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            filteredSalaryList = allStaffSalaryList.stream()
                    .filter(salary -> selectedSession.isEmpty() || salary.getSession().equals(selectedSession))
                    .filter(salary -> selectedMonth.isEmpty() || salary.getMonth().equals(selectedMonth))
                    .filter(salary -> selectedStaff.isEmpty() || salary.getName().equals(selectedStaff))
                    .collect(Collectors.toList());
        } else {
            // For older Android versions, use a manual loop for filtering
            filteredSalaryList = new ArrayList<>();
            for (StaffSalary salary : allStaffSalaryList) {
                boolean matchesSession = selectedSession.isEmpty() || salary.getSession().equals(selectedSession);
                boolean matchesMonth = selectedMonth.isEmpty() || salary.getMonth().equals(selectedMonth);
                boolean matchesStaff = selectedStaff.isEmpty() || salary.getName().equals(selectedStaff);

                if (matchesSession && matchesMonth && matchesStaff) {
                    filteredSalaryList.add(salary);
                }
            }
        }

        // Update the RecyclerView with filtered data
        salaryAdapter.setStaffSalaryList(filteredSalaryList);

        // Show a toast message if no results match the filters
        if (filteredSalaryList.isEmpty()) {
            Toast.makeText(this, "No data matches the selected filters", Toast.LENGTH_SHORT).show();
        }
    }
}
