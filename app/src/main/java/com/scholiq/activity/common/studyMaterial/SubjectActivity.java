package com.scholiq.activity.common.studyMaterial;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.scholiq.R;
import com.scholiq.dto.StudyMaterial;
import com.scholiq.utils.SharedService;

import java.util.List;
import java.util.Map;

public class SubjectActivity extends AppCompatActivity {

    private ListView subjectListView;
    private String[] subjects;
    private Map<String, List<StudyMaterial>> subjectsMap; // Map for subjects and their materials

    public static final String ARG_CLASS_NAME = "class_name";
    public static final String ARG_SUBJECTS = "subjects";
    public static final String ARG_STUDY_MATERIAL = "study_material"; // New key to pass StudyMaterial
    private String className;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_subject);
        try {

            if (getIntent() != null) {
                className = getIntent().getStringExtra(ARG_CLASS_NAME);
                subjects = getIntent().getStringArrayExtra(ARG_SUBJECTS);
                subjectsMap = (Map<String, List<StudyMaterial>>) getIntent().getSerializableExtra("subjects_map");
                Map<String, List<StudyMaterial>> fromSharedPreferences = SharedService.getFromSharedPreferences(SubjectActivity.this, "study_material_map");
                if (subjectsMap != null && fromSharedPreferences != null) {
                    // Iterate through the keys (subjects) in subjectsMap
                    for (Map.Entry<String, List<StudyMaterial>> entry : subjectsMap.entrySet()) {
                        String subject = entry.getKey();
                        List<StudyMaterial> subjectMaterials = entry.getValue();

                        // Check if the subject exists in the shared preferences map
                        if (fromSharedPreferences.containsKey(subject)) {
                            List<StudyMaterial> storedMaterials = fromSharedPreferences.get(subject);

                            // Update each StudyMaterial in subjectsMap based on matching IDs from shared preferences
                            for (StudyMaterial material : subjectMaterials) {
                                for (StudyMaterial storedMaterial : storedMaterials) {
                                    if (material.getId().equals(storedMaterial.getId())) {
                                        // Update all fields of material with storedMaterial
                                        material.setTitle(storedMaterial.getTitle());
                                        material.setSubject(storedMaterial.getSubject());
                                        material.setType(storedMaterial.getType());
                                        material.setDescription(storedMaterial.getDescription());
                                        material.setClassName(storedMaterial.getClassName());
                                        material.setStaffId(storedMaterial.getStaffId());
                                        material.setStaffName(storedMaterial.getStaffName());
                                        material.setSolutionUrl(storedMaterial.getSolutionUrl());
                                        material.setPublished(storedMaterial.isPublished());
                                        material.setCreationDateTime(storedMaterial.getCreationDateTime());
                                        material.setSession(storedMaterial.getSession());
                                        material.setSchoolId(storedMaterial.getSchoolId());
                                        material.setCreatedBy(storedMaterial.getCreatedBy());
                                        material.setUpdatedBy(storedMaterial.getUpdatedBy());
                                        // Add file-related fields
                                        material.setFileContent(storedMaterial.getFileContent());
                                        material.setFileName(storedMaterial.getFileName());
                                        material.setFileExtension(storedMaterial.getFileExtension());
                                        break; // Exit inner loop once a match is found
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Toast.makeText(this, "No data available to update.", Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        subjectListView = findViewById(R.id.subjectListView);
        if (subjects != null && subjects.length > 0) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, subjects);
            subjectListView.setAdapter(adapter);
        } else {
            Toast.makeText(this, "No subjects available for this class", Toast.LENGTH_SHORT).show();
        }
        subjectListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String selectedSubject = subjects[position];
                List<StudyMaterial> studyMaterials = subjectsMap.get(selectedSubject);
                if (studyMaterials != null && !studyMaterials.isEmpty()) {
                    // Save the study materials to SharedPreferences
                    SharedService.saveToSharedPreferences(SubjectActivity.this, "selected_study_material", studyMaterials);
                    Intent intent = new Intent(SubjectActivity.this, PDFActivity.class);
                    intent.putExtra(PDFActivity.ARG_CLASS_NAME, className);
                    startActivity(intent);
                } else {
                    Toast.makeText(SubjectActivity.this, "No materials available for this subject", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}