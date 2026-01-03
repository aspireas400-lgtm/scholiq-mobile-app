package com.scholiq.activity.student.fee;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.FeeDeposit;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FeesStudentActivity extends AppCompatActivity {
    private ApiService apiService;
    private HomeUser homeUser;
    private RecyclerView feeStatusRecyclerView;
    private FeeStatusAdapter feeStatusAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_fees_student);

        feeStatusRecyclerView = findViewById(R.id.fee_status_recycler_view);

        // Set up RecyclerView
        feeStatusRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Fetch data from the server
        fetchFeeDeposits();
    }

    private void fetchFeeDeposits() {
        apiService = RetrofitClient.getClient().create(ApiService.class);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<List<FeeDeposit>> call = apiService.getFeeDeposits(homeUser.getSchoolId(), homeUser.getSession(), homeUser.getTableId(), token); // Replace with actual values

        call.enqueue(new Callback<List<FeeDeposit>>() {
            @Override
            public void onResponse(Call<List<FeeDeposit>> call, Response<List<FeeDeposit>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<FeeDeposit> feeDeposits = response.body();
                    feeStatusAdapter = new FeeStatusAdapter(feeDeposits);
                    feeStatusRecyclerView.setAdapter(feeStatusAdapter);
                } else {
                    Toast.makeText(FeesStudentActivity.this, "No data found", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<FeeDeposit>> call, Throwable t) {
                Log.e("FeesStudentActivity", "Error fetching fee deposits", t);
                Toast.makeText(FeesStudentActivity.this, "Failed to fetch data", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
