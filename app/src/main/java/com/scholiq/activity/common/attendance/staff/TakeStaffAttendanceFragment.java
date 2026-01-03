package com.scholiq.activity.common.attendance.staff;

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
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.Attendance;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Staff;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class TakeStaffAttendanceFragment extends Fragment {
    private Button selectDateButton, saveAttendanceButton;
    private Spinner staffSpinner, selectAllStatusSpinner;
    private CheckBox selectAllCheckBox;
    private RecyclerView recyclerView;
    private StaffAttendanceAdapter staffAttendanceAdapter;
    private List<Staff> staffList;
    private LinearLayout selectAllRow;
    String selectedDate;
    public TakeStaffAttendanceFragment() {
    }
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_take_staff_attendance, container, false);
        // Initialize UI elements
        selectDateButton = view.findViewById(R.id.selectDateButton);
        staffSpinner = view.findViewById(R.id.staffSpinner);
        selectAllCheckBox = view.findViewById(R.id.selectAllCheckBox);
        selectAllStatusSpinner = view.findViewById(R.id.selectAllStatusSpinner);
        recyclerView = view.findViewById(R.id.recyclerView);
        saveAttendanceButton = view.findViewById(R.id.saveAttendanceButton);
        selectAllRow = view.findViewById(R.id.selectAllRow);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        // Set up listeners and fetch data
        selectDateButton.setOnClickListener(v -> showDatePicker());
        saveAttendanceButton.setOnClickListener(v -> saveAttendance());
        selectAllCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (staffAttendanceAdapter != null) {
                staffAttendanceAdapter.selectAll(isChecked);
            }
        });
        setupSelectAllStatusSpinner();
        fetchStaffList();

        return view;
    }
    private void setupSelectAllStatusSpinner() {
        selectAllStatusSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (staffAttendanceAdapter != null) {
                    String status = parent.getItemAtPosition(position).toString();
                    staffAttendanceAdapter.updateAllAttendanceStatus(status);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void saveAttendance() {

        if (staffList == null || staffList.isEmpty()) {
            Toast.makeText(getContext(), "No students to save attendance for.", Toast.LENGTH_SHORT).show();
            return;
        }
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
        String token = SharedService.getAuthToken(getContext());
        List<Attendance> attendances = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            staffList.forEach(student -> {
                if (student.isSelected() && selectedDate!=null) {
                    Attendance attendance = new Attendance();
                    attendance.setStaffId(student.getId());
                    attendance.setName(student.getName());
                    attendance.setStatus(student.getAttendanceStatus());
                    attendance.setDateStr(selectedDate);
                    attendance.setSchoolId(homeUser.getSchoolId());
                    attendance.setSession(homeUser.getSession());
                    attendance.setType("Staff");
                    attendances.add(attendance);
                }
            });
        }
        if(selectedDate!=null) {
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
                Toast.makeText(getContext(), "Please select Attendance", Toast.LENGTH_SHORT).show();
            }
        }else{
            Toast.makeText(getContext(), "Please select Date", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDatePicker() {
        final Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                (view, year, month, dayOfMonth) -> {
                     selectedDate = dayOfMonth + "/" + (month + 1) + "/" + year;
                    selectDateButton.setText(selectedDate);
                },
                calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    private void fetchStaffList() {
        Map<String, Object> masterData = SharedService.getMasterDataFromSharedPreferences(getContext());
        if (masterData != null && masterData.containsKey("staff")) {
            Gson gson = new Gson();
            String staffJson = gson.toJson(masterData.get("staff"));
            List<Staff> staff = gson.fromJson(staffJson, new TypeToken<List<Staff>>() {
            }.getType());
            staffList = staff;
            selectAllRow.setVisibility(View.VISIBLE);
            ArrayAdapter<Staff> staffAdapter = new ArrayAdapter<Staff>(getContext(), android.R.layout.simple_spinner_item, staffList) {
                @Override
                public View getView(int position, View convertView, ViewGroup parent) {
                    return createCustomView(position, convertView, parent);
                }
                @Override
                public View getDropDownView(int position, View convertView, ViewGroup parent) {
                    return createCustomView(position, convertView, parent);
                }
                private View createCustomView(int position, View convertView, ViewGroup parent) {
                    if (convertView == null) {
                        convertView = LayoutInflater.from(getContext()).inflate(android.R.layout.simple_spinner_item, parent, false);
                    }
                    TextView textView = (TextView) convertView;
                    Staff staff = getItem(position);
                    textView.setText(staff.getName() + " - " + staff.getPost() + " (ID: " + staff.getId() + ")");
                    return convertView;
                }
            };
            staffAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            staffSpinner.setAdapter(staffAdapter);
            staffSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    Staff selectedStaff = (Staff) parent.getItemAtPosition(position);
                    updateRecyclerView(selectedStaff);
                }
                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });

            staffAttendanceAdapter = new StaffAttendanceAdapter(staffList);
            recyclerView.setAdapter(staffAttendanceAdapter);
        }
    }

    private void updateRecyclerView(Staff selectedStaff) {
        List<Staff> filteredList = Collections.singletonList(selectedStaff);
        staffAttendanceAdapter.updateData(filteredList);
        staffAttendanceAdapter.notifyDataSetChanged();
    }

}
