package com.scholiq.activity.common.leave;

import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Leave;
import com.scholiq.utils.SharedService;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ViewLeaveApplicationsFragment extends Fragment {
    private RecyclerView recyclerView;
    private LeaveApplicationsAdapter adapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_view_leave_applications, container, false);
        recyclerView = view.findViewById(R.id.recycler_view_applied_leaves);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        fetchLeaveApplications();
        return view;
    }

    private void fetchLeaveApplications() {
        // Get Retrofit instance and prepare API service
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);

        // Get user token from SharedPreferences
        String token = SharedService.getAuthToken(getContext());
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
        Call<List<Leave>> call = apiService.getLeaveApplications(homeUser.getTableId(), homeUser.getSchoolId(),
                homeUser.getSession(), token);

        call.enqueue(new Callback<List<Leave>>() {
            @Override
            public void onResponse(Call<List<Leave>> call, Response<List<Leave>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Leave> leaveApplications = response.body();
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        Collections.sort(leaveApplications, Comparator
                                .comparing(Leave::getCreationDateTime, Comparator.nullsLast(Comparator.naturalOrder()))
                                .reversed());
                    }
                    adapter = new LeaveApplicationsAdapter(leaveApplications, getContext());
                    recyclerView.setAdapter(adapter);
                } else {
                    Toast.makeText(getContext(), "Failed to fetch data", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Leave>> call, Throwable t) {
                Toast.makeText(getContext(), "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
