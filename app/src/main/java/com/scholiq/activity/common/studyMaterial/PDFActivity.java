package com.scholiq.activity.common.studyMaterial;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.scholiq.R;
import com.scholiq.dto.StudyMaterial;
import com.scholiq.utils.SharedService;

import java.util.List;

public class PDFActivity extends AppCompatActivity {
    public static final String ARG_STUDY_MATERIAL = "study_material";
    public static final String ARG_CLASS_NAME = "CLASS_NAME";
    
    private RecyclerView studyMaterialRecyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private LinearProgressIndicator progressIndicator;
    private TextView emptyStateTextView;
    private List<StudyMaterial> studyMaterials;
    private StudyMaterialAdapter adapter;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pdf);

        // Set up toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(getIntent().getStringExtra(ARG_CLASS_NAME));

        // Initialize views
        studyMaterialRecyclerView = findViewById(R.id.studyMaterialRecyclerView);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        progressIndicator = findViewById(R.id.progressIndicator);
        emptyStateTextView = findViewById(R.id.emptyStateTextView);

        // Set up RecyclerView
        studyMaterialRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        studyMaterialRecyclerView.setHasFixedSize(true);

        // Set up SwipeRefreshLayout
        swipeRefreshLayout.setOnRefreshListener(this::loadStudyMaterials);
        swipeRefreshLayout.setColorSchemeResources(
            R.color.colorPrimary,
            R.color.colorSecondary,
            R.color.colorAccent
        );

        // Initial load
        loadStudyMaterials();
    }

    private void loadStudyMaterials() {
        progressIndicator.setVisibility(View.VISIBLE);
        studyMaterialRecyclerView.setVisibility(View.GONE);
        emptyStateTextView.setVisibility(View.GONE);

        // Retrieve study materials from SharedPreferences
        studyMaterials = SharedService.getListFromSharedPreferences(this, "selected_study_material");

        if (studyMaterials != null && !studyMaterials.isEmpty()) {
            // Sort by creation date if available
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                studyMaterials.sort((m1, m2) -> {
                    if (m1.getCreationDateTime() == null && m2.getCreationDateTime() == null) {
                        return 0;
                    } else if (m1.getCreationDateTime() == null) {
                        return 1;
                    } else if (m2.getCreationDateTime() == null) {
                        return -1;
                    }
                    // Sort in reverse chronological order (newest first)
                    return m2.getCreationDateTime().compareTo(m1.getCreationDateTime());
                });
            }

            // Set up or update adapter
            if (adapter == null) {
                adapter = new StudyMaterialAdapter(this, studyMaterials);
                studyMaterialRecyclerView.setAdapter(adapter);
            } else {
                adapter.notifyDataSetChanged();
            }

            studyMaterialRecyclerView.setVisibility(View.VISIBLE);
            emptyStateTextView.setVisibility(View.GONE);
        } else {
            studyMaterialRecyclerView.setVisibility(View.GONE);
            emptyStateTextView.setVisibility(View.VISIBLE);
        }

        progressIndicator.setVisibility(View.GONE);
        swipeRefreshLayout.setRefreshing(false);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
