package com.scholiq.activity.student.attendance;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.GridView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.Attendance;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class AttendanceStudentActivity extends AppCompatActivity {

    private Spinner spinnerMonth, spinnerYear;
    private GridView calendarGrid;
    private TextView tvPresentDays, tvAbsentDays, tvAttendancePercentage;
    private TextView tvHolidayDays, tvLeaveDays, tvHalfdayDays, tvLateDays;
    private Calendar calendar;
    private Map<Date, String> attendanceMap;  // Maps dates to attendance statuses
    private ApiService apiService;
    private String studentIdFromIntent;

    @SuppressLint("LongLogTag")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_attendance_student); // Use your corresponding activity layout
        studentIdFromIntent = getIntent().getStringExtra("studentId");
        Log.d("AttendanceStudentActivity", "Received Student ID: " + studentIdFromIntent);
        calendar = Calendar.getInstance();
        attendanceMap = new HashMap<>();

        initializeViews();
        setupMonthYearSpinners();

        spinnerMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                fetchAttendanceData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spinnerYear.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                fetchAttendanceData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        fetchAttendanceData();
    }

    private void initializeViews() {
        spinnerMonth = findViewById(R.id.spinner_month);
        spinnerYear = findViewById(R.id.spinner_year);
        calendarGrid = findViewById(R.id.calendar_grid);
        tvPresentDays = findViewById(R.id.tv_present_days);
        tvAbsentDays = findViewById(R.id.tv_absent_days);
        tvHolidayDays = findViewById(R.id.tv_holiday_days);
        tvLeaveDays = findViewById(R.id.tv_leave_days);
        tvHalfdayDays = findViewById(R.id.tv_halfday_days);
        tvLateDays = findViewById(R.id.tv_late_days);
        tvAttendancePercentage = findViewById(R.id.tv_attendance_percentage);
    }

    private void setupMonthYearSpinners() {
        String[] months = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
        String[] years = {"2023", "2024", "2025", "2026", "2027", "2028", "2029", "2030"};

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);

        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, years);
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerYear.setAdapter(yearAdapter);

        // Set the default month and year to the current month and year
        Calendar currentCalendar = Calendar.getInstance();
        int currentMonth = currentCalendar.get(Calendar.MONTH);
        int currentYear = currentCalendar.get(Calendar.YEAR);

        spinnerMonth.setSelection(currentMonth);

        for (int i = 0; i < years.length; i++) {
            if (years[i].equals(String.valueOf(currentYear))) {
                spinnerYear.setSelection(i);
                break;
            }
        }
    }

    private void fetchAttendanceData() {
        int month = spinnerMonth.getSelectedItemPosition();
        int year = Integer.parseInt(spinnerYear.getSelectedItem().toString());

        // Sample API call to fetch attendance data using Retrofit
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);

        // Retrieve home user from session and schoolId
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String session = homeUser.getSession();
        Long schoolId = homeUser.getSchoolId();
        Long studentId;
        if (studentIdFromIntent != null) {
            studentId = Long.valueOf(studentIdFromIntent);
        } else {
            studentId = homeUser.getTableId();
        }
        String token = SharedService.getAuthToken(this);

        // Fetch attendance data for the selected month and year
        Call<List<Attendance>> call = apiService.getAttendance(studentId, session, schoolId, year, month + 1, token);
        call.enqueue(new Callback<List<Attendance>>() {
            @Override
            public void onResponse(Call<List<Attendance>> call, Response<List<Attendance>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    updateAttendanceData(response.body());
                } else {
                    Toast.makeText(AttendanceStudentActivity.this, "Failed to load attendance", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Attendance>> call, Throwable t) {
                Toast.makeText(AttendanceStudentActivity.this, "API call failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateAttendanceData(List<Attendance> attendanceList) {
        attendanceMap.clear();
        for (Attendance attendance : attendanceList) {
            try {
                Date date = attendance.getDate();
                attendanceMap.put(date, attendance.getStatus());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        updateCalendar();
    }

    private void updateCalendar() {
        int month = spinnerMonth.getSelectedItemPosition();
        int year = Integer.parseInt(spinnerYear.getSelectedItem().toString());

        calendar.set(Calendar.YEAR, year);
        calendar.set(Calendar.MONTH, month);
        calendar.set(Calendar.DAY_OF_MONTH, 1);

        int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        CalendarAdapter calendarAdapter = new CalendarAdapter(this, generateDaysList(daysInMonth), attendanceMap);
        calendarGrid.setAdapter(calendarAdapter);

        updateAttendanceSummary();
    }

    private List<Date> generateDaysList(int daysInMonth) {
        List<Date> days = new ArrayList<>();
        for (int i = 1; i <= daysInMonth; i++) {
            calendar.set(Calendar.DAY_OF_MONTH, i);
            days.add(calendar.getTime());
        }
        return days;
    }

    private void updateAttendanceSummary() {
        int presentDays = 0, absentDays = 0, holidayDays = 0, leaveDays = 0, halfDayDays = 0, lateDays = 0;
        for (String status : attendanceMap.values()) {
            switch (status) {
                case "Present":
                    presentDays++;
                    break;
                case "Absent":
                    absentDays++;
                    break;
                case "Holiday":
                    holidayDays++;
                    break;
                case "Leave":
                    leaveDays++;
                    break;
                case "Half Day":
                    halfDayDays++;
                    break;
                case "Late":
                    lateDays++;
                    break;
            }
        }

        int totalDays = presentDays + absentDays + holidayDays + leaveDays + halfDayDays + lateDays;
        int attendancePercentage = totalDays == 0 ? 0 : (presentDays * 100) / totalDays;

        tvPresentDays.setText("Present (P): " + presentDays);
        tvAbsentDays.setText("Absent (A): " + absentDays);
        tvHolidayDays.setText("Holiday (H): " + holidayDays);
        tvLeaveDays.setText("Leave (L): " + leaveDays);
        tvHalfdayDays.setText("Half Day (HD): " + halfDayDays);
        tvLateDays.setText("Late (LT): " + lateDays);
        tvAttendancePercentage.setText("Present Percentage: " + attendancePercentage + "%");

        // Set text color based on status type
        setTextColorBasedOnStatus();
    }

    private void setTextColorBasedOnStatus() {
        int colorId;

        // Optionally set colors for each attendance status text view
        for (String status : attendanceMap.values()) {
            switch (status) {
                case "Present":
                    colorId = R.color.green;
                    tvPresentDays.setTextColor(getResources().getColor(colorId));
                    break;
                case "Absent":
                    colorId = R.color.red;
                    tvAbsentDays.setTextColor(getResources().getColor(colorId));
                    break;
                case "Holiday":
                    colorId = R.color.blue;
                    tvHolidayDays.setTextColor(getResources().getColor(colorId));
                    break;
                case "Leave":
                    colorId = R.color.yellow;
                    tvLeaveDays.setTextColor(getResources().getColor(colorId));
                    break;
                case "Half Day":
                    colorId = R.color.orange;
                    tvHalfdayDays.setTextColor(getResources().getColor(colorId));
                    break;
                case "Late":
                    colorId = R.color.gray;
                    tvLateDays.setTextColor(getResources().getColor(colorId));
                    break;
            }
        }
    }
}
