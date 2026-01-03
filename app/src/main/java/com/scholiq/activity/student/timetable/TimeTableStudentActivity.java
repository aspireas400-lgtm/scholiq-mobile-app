package com.scholiq.activity.student.timetable;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.TimeTable;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class TimeTableStudentActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private TimeTableDayAdapter adapter;
    private Map<String, List<TimeTable>> dayWiseTimeTable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_time_table_student); // Ensure this points to the correct activity layout

        recyclerView = findViewById(R.id.recyclerViewTimeTable);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Fetch the timetable data from the API
        fetchTimeTableData();
    }

    private void fetchTimeTableData() {
        Retrofit retrofit = RetrofitClient.getClient();
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);

        Call<List<TimeTable>> call = apiService.getAllTimeTableBySchoolIdAndSessionByStaffAndStudent(token, homeUser.getSchoolId(), homeUser.getSession(),homeUser.getClassName(),homeUser.getSection(),homeUser.getTableId());

        call.enqueue(new Callback<List<TimeTable>>() {
            @Override
            public void onResponse(Call<List<TimeTable>> call, Response<List<TimeTable>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    dayWiseTimeTable = new HashMap<>();
                    // Organize the data by day
                    for (TimeTable item : response.body()) {
                        String day = item.getDay();
                        if (!dayWiseTimeTable.containsKey(day)) {
                            dayWiseTimeTable.put(day, new ArrayList<>());
                        }
                        dayWiseTimeTable.get(day).add(item);
                    }
                    List<String> sortedDays = new ArrayList<>(dayWiseTimeTable.keySet());
                    Collections.sort(sortedDays, new Comparator<String>() {
                        @Override
                        public int compare(String day1, String day2) {
                            return getDayOrder(day1) - getDayOrder(day2);
                        }
                    });
                    Map<String, List<TimeTable>> sortedDayWiseTimeTable = new LinkedHashMap<>();
                    for (String day : sortedDays) {
                        sortedDayWiseTimeTable.put(day, dayWiseTimeTable.get(day));
                    }
                    adapter = new TimeTableDayAdapter(sortedDayWiseTimeTable);
                    recyclerView.setAdapter(adapter);
                } else {
                    Toast.makeText(TimeTableStudentActivity.this, "Failed to fetch timetable", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(Call<List<TimeTable>> call, Throwable t) {
                Toast.makeText(TimeTableStudentActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private int getDayOrder(String day) {
        switch (day) {
            case "Sunday": return 0;
            case "Monday": return 1;
            case "Tuesday": return 2;
            case "Wednesday": return 3;
            case "Thursday": return 4;
            case "Friday": return 5;
            case "Saturday": return 6;
            default: return 7; // Unknown day, put it at the end
        }
    }
}
