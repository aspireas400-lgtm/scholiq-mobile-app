package com.scholiq.activity.common.leave;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Leave;
import com.scholiq.utils.SharedService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.SimpleDateFormat;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ApplyLeaveFragment extends Fragment {

    private static final Logger log = LoggerFactory.getLogger(ApplyLeaveFragment.class);
    private Spinner leaveType, halfDayType, leaveDuration;
    private EditText fromDate, toDate, reason;
    private Button btnSubmitLeave;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_apply_leave, container, false);

        // Initialize views with correct IDs
        leaveType = view.findViewById(R.id.leaveType);
        halfDayType = view.findViewById(R.id.halfDayType);
        leaveDuration = view.findViewById(R.id.leaveDuration);
        fromDate = view.findViewById(R.id.fromDate);
        toDate = view.findViewById(R.id.toDate);
        reason = view.findViewById(R.id.reason);
        btnSubmitLeave = view.findViewById(R.id.btnSubmitLeave);

        // Set click listener for the submit button
        btnSubmitLeave.setOnClickListener(v -> submitLeave());

        fromDate.setOnClickListener(v -> showDatePickerDialog(fromDate));
        toDate.setOnClickListener(v -> showDatePickerDialog(toDate));
        setupSpinners();
        return view;
    }

    private void setupSpinners() {
        // Populate leaveType spinner
        ArrayAdapter<String> leaveTypeAdapter = new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_spinner_item,
                Arrays.asList("Casual Leave", "Sick Leave", "Earned Leave")
        );
        leaveTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        leaveType.setAdapter(leaveTypeAdapter);

        // Populate leaveDuration spinner and set listener
        ArrayAdapter<String> leaveDurationAdapter = new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_spinner_item,
                Arrays.asList("Full Day", "Half Day")
        );
        leaveDurationAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        leaveDuration.setAdapter(leaveDurationAdapter);

        // Show halfDayType spinner only if "Half Day" is selected
        leaveDuration.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedDuration = leaveDuration.getSelectedItem().toString();
                halfDayType.setVisibility(selectedDuration.equals("Half Day") ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Populate halfDayType spinner
        ArrayAdapter<String> halfDayTypeAdapter = new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_spinner_item,
                Arrays.asList("First Half", "Second Half")
        );
        halfDayTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        halfDayType.setAdapter(halfDayTypeAdapter);
    }

    private void showDatePickerDialog(final EditText dateEditText) {
        final Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                getContext(),
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    // Formatting the date in "dd/MM/yyyy" format
                    String selectedDate = selectedDay + "/" + (selectedMonth + 1) + "/" + selectedYear;
                    dateEditText.setText(selectedDate);
                },
                year, month, day
        );
        datePickerDialog.show();
    }

    private void submitLeave() {
        // Retrieve input values
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
        DateTimeFormatter formatter = null;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            formatter = DateTimeFormatter.ofPattern("M/d/yyyy");
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        String leaveTypeValue = leaveType.getSelectedItem().toString();
        String halfDayTypeValue = halfDayType.getSelectedItem().toString();
        String leaveDurationValue = leaveDuration.getSelectedItem().toString();
        String fromDateValue = fromDate.getText().toString();
        String toDateValue = toDate.getText().toString();
        String reasonValue = reason.getText().toString();
        if (leaveTypeValue.isEmpty() || leaveDurationValue.isEmpty() || fromDateValue.isEmpty() || toDateValue.isEmpty() || reasonValue.isEmpty()) {
            Toast.makeText(getContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }
        Leave leaveRequest = new Leave();
        leaveRequest.setLeaveType(leaveTypeValue);
        leaveRequest.setHalfDayType(halfDayTypeValue);
        leaveRequest.setLeaveDuration(leaveDurationValue);
        leaveRequest.setFromDateStr(fromDateValue);
        leaveRequest.setToDateStr(toDateValue);
        leaveRequest.setReason(reasonValue);
        leaveRequest.setSchoolId(homeUser.getSchoolId());
        leaveRequest.setSession(homeUser.getSession());
        leaveRequest.setRole(homeUser.getRole());
        leaveRequest.setLoginId(homeUser.getTableId());
        leaveRequest.setName(homeUser.getName());
        leaveRequest.setStatus("Pending");
        leaveRequest.setClassName(homeUser.getClassName());
        leaveRequest.setSection(homeUser.getSection());
        leaveRequest.setAdmissionNo(homeUser.getAdmissionNo());
        leaveRequest.setRollNo(homeUser.getRollNo());

        // Get Retrofit instance and prepare API service
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);

        // Get user token from SharedPreferences
        String token = SharedService.getAuthToken(getContext());

        // Call API to submit leave
        Call<Leave> call = apiService.submitLeave(leaveRequest, token);
        call.enqueue(new Callback<Leave>() {
            @Override
            public void onResponse(@NonNull Call<Leave> call, @NonNull Response<Leave> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(getContext(), "Leave submitted successfully", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Failed to submit leave", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Leave> call, @NonNull Throwable t) {
                Toast.makeText(getContext(), "API call failed: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
