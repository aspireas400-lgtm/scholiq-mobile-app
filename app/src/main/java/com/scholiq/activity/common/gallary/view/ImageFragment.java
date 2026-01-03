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

public class ImageFragment extends Fragment {

    private RecyclerView recyclerView;
    private ImageAdapter imageAdapter;
    private ShimmerFrameLayout shimmerFrameLayout;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_image, container, false);
        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        recyclerView = view.findViewById(R.id.recyclerViewImages);
        shimmerFrameLayout = view.findViewById(R.id.shimmerFrameLayout);
        layoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        recyclerView.setLayoutManager(layoutManager);

        shimmerFrameLayout.startShimmer(); // Start shimmer animation

        fetchImages(); // Fetch images from API

        return view;
    }

    private void fetchImages() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
        String token = SharedService.getAuthToken(getContext());

        Call<List<Gallery>> call = apiService.getGalleryByTypeAndSchoolId(
                homeUser.getSchoolId(),
                "image", // Pass type as "image"
                token
        );

        call.enqueue(new Callback<List<Gallery>>() {
            @Override
            public void onResponse(Call<List<Gallery>> call, Response<List<Gallery>> response) {
                shimmerFrameLayout.stopShimmer(); // Stop shimmer animation
                shimmerFrameLayout.setVisibility(View.GONE); // Hide shimmer layout
                recyclerView.setVisibility(View.VISIBLE); // Show the recycler view

                if (response.isSuccessful() && response.body() != null) {
                    List<Gallery> galleryList = response.body();
                    imageAdapter = new ImageAdapter(getActivity(), galleryList);
                    recyclerView.setAdapter(imageAdapter);
                } else {
                    Toast.makeText(getActivity(), "Failed to fetch images", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Gallery>> call, Throwable t) {
                shimmerFrameLayout.stopShimmer(); // Stop shimmer animation
                shimmerFrameLayout.setVisibility(View.GONE); // Hide shimmer layout
                recyclerView.setVisibility(View.VISIBLE); // Show the recycler view

                Log.e("ImageFragment", "Error fetching images: " + t.getMessage());
                Toast.makeText(getActivity(), "Error fetching images", Toast.LENGTH_SHORT).show();
            }
        });
    }
}