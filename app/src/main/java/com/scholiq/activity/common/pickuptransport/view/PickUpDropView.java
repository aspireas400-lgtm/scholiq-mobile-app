package com.scholiq.activity.common.pickuptransport.view;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.transport.PickupAuthorization;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class PickUpDropView extends AppCompatActivity {

    private static final String TAG = "PickUpDropView";
    private ApiService apiService;
    private Spinner spinnerAuthorizationType;
    private RecyclerView recyclerViewAuthorizations;
    private ProgressBar progressBar;
    private PickupAuthorizationAdapter adapter;
    HomeUser homeUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pick_up_drop_view);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        initViews();
        setupRetrofit();
        setupRecyclerView();
        setupSpinner();
    }

    private void initViews() {
        spinnerAuthorizationType = findViewById(R.id.spinnerAuthorizationType);
        recyclerViewAuthorizations = findViewById(R.id.recyclerViewAuthorizations);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupRetrofit() {
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
    }

    private void setupRecyclerView() {
        adapter = new PickupAuthorizationAdapter(new ArrayList<>());
        recyclerViewAuthorizations.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewAuthorizations.setAdapter(adapter);
    }

    private void setupSpinner() {
        spinnerAuthorizationType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (homeUser.getTableName() != null && homeUser.getTableName().equals("student")) {
                    // Student-specific API calls
                    if (position == 0) {
                        getStudentAuthorizationsBySchoolAndSession(); // "Today" for students
                    } else {
                        getStudentAuthorizationsBySchoolAndSessionAll(); // "All" for students
                    }
                } else {
                    // Default API calls for other users
                    if (position == 0) {
                        getAuthorizationsBySchoolAndSession(); // "Today"
                    } else {
                        getAuthorizationsBySchoolAndSessionAll(); // "All"
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }

    private void getStudentAuthorizationsBySchoolAndSessionAll() {
        showProgressBar();
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<List<PickupAuthorization>> call = apiService.getAuthorizationsBySchoolAndSessionAllAndStudent(token, homeUser.getSchoolId(), homeUser.getSession(),
                homeUser.getTableId());
        call.enqueue(new Callback<List<PickupAuthorization>>() {
            @Override
            public void onResponse(Call<List<PickupAuthorization>> call, Response<List<PickupAuthorization>> response) {
                hideProgressBar();
                if (response.isSuccessful() && response.body() != null) {
                    List<PickupAuthorization> authorizations = response.body();
                    Log.d(TAG, "Regular authorizations received: " + authorizations.size());
                    if (authorizations.isEmpty()) {
                        Toast.makeText(PickUpDropView.this, "No authorizations found", Toast.LENGTH_SHORT).show();
                    } else {
                        // Sort the authorizations by createdAt (newest first)
                        authorizations.sort((a1, a2) -> {
                            if (a1.getCreatedAt() == null && a2.getCreatedAt() == null) return 0;
                            if (a1.getCreatedAt() == null) return 1;
                            if (a2.getCreatedAt() == null) return -1;
                            return a2.getCreatedAt().compareTo(a1.getCreatedAt());
                        });
                    }
                    adapter.updateData(authorizations);
                } else {
                    Log.e(TAG, "Error: " + response.code());
                    Toast.makeText(PickUpDropView.this, "Failed to load authorizations", Toast.LENGTH_SHORT).show();
                    adapter.updateData(new ArrayList<>());
                }
            }

            @Override
            public void onFailure(Call<List<PickupAuthorization>> call, Throwable t) {
                hideProgressBar();
                Log.e(TAG, "API call failed: " + t.getMessage());
                Toast.makeText(PickUpDropView.this, "Network error", Toast.LENGTH_SHORT).show();
                adapter.updateData(new ArrayList<>());
            }
        });
    }

    private void getStudentAuthorizationsBySchoolAndSession() {
        showProgressBar();
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<List<PickupAuthorization>> call = apiService.getAuthorizationsBySchoolAndSessionAndTodayAndStudent(token, homeUser.getSchoolId(), homeUser.getSession(),
                homeUser.getTableId());
        call.enqueue(new Callback<List<PickupAuthorization>>() {
            @Override
            public void onResponse(Call<List<PickupAuthorization>> call, Response<List<PickupAuthorization>> response) {
                hideProgressBar();
                if (response.isSuccessful() && response.body() != null) {
                    List<PickupAuthorization> authorizations = response.body();
                    Log.d(TAG, "Regular authorizations received: " + authorizations.size());
                    if (authorizations.isEmpty()) {
                        Toast.makeText(PickUpDropView.this, "No authorizations found", Toast.LENGTH_SHORT).show();
                    } else {
                        // Sort the authorizations by createdAt (newest first)
                        authorizations.sort((a1, a2) -> {
                            if (a1.getCreatedAt() == null && a2.getCreatedAt() == null) return 0;
                            if (a1.getCreatedAt() == null) return 1;
                            if (a2.getCreatedAt() == null) return -1;
                            return a2.getCreatedAt().compareTo(a1.getCreatedAt());
                        });
                    }
                    adapter.updateData(authorizations);
                } else {
                    Log.e(TAG, "Error: " + response.code());
                    Toast.makeText(PickUpDropView.this, "Failed to load authorizations", Toast.LENGTH_SHORT).show();
                    adapter.updateData(new ArrayList<>());
                }
            }

            @Override
            public void onFailure(Call<List<PickupAuthorization>> call, Throwable t) {
                hideProgressBar();
                Log.e(TAG, "API call failed: " + t.getMessage());
                Toast.makeText(PickUpDropView.this, "Network error", Toast.LENGTH_SHORT).show();
                adapter.updateData(new ArrayList<>());
            }
        });
    }

    private void showProgressBar() {
        progressBar.setVisibility(View.VISIBLE);
        recyclerViewAuthorizations.setVisibility(View.GONE);
    }

    private void hideProgressBar() {
        progressBar.setVisibility(View.GONE);
        recyclerViewAuthorizations.setVisibility(View.VISIBLE);
    }

    private void getAuthorizationsBySchoolAndSession() {
        showProgressBar();
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<List<PickupAuthorization>> call = apiService.getAuthorizationsBySchoolAndSession(token, homeUser.getSchoolId(), homeUser.getSession());
        call.enqueue(new Callback<List<PickupAuthorization>>() {
            @Override
            public void onResponse(Call<List<PickupAuthorization>> call, Response<List<PickupAuthorization>> response) {
                hideProgressBar();
                if (response.isSuccessful() && response.body() != null) {
                    List<PickupAuthorization> authorizations = response.body();
                    Log.d(TAG, "Regular authorizations received: " + authorizations.size());
                    if (authorizations.isEmpty()) {
                        Toast.makeText(PickUpDropView.this, "No authorizations found", Toast.LENGTH_SHORT).show();
                    } else {
                        // Sort the authorizations by createdAt (newest first)
                        authorizations.sort((a1, a2) -> {
                            if (a1.getCreatedAt() == null && a2.getCreatedAt() == null) return 0;
                            if (a1.getCreatedAt() == null) return 1;
                            if (a2.getCreatedAt() == null) return -1;
                            return a2.getCreatedAt().compareTo(a1.getCreatedAt());
                        });
                    }
                    adapter.updateData(authorizations);
                } else {
                    Log.e(TAG, "Error: " + response.code());
                    Toast.makeText(PickUpDropView.this, "Failed to load authorizations", Toast.LENGTH_SHORT).show();
                    adapter.updateData(new ArrayList<>());
                }
            }

            @Override
            public void onFailure(Call<List<PickupAuthorization>> call, Throwable t) {
                hideProgressBar();
                Log.e(TAG, "API call failed: " + t.getMessage());
                Toast.makeText(PickUpDropView.this, "Network error", Toast.LENGTH_SHORT).show();
                adapter.updateData(new ArrayList<>());
            }
        });
    }

    private void getAuthorizationsBySchoolAndSessionAll() {
        showProgressBar();
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<List<PickupAuthorization>> call = apiService.getAuthorizationsBySchoolAndSessionAll(token, homeUser.getSchoolId(), homeUser.getSession());
        call.enqueue(new Callback<List<PickupAuthorization>>() {
            @Override
            public void onResponse(Call<List<PickupAuthorization>> call, Response<List<PickupAuthorization>> response) {
                hideProgressBar();
                if (response.isSuccessful() && response.body() != null) {
                    List<PickupAuthorization> authorizations = response.body();
                    Log.d(TAG, "Regular authorizations received: " + authorizations.size());
                    if (authorizations.isEmpty()) {
                        Toast.makeText(PickUpDropView.this, "No authorizations found", Toast.LENGTH_SHORT).show();
                    } else {
                        // Sort the authorizations by createdAt (newest first)
                        authorizations.sort((a1, a2) -> {
                            if (a1.getCreatedAt() == null && a2.getCreatedAt() == null) return 0;
                            if (a1.getCreatedAt() == null) return 1;
                            if (a2.getCreatedAt() == null) return -1;
                            return a2.getCreatedAt().compareTo(a1.getCreatedAt());
                        });
                    }
                    adapter.updateData(authorizations);
                } else {
                    Log.e(TAG, "Error: " + response.code());
                    Toast.makeText(PickUpDropView.this, "Failed to load authorizations", Toast.LENGTH_SHORT).show();
                    adapter.updateData(new ArrayList<>());
                }
            }

            @Override
            public void onFailure(Call<List<PickupAuthorization>> call, Throwable t) {
                hideProgressBar();
                Log.e(TAG, "API call failed: " + t.getMessage());
                Toast.makeText(PickUpDropView.this, "Network error", Toast.LENGTH_SHORT).show();
                adapter.updateData(new ArrayList<>());
            }
        });
    }
}