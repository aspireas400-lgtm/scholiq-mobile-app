package com.scholiq.activity.common.studyMaterial;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.StudyMaterial;
import com.scholiq.utils.SharedService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class StudyMaterialStudentActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ClassGridAdapter adapter;
    private Map<String, Map<String, List<StudyMaterial>>> materialsMap;
    private ShimmerFrameLayout shimmerFrameLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_study_material_student);

        // Set up toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle(R.string.study_materials);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        // Initialize views
        recyclerView = findViewById(R.id.classRecyclerView);
        shimmerFrameLayout = findViewById(R.id.shimmer_layout);

        // Set up RecyclerView
        int spanCount = getResources().getInteger(R.integer.grid_column_count);
        recyclerView.setLayoutManager(new GridLayoutManager(this, spanCount));
        recyclerView.setHasFixedSize(true);

        // Start loading
        shimmerFrameLayout.startShimmer();
        fetchGroupedStudyMaterials();
    }

    private void fetchGroupedStudyMaterials() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        Call<Map<String, Map<String, List<StudyMaterial>>>> call = apiService.getGroupedStudyMaterials(
            homeUser.getSchoolId(),
            homeUser.getSession(), 
            token
        );

        call.enqueue(new Callback<Map<String, Map<String, List<StudyMaterial>>>>() {
            @Override
            public void onResponse(Call<Map<String, Map<String, List<StudyMaterial>>>> call,
                                 Response<Map<String, Map<String, List<StudyMaterial>>>> response) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);

                if (response.isSuccessful() && response.body() != null) {
                    materialsMap = response.body();
                    setupRecyclerView();
                } else {
                    showError(getString(R.string.error_fetching_materials));
                }
            }

            @Override
            public void onFailure(Call<Map<String, Map<String, List<StudyMaterial>>>> call,
                                Throwable t) {
                shimmerFrameLayout.stopShimmer();
                shimmerFrameLayout.setVisibility(View.GONE);
                showError(getString(R.string.error_network));
            }
        });
    }

    private void setupRecyclerView() {
        if (materialsMap == null || materialsMap.isEmpty()) {
            showError(getString(R.string.no_classes_available));
            return;
        }

        adapter = new ClassGridAdapter(materialsMap, this::onClassSelected);
        recyclerView.setAdapter(adapter);
    }

    private void onClassSelected(String className, Map<String, List<StudyMaterial>> subjectsMap) {
        if (className == null || className.trim().isEmpty()) {
            showError(getString(R.string.invalid_class_selected));
            return;
        }

        if (subjectsMap == null || subjectsMap.isEmpty()) {
            showError(getString(R.string.no_subjects_for_class));
            return;
        }

        // Process and save the materials
        SharedService.saveToSharedPreferences(this, "study_material_map", subjectsMap);
        
        // Create processed map without large data
        HashMap<String, List<StudyMaterial>> processedMap = new HashMap<>();
        for (Map.Entry<String, List<StudyMaterial>> entry : subjectsMap.entrySet()) {
            String subject = entry.getKey();
            if (subject != null && !subject.trim().isEmpty()) {
                List<StudyMaterial> processedMaterials = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    processedMaterials = entry.getValue().stream()
                        .map(this::createLightweightCopy)
                        .toList();
                }
                processedMap.put(subject, processedMaterials);
            }
        }

        // Start SubjectActivity
        String[] subjects = processedMap.keySet().toArray(new String[0]);
        Intent intent = new Intent(this, SubjectActivity.class);
        intent.putExtra(SubjectActivity.ARG_CLASS_NAME, className);
        intent.putExtra(SubjectActivity.ARG_SUBJECTS, subjects);
        intent.putExtra("subjects_map", processedMap);
        startActivity(intent);
    }

    private StudyMaterial createLightweightCopy(StudyMaterial original) {
        StudyMaterial copy = new StudyMaterial();
        copy.setId(original.getId());
        copy.setTitle(original.getTitle());
        copy.setSubject(original.getSubject());
        copy.setType(original.getType());
        copy.setDescription(original.getDescription());
        copy.setClassName(original.getClassName());
        copy.setStaffId(original.getStaffId());
        copy.setStaffName(original.getStaffName());
        copy.setSolutionUrl(original.getSolutionUrl());
        copy.setPublished(original.isPublished());
        copy.setCreationDateTime(original.getCreationDateTime());
        copy.setSession(original.getSession());
        copy.setSchoolId(original.getSchoolId());
        copy.setCreatedBy(original.getCreatedBy());
        copy.setUpdatedBy(original.getUpdatedBy());
        copy.setFileExtension(original.getFileExtension());
        copy.setFileName(original.getFileName());
        copy.setFileContent(original.getFileContent());
        return copy;
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
