package com.scholiq.activity.common.message.conference;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.conference.RoomInfo;
import com.scholiq.utils.SharedService;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class MeetingsListFragment extends Fragment {
    private ApiService apiService;
    private RecyclerView recyclerViewMeetings;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressMeetings;
    private TextView textNoMeetings;
    private MeetingsAdapter adapter;
    HomeUser homeUser=null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_meetings_list, container, false);
        initViews(view);
        setupRecyclerView();
        setupSwipeRefresh();
        fetchMeetings();
        return view;
    }

    private void initViews(View view) {
        recyclerViewMeetings = view.findViewById(R.id.recyclerViewMeetings);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        progressMeetings = view.findViewById(R.id.progressMeetings);
        textNoMeetings = view.findViewById(R.id.textNoMeetings);
    }

    private void setupRecyclerView() {
       homeUser = SharedService.getUserDetailsFromSharedPreferences(requireContext());

        recyclerViewMeetings.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new MeetingsAdapter(getContext(),homeUser.getName());
        recyclerViewMeetings.setAdapter(adapter);
    }

    private void setupSwipeRefresh() {
        swipeRefresh.setOnRefreshListener(this::fetchMeetings);
    }

    private void fetchMeetings() {
        progressMeetings.setVisibility(View.VISIBLE);
        textNoMeetings.setVisibility(View.GONE);
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(getContext());



        if (homeUser != null && homeUser.getTableName()!=null && !homeUser.getTableName().equalsIgnoreCase("student")) {
            Call<List<RoomInfo>> call = apiService.getRoomsBySchoolAndSession(homeUser.getSchoolId(),homeUser.getSession(),token);
            call.enqueue(new Callback<List<RoomInfo>>() {
                @Override
                public void onResponse(@NonNull Call<List<RoomInfo>> call, @NonNull Response<List<RoomInfo>> response) {
                    progressMeetings.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);

                    if (response.isSuccessful() && response.body() != null) {
                        List<RoomInfo> meetings = response.body();
                        if (meetings.isEmpty()) {
                            textNoMeetings.setVisibility(View.VISIBLE);
                        } else {
                            adapter.setMeetingsList(meetings);
                        }
                    } else {
                        textNoMeetings.setVisibility(View.VISIBLE);
                        Toast.makeText(requireContext(), "Failed to load meetings: " + response.message(), Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<List<RoomInfo>> call, @NonNull Throwable t) {
                    progressMeetings.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    textNoMeetings.setVisibility(View.VISIBLE);
                    Toast.makeText(requireContext(), "Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        } else {
            Call<List<RoomInfo>> call = apiService.getRoomsByForStudent(homeUser.getSchoolId(),homeUser.getSession(),homeUser.getClassName(),homeUser.getSection(),token);
            call.enqueue(new Callback<List<RoomInfo>>() {
                @Override
                public void onResponse(@NonNull Call<List<RoomInfo>> call, @NonNull Response<List<RoomInfo>> response) {
                    progressMeetings.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);

                    if (response.isSuccessful() && response.body() != null) {
                        List<RoomInfo> meetings = response.body();
                        if (meetings.isEmpty()) {
                            textNoMeetings.setVisibility(View.VISIBLE);
                        } else {
                            adapter.setMeetingsList(meetings);
                        }
                    } else {
                        textNoMeetings.setVisibility(View.VISIBLE);
                        Toast.makeText(requireContext(), "Failed to load meetings: " + response.message(), Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<List<RoomInfo>> call, @NonNull Throwable t) {
                    progressMeetings.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    textNoMeetings.setVisibility(View.VISIBLE);
                    Toast.makeText(requireContext(), "Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }


    }

    @Override
    public void onResume() {
        super.onResume();
        fetchMeetings(); // Refresh when returning to this fragment
    }
}