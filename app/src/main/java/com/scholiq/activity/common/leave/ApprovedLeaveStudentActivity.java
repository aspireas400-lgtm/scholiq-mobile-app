package com.scholiq.activity.common.leave;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Leave;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ApprovedLeaveStudentActivity extends AppCompatActivity {
    private RecyclerView leaveApplicationsRecyclerView;
    private TextView noDataText;
    private LeaveApproveApplicationsAdapter adapter;
    private HomeUser homeUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_approved_leave);
        leaveApplicationsRecyclerView = findViewById(R.id.leaveApplicationsRecyclerView);
        noDataText = findViewById(R.id.noDataText);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        if (homeUser != null && homeUser.isClassTeacher()) {
            fetchLeaveApplications(homeUser.getSchoolId(), homeUser.getCtClassName(), homeUser.getCtSectionName(), homeUser.getSession());
        } else if (homeUser != null) {
            if (homeUser.getRole() != null && (homeUser.getRole().trim().toLowerCase().equals("admin") || homeUser.getRole().trim().toLowerCase().equals("super_admin"))) {
                fetchPendingLeavesBySchoolAndSession(homeUser.getSchoolId(), homeUser.getSession());
            }
        } else {
            Toast.makeText(this, "You are not authorized to view this data.", Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchPendingLeavesBySchoolAndSession(Long schoolId, String session) {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);

        // Assuming you have an API method in ApiService for this scenario
        Call<List<Leave>> call = apiService.getPendingLeavesBySchoolAndSession(schoolId, session, token);
        call.enqueue(new Callback<List<Leave>>() {
            @Override
            public void onResponse(Call<List<Leave>> call, Response<List<Leave>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Leave> leaveApplications = response.body();
                    List<Leave> filteredLeaveApplications = new ArrayList<>();

                    for (Leave leave : leaveApplications) {
                        if ((leave.getRole().equals("student") || leave.getRole().equals("parent")) &&
                                leave.getStatus().equals("Pending")) {
                            filteredLeaveApplications.add(leave);
                        }
                    }

                    if (!filteredLeaveApplications.isEmpty()) {
                        noDataText.setVisibility(View.GONE);
                        setupRecyclerView(filteredLeaveApplications);
                    } else {
                        noDataText.setVisibility(View.VISIBLE);
                    }
                } else {
                    Toast.makeText(ApprovedLeaveStudentActivity.this, "No pending leaves found.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Leave>> call, Throwable t) {
                Toast.makeText(ApprovedLeaveStudentActivity.this, "Failed to fetch data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchLeaveApplications(Long schoolId, String className, String section, String session) {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        Call<List<Leave>> call = apiService.getPendingLeaves(schoolId, className, section, session, token);
        call.enqueue(new Callback<List<Leave>>() {
            @Override
            public void onResponse(Call<List<Leave>> call, Response<List<Leave>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Leave> leaveApplications = response.body();
                    List<Leave> filteredLeaveApplications = new ArrayList<>();
                    for (Leave leave : leaveApplications) {
                        if ((leave.getRole().equals("student") || leave.getRole().equals("parent")) &&
                                leave.getStatus().equals("Pending")) {
                            filteredLeaveApplications.add(leave);
                        }
                    }
                    if (!filteredLeaveApplications.isEmpty()) {
                        noDataText.setVisibility(View.GONE);
                        setupRecyclerView(filteredLeaveApplications);
                    } else {
                        noDataText.setVisibility(View.VISIBLE);
                    }
                } else {
                    Toast.makeText(ApprovedLeaveStudentActivity.this, "No pending leaves found.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Leave>> call, Throwable t) {
                Toast.makeText(ApprovedLeaveStudentActivity.this, "Failed to fetch data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupRecyclerView(List<Leave> leaveApplications) {
        adapter = new LeaveApproveApplicationsAdapter(leaveApplications, new LeaveApproveApplicationsAdapter.OnStatusChangeListener() {
            @Override
            public void onStatusChanged(Leave leave, String newStatus) {
                updateLeaveStatus(leave.getId(), newStatus);
            }
        });
        leaveApplicationsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        leaveApplicationsRecyclerView.setAdapter(adapter);
    }

    private void updateLeaveStatus(Long leaveId, String status) {
        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        Call<Void> call = apiService.updateLeaveStatus(leaveId, status, SharedService.getAuthToken(this));
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(ApprovedLeaveStudentActivity.this, "Leave status updated to " + status, Toast.LENGTH_SHORT).show();
                    leaveApplicationsRecyclerView.setAdapter(null); // Clear the list
                    fetchLeaveApplications(homeUser.getSchoolId(), homeUser.getCtClassName(), homeUser.getCtSectionName(), homeUser.getSession());
                } else {
                    Toast.makeText(ApprovedLeaveStudentActivity.this, "Failed to update status", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(ApprovedLeaveStudentActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
