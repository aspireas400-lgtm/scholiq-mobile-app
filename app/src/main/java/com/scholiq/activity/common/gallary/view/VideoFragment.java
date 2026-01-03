package com.scholiq.activity.common.gallary.view;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.Gallery;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class VideoFragment extends Fragment {

    private RecyclerView recyclerView;
    private VideoAdapter videoAdapter;
    private ShimmerFrameLayout shimmerFrameLayout;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_video, container, false);

        shimmerFrameLayout = view.findViewById(R.id.shimmer_view_container);
        shimmerFrameLayout.startShimmer();

        recyclerView = view.findViewById(R.id.recyclerViewVideos);
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));

        // Fetch videos from API
        fetchVideos();

        return view;
    }

    private void fetchVideos() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
        String token = SharedService.getAuthToken(getContext());

        // API call to fetch videos from gallery by type and schoolId
        Call<List<Gallery>> call = apiService.getGalleryByTypeAndSchoolId(
                homeUser.getSchoolId(),
                "video", // Pass type as "video"
                token
        );

        call.enqueue(new Callback<List<Gallery>>() {
            @Override
            public void onResponse(Call<List<Gallery>> call, Response<List<Gallery>> response) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);

                if (response.isSuccessful() && response.body() != null) {
                    List<Gallery> galleryList = response.body();
                    // Pass the gallery list directly to the adapter
                    videoAdapter = new VideoAdapter(getActivity(), galleryList);
                    recyclerView.setAdapter(videoAdapter);
                } else {
                    Toast.makeText(getActivity(), "Failed to fetch videos", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Gallery>> call, Throwable t) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);

                Log.e("VideoFragment", "Error fetching videos: " + t.getMessage());
                Toast.makeText(getActivity(), "Error fetching videos", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
