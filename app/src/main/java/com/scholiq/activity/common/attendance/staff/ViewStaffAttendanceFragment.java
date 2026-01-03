package com.scholiq.activity.common.attendance.staff;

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

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.Attendance;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ViewStaffAttendanceFragment extends Fragment {

    private RecyclerView recyclerView;
    private StaffAttendanceViewAdapter attendanceAdapter;
    private List<Attendance> staffAttendanceList;
    private Spinner spinnerMonth;
    private String selectedMonth;

    public ViewStaffAttendanceFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            selectedMonth = getArguments().getString("param1");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_view_staff_attendance, container, false);

        // Initialize Views
        recyclerView = view.findViewById(R.id.recyclerViewStaffAttendance);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        spinnerMonth = view.findViewById(R.id.spinnerMonth);

        // Initialize Data Structures and Adapter
        staffAttendanceList = new ArrayList<>();
        attendanceAdapter = new StaffAttendanceViewAdapter(staffAttendanceList, getContext());
        recyclerView.setAdapter(attendanceAdapter);

        // Initialize Spinners
        setupSpinners();

        return view;
    }

    private void setupSpinners() {
        setupMonthSpinner();
    }

    private void setupMonthSpinner() {
        ArrayAdapter<CharSequence> monthAdapter = ArrayAdapter.createFromResource(
                getContext(),
                R.array.months_array,
                android.R.layout.simple_spinner_item
        );
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);

        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = parent.getItemAtPosition(position).toString();
                fetchStaffAttendanceData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }


    private void fetchStaffAttendanceData() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(getContext());
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());

        apiService.fetchStaffAttendance(homeUser.getSchoolId(), homeUser.getSession(), selectedMonth, token)
                .enqueue(new Callback<List<Attendance>>() {
                    @Override
                    public void onResponse(Call<List<Attendance>> call, Response<List<Attendance>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<Attendance> attendanceList = response.body();
                            Collections.sort(attendanceList, (a1, a2) -> a2.getDate().compareTo(a1.getDate()));
                            attendanceAdapter.updateData(attendanceList);
                            Toast.makeText(getContext(), "Data Loaded: " + response.body().size() + " items", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(getContext(), "Failed to fetch attendance data.", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Attendance>> call, Throwable t) {
                        Toast.makeText(getContext(), "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
