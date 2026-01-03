package com.scholiq.activity.common.notificationactivity;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textview.MaterialTextView;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Notification;
import com.scholiq.utils.SharedService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ViewNotification extends AppCompatActivity {

    private RecyclerView recyclerView;
    private SwipeRefreshLayout swipeRefresh;
    private MaterialTextView emptyView;
    private NotificationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_notification);

        // Setup toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        // Initialize views
        recyclerView = findViewById(R.id.notificationRecyclerViewnotif);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        emptyView = findViewById(R.id.emptyView);

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        // Setup SwipeRefreshLayout
        swipeRefresh.setColorSchemeResources(R.color.colorPrimary);
        swipeRefresh.setOnRefreshListener(this::fetchNotifications);

        fetchNotifications();
    }

    private void fetchNotifications() {
        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        String type = homeUser.getTableName();
        String cleanedType = type.trim().replaceAll("^'|'$", "");
        
        if ("school".equals(cleanedType) || "admin".equalsIgnoreCase(cleanedType) || 
            "super_admin".equalsIgnoreCase(cleanedType) || "super admin".equalsIgnoreCase(cleanedType)) {
            type = "all";
        } else if (!("student".equals(cleanedType) || "school".equals(cleanedType))) {
            type = "staff";
        }

        Long schoolId = homeUser.getSchoolId();
        String session = homeUser.getSession();
        String className = homeUser.getClassName();
        String section = homeUser.getSection();

        Call<List<Notification>> call = apiService.getNotifications(type, String.valueOf(schoolId), 
            session, className, section, token);

        call.enqueue(new Callback<List<Notification>>() {
            @Override
            public void onResponse(Call<List<Notification>> call, Response<List<Notification>> response) {
                swipeRefresh.setRefreshing(false);
                
                if (response.isSuccessful() && response.body() != null) {
                    List<Notification> notifications = response.body();
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        DateTimeFormatter formatter = DateTimeFormatter.ISO_DATE_TIME;
                        for (Notification notification : notifications) {
                            try {
                                String dateTime = notification.getCreateDateTime().toString();
                                LocalDateTime parsedDateTime = LocalDateTime.parse(dateTime, formatter);
                                notification.setCreationDateTime(parsedDateTime);
                            } catch (DateTimeParseException e) {
                                e.printStackTrace();
                            }
                        }
                        Collections.sort(notifications, 
                            (n1, n2) -> n2.getCreationDateTime().compareTo(n1.getCreationDateTime()));
                    }

                    updateUI(notifications);
                } else {
                    showError("Failed to fetch notifications");
                }
            }

            @Override
            public void onFailure(Call<List<Notification>> call, Throwable t) {
                swipeRefresh.setRefreshing(false);
                showError("Error: " + t.getMessage());
            }
        });
    }

    private void updateUI(List<Notification> notifications) {
        if (notifications.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
            adapter = new NotificationAdapter(notifications);
            recyclerView.setAdapter(adapter);
        }
    }

    private void showError(String message) {
        Toast.makeText(ViewNotification.this, message, Toast.LENGTH_SHORT).show();
    }
}
