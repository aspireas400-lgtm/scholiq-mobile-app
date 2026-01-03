package com.scholiq.activity.student.dailyActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.DailyTask;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class MainDailyActivity extends AppCompatActivity implements DailyActivityAdapter.OnItemClickListener {

    private RecyclerView recyclerView;
    private DailyActivityAdapter adapter;
    private String type;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_student_activity); // Assuming layout remains the same

        // Retrieve 'type' if it was passed in the intent
        if (getIntent() != null && getIntent().hasExtra("activityType")) {
            type = getIntent().getStringExtra("activityType");
        }

        recyclerView = findViewById(R.id.rv_activities);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Fetch and display daily tasks
        fetchDailyTasksFromApi();
    }

    private void fetchDailyTasksFromApi() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService dailyTaskApi = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);

        Call<List<DailyTask>> call = dailyTaskApi.getDailyTasks(
                homeUser.getSchoolId(),
                homeUser.getSession(),
                type,
                homeUser.getTableId(),
                homeUser.getRole(),
                token
        );

        call.enqueue(new Callback<List<DailyTask>>() {
            @Override
            public void onResponse(Call<List<DailyTask>> call, Response<List<DailyTask>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<DailyTask> activityList = response.body();
                    adapter = new DailyActivityAdapter(activityList, MainDailyActivity.this);
                    recyclerView.setAdapter(adapter);
                } else {
                    Toast.makeText(MainDailyActivity.this, "Failed to fetch data", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<DailyTask>> call, Throwable t) {
                Toast.makeText(MainDailyActivity.this, "API call failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onItemClick(DailyTask activity) {
        // Start DailyActivityDetailActivity with the selected activity data
        Intent intent = new Intent(this, DailyActivityDetailActivity.class);
        intent.putExtra(DailyActivityDetailActivity.EXTRA_ACTIVITY, activity);
        startActivity(intent);
    }
}
