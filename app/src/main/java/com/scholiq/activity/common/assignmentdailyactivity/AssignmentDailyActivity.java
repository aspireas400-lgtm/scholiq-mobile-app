package com.scholiq.activity.common.assignmentdailyactivity;

import static com.scholiq.utils.SharedService.getMasterDataFromSharedPreferences;
import static com.scholiq.utils.SharedService.saveDailyTask;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.activity.student.dailyActivity.DailyActivityAdapter;
import com.scholiq.activity.student.dailyActivity.DailyActivityDetailActivity;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.DailyTask;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Section;
import com.scholiq.dto.Subject;
import com.scholiq.utils.SharedService;

import org.apache.commons.lang3.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class AssignmentDailyActivity extends AppCompatActivity implements DailyActivityAdapter.OnItemClickListener {
    private static final int PICK_FILE_REQUEST = 1;
    private static final int REQUEST_CODE_SELECT_DOCUMENT = 1;
    private RecyclerView recyclerView;
    private FloatingActionButton fabAdd;
    private DailyActivityAdapter adapter;
    private String type;
    private Map<String, List<String>> classSectionsMap;
    private List<String> subjects = new ArrayList<>();
    byte[] documentBytes;
    private ShimmerFrameLayout shimmerFrameLayout;
    private Button btnRemoveFile;
    private TextView fileNameTextView;
    private LinearLayout fileItemLayout;
    private Uri selectedFileUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initializeClassSectionData();
        setContentView(R.layout.activity_assignment_daily);
        shimmerFrameLayout = findViewById(R.id.shimmer_view_container);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        if (getIntent() != null && getIntent().hasExtra("activityType")) {
            type = getIntent().getStringExtra("activityType");
        }

        // Fetch and display daily tasks
        fetchDailyTasksFromApi();

        // Initialize Floating Action Button
        fabAdd = findViewById(R.id.fab_add);
        fabAdd.setOnClickListener(v -> showCreateTaskDialog());
    }

    private void showCreateTaskDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.assignment_daily_activity_create, null);
        builder.setView(dialogView);

        // Find dialog UI elements
        Spinner spinnerType = dialogView.findViewById(R.id.spinner_type);
        Spinner spinnerClass = dialogView.findViewById(R.id.spinner_class);
        Spinner spinnerSection = dialogView.findViewById(R.id.spinner_section);
        Spinner spinnerSubject = dialogView.findViewById(R.id.spinner_subject);
        EditText taskTitle = dialogView.findViewById(R.id.task_title);
        EditText taskDescription = dialogView.findViewById(R.id.task_description);
        Button btnSubmit = dialogView.findViewById(R.id.btn_submit);
        ImageButton btnUploadDocument = dialogView.findViewById(R.id.btn_upload_document);
        btnRemoveFile = dialogView.findViewById(R.id.btn_remove_file);
        fileNameTextView = dialogView.findViewById(R.id.file_name);
        fileItemLayout = dialogView.findViewById(R.id.file_item_layout);
        fileItemLayout.setVisibility(View.GONE);
        // Set up assignment type dropdown
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{"Assignment", "Daily Activity"});
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(typeAdapter);

        // Populate class dropdown
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>(classSectionsMap != null ? new TreeSet<>(classSectionsMap.keySet()) : new ArrayList<>()));
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClass.setAdapter(classAdapter);
        // Initialize an empty section adapter
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>());
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSection.setAdapter(sectionAdapter);

        // Initialize an empty section adapter
        ArrayAdapter<String> subjectAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, subjects);
        subjectAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSubject.setAdapter(subjectAdapter);

        // Set up document upload button
        btnUploadDocument.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*"); // Allow all file types
            String[] mimeTypes = {"application/pdf", "image/*"};
            intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
            startActivityForResult(intent, REQUEST_CODE_SELECT_DOCUMENT);
        });
        btnRemoveFile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                removeFile();
            }
        });

        // Update sections based on the selected class
        spinnerClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedClass = spinnerClass.getSelectedItem().toString();
                List<String> sections = classSectionsMap.get(selectedClass);
                sectionAdapter.clear();
                if (sections != null) {
                    sectionAdapter.addAll(sections);
                }
                sectionAdapter.notifyDataSetChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        AlertDialog dialog = builder.create();
        dialog.show();

        // Submit button listener
        btnSubmit.setOnClickListener(v -> {
            String selectedType = spinnerType.getSelectedItem().toString();
            String selectedClass = spinnerClass.getSelectedItem().toString();
            String selectedSection = spinnerSection.getSelectedItem().toString();
            String selectedSubject = spinnerSubject.getSelectedItem().toString();
            String title = taskTitle.getText().toString();
            String description = taskDescription.getText().toString();

            createDailyTask(selectedType, selectedClass, selectedSection, title, description, selectedSubject);
            dialog.dismiss();
        });
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SELECT_DOCUMENT && resultCode == RESULT_OK && data != null) {
            selectedFileUri = data.getData();
            if (selectedFileUri != null) {
                long fileSize = getFileSize(selectedFileUri);
                if (fileSize > 2 * 1024 * 1024) {  // 2 MB limit
                    Toast.makeText(this, "The file size exceeds the 2 MB limit", Toast.LENGTH_SHORT).show();
                    return;  // Stop processing if the file is too large
                }
                String fileName = getFileName(selectedFileUri);
                fileNameTextView.setText(fileName);
                try (InputStream inputStream = getContentResolver().openInputStream(selectedFileUri);
                     ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        byteArrayOutputStream.write(buffer, 0, bytesRead);
                    }
                    documentBytes = byteArrayOutputStream.toByteArray();
                    fileItemLayout.setVisibility(View.VISIBLE);
                    // Use documentBytes as needed
                    Toast.makeText(this, "Document selected and converted to byte array", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Failed to process document: " + selectedFileUri.getPath(), Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private long getFileSize(Uri fileUri) {
        long fileSize = 0;
        try (Cursor cursor = getContentResolver().query(fileUri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex != -1) {
                    fileSize = cursor.getLong(sizeIndex);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return fileSize;
    }

    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = getMasterDataFromSharedPreferences(this);
        if (masterData == null || !masterData.containsKey("classSections")) {
            Toast.makeText(this, "No class sections data found.", Toast.LENGTH_SHORT).show();
            return;
        }
        Gson gson = new Gson();
        String classSectionsJson = gson.toJson(masterData.get("classSections"));
        List<ClassSection> classSections = gson.fromJson(classSectionsJson, new TypeToken<List<ClassSection>>() {
        }.getType());


        if (masterData == null || !masterData.containsKey("subjects")) {
            Toast.makeText(this, "No class sections data found.", Toast.LENGTH_SHORT).show();
            return;
        }
        String subjectJson = gson.toJson(masterData.get("subjects"));
        List<Subject> subjectList = gson.fromJson(subjectJson, new TypeToken<List<Subject>>() {
        }.getType());

        for (Subject subject : subjectList) {
            if (subject != null && StringUtils.isNotEmpty(subject.getName())) {
                subjects.add(subject.getName());
            }
        }

        if (classSections != null) {
            for (ClassSection classSection : classSections) {
                List<String> sectionNames = new ArrayList<>();
                if (classSection.getSections() != null) {
                    for (Section section : classSection.getSections()) {
                        if (section.getName() != null && !section.getName().isEmpty()) {
                            sectionNames.add(section.getName());
                        }
                    }
                }
                classSectionsMap.put(classSection.getName(), sectionNames);
            }
        }
    }

    private void createDailyTask(String type, String selectedClass, String selectedSection, String title, String description, String selectedSubject) {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService dailyTaskApi = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        DailyTask newTask = new DailyTask();
        newTask.setTitle(title);
        newTask.setMessage(description);
        newTask.setSchoolId(homeUser.getSchoolId());
        newTask.setSession(homeUser.getSession());
        newTask.setType(type);
        newTask.setClassName(selectedClass);
        newTask.setSection(selectedSection);
        newTask.setSubject(selectedSubject);
        newTask.setStaffId(homeUser.getTableId());
        newTask.setStaffName(homeUser.getName());
        newTask.setDocs(documentBytes);

        Call<Void> call = dailyTaskApi.createDailyTask(newTask, token);
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(AssignmentDailyActivity.this, "Task created successfully!", Toast.LENGTH_SHORT).show();
                    fetchDailyTasksFromApi();
                } else {
                    Toast.makeText(AssignmentDailyActivity.this, "Failed to create task", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(AssignmentDailyActivity.this, "API call failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void fetchDailyTasksFromApi() {
        shimmerFrameLayout.startShimmer(); // Start shimmer animation
        shimmerFrameLayout.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);

        Retrofit retrofit = RetrofitClient.getClient();
        ApiService dailyTaskApi = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<List<DailyTask>> call = dailyTaskApi.getDailyTasks(
                homeUser.getSchoolId(),
                homeUser.getSession(), type,
                homeUser.getTableId(), homeUser.getRole(), token
        );

        try {
            call.enqueue(new Callback<List<DailyTask>>() {
                @Override
                public void onResponse(Call<List<DailyTask>> call, Response<List<DailyTask>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        shimmerFrameLayout.stopShimmer(); // Stop shimmer animation
                        shimmerFrameLayout.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                        List<DailyTask> responseData = response.body();
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            Collections.sort(responseData, Comparator.comparing(DailyTask::getCreatedDate, Comparator.nullsLast(Comparator.reverseOrder())));
                        }
                        adapter = new DailyActivityAdapter(responseData, AssignmentDailyActivity.this);
                        recyclerView.setAdapter(adapter);
                    } else {
                        Log.e("API Error", "Response Code: " + response.code());
                        try {
                            if (response.errorBody() != null) {
                                Log.e("Error Body", response.errorBody().string());
                            }
                        } catch (IOException e) {
                            Log.e("Error Parsing Body", e.getMessage());
                        }
                        Toast.makeText(AssignmentDailyActivity.this, "Failed to fetch daily tasks.", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<List<DailyTask>> call, Throwable t) {
                    Log.e("API Call Failure", "API call failed: " + t.getMessage());
                    Toast.makeText(AssignmentDailyActivity.this, "API call failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        } catch (Exception exception) {
            Log.e("Exception", "Exception during API call: " + exception.getMessage());
        }
    }

    @Override
    public void onItemClick(DailyTask task) {
        try {
            saveDailyTask(this, task);
            Intent intent = new Intent(AssignmentDailyActivity.this, DailyActivityDetailActivity.class);
            task.setDocs(null);
            task.setDoc(null);
            intent.putExtra("task", task);
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(AssignmentDailyActivity.this, "Failed to open task details", Toast.LENGTH_SHORT).show();
        }
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*"); // Accept all file types
        startActivityForResult(Intent.createChooser(intent, "Select a file"), PICK_FILE_REQUEST);
    }


    // Get the file name from the URI
    private String getFileName(Uri uri) {
        String fileName = uri.getLastPathSegment();
        if (fileName != null) {
            int lastSlashIndex = fileName.lastIndexOf('/');
            return lastSlashIndex != -1 ? fileName.substring(lastSlashIndex + 1) : fileName;
        }
        return "Unknown";
    }

    // Remove the selected file
    private void removeFile() {
        selectedFileUri = null;
        // Clear the file name and hide the layout
        fileNameTextView.setText("");
        fileItemLayout.setVisibility(View.GONE);
        documentBytes = null;
        Toast.makeText(this, "File removed", Toast.LENGTH_SHORT).show();
    }

}
