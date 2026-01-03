package com.scholiq.activity.common.studyMaterial;

import static com.scholiq.utils.SharedService.getMasterDataFromSharedPreferences;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Section;
import com.scholiq.dto.StudyMaterial;
import com.scholiq.dto.Subject;
import com.scholiq.utils.SharedService;

import org.apache.commons.lang3.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class CreateStudyMaterialActivity extends AppCompatActivity {
    private static final int PICK_FILE_REQUEST = 1;
    private static final int REQUEST_CODE_SELECT_DOCUMENT = 1;
    private EditText editTextTitle, editTextDescription, editTextSolutionUrl;
    private Spinner spinnerClassName, editTextType, spinnerSubject;
    private List<byte[]> selectedFiles = new ArrayList<>();
    private Map<String, List<String>> classSectionsMap;
    private List<String> subjectList = new ArrayList<>(); // Global subject list
    private ApiService studyMaterialApi;
    private Button btnRemoveFile;
    private TextView fileNameTextView;
    private LinearLayout fileItemLayout;
    private Uri selectedFileUri;
    private byte[] documentBytes;
    private String fileName;
    private String fileExtension;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_study_material);
        Retrofit retrofit = RetrofitClient.getClient();
        studyMaterialApi = retrofit.create(ApiService.class);

        editTextTitle = findViewById(R.id.editTextTitle);
        spinnerSubject = findViewById(R.id.spinnerSubject);
        editTextType = findViewById(R.id.editTextType);
        editTextDescription = findViewById(R.id.editTextDescription);
        editTextSolutionUrl = findViewById(R.id.editTextSolutionUrl);
        spinnerClassName = findViewById(R.id.spinnerClassName);
        btnRemoveFile = findViewById(R.id.btn_remove_file);
        fileNameTextView = findViewById(R.id.file_name);
        fileItemLayout = findViewById(R.id.file_item_layout);
        fileItemLayout.setVisibility(View.GONE);
        ImageButton btnUploadDocument = findViewById(R.id.btn_upload_document);
        Button buttonSubmit = findViewById(R.id.buttonSubmit);

        buttonSubmit.setOnClickListener(v -> submitStudyMaterial());

        // Initialize class section data and populate spinner
        initializeClassSectionData();
        populateClassDropdown();

        populateSubjectSpinner();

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
    }

    private void removeFile() {
        selectedFileUri = null;
        // Clear the file name and hide the layout
        fileNameTextView.setText("");
        fileItemLayout.setVisibility(View.GONE);
        documentBytes = null;
        fileName = null;
        fileExtension = null;
        Toast.makeText(this, "File removed", Toast.LENGTH_SHORT).show();
    }

    private void selectFiles() {
        filePickerLauncher.launch(new String[]{"application/pdf", "image/*"});
    }

    private final ActivityResultLauncher<String[]> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenMultipleDocuments(),
            result -> {
                selectedFiles.clear();
                for (Uri uri : result) {
                    try (InputStream inputStream = getContentResolver().openInputStream(uri);
                         ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
                        byte[] buffer = new byte[1024];
                        int bytesRead;
                        while ((bytesRead = inputStream.read(buffer)) != -1) {
                            byteArrayOutputStream.write(buffer, 0, bytesRead);
                        }
                        selectedFiles.add(byteArrayOutputStream.toByteArray());
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(this, "Failed to add file: " + uri.getLastPathSegment(), Toast.LENGTH_SHORT).show();
                    }
                }
                Toast.makeText(this, selectedFiles.size() + " files selected", Toast.LENGTH_SHORT).show();
            }
    );

    private List<String> getBase64EncodedFiles(List<byte[]> files) {
        List<String> encodedFiles = new ArrayList<>();
        for (byte[] file : files) {
            // Use NO_WRAP to prevent new lines in Base64 encoding
            encodedFiles.add(Base64.encodeToString(file, Base64.NO_WRAP));
        }
        return encodedFiles;
    }

    private void submitStudyMaterial() {
        String title = editTextTitle.getText().toString();
        String subject = spinnerSubject.getSelectedItem().toString();
        String type = editTextType.getSelectedItem().toString();
        String description = editTextDescription.getText().toString();
        String solutionUrl = editTextSolutionUrl.getText().toString();
        String className = spinnerClassName.getSelectedItem().toString();
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        if (title.trim().isEmpty()) {
            Toast.makeText(this, "Please enter a valid title", Toast.LENGTH_SHORT).show();
            return;
        }

        StudyMaterial studyMaterial = new StudyMaterial();
        studyMaterial.setTitle(title);
        studyMaterial.setSubject(subject);
        studyMaterial.setType(type);
        studyMaterial.setDescription(description);
        studyMaterial.setClassName(className);
        studyMaterial.setSolutionUrl(solutionUrl);
        studyMaterial.setSession(homeUser.getSession());
        studyMaterial.setSchoolId(homeUser.getSchoolId());
        
        // Set file related fields
        if (documentBytes != null && documentBytes.length > 0) {
            studyMaterial.setFileContent(documentBytes);
            studyMaterial.setFileName(fileName);
            studyMaterial.setFileExtension(fileExtension);
        }

        String token = SharedService.getAuthToken(this);
        Call<StudyMaterial> call = studyMaterialApi.createOrUpdateStudyMaterial(studyMaterial, token);
        call.enqueue(new Callback<StudyMaterial>() {
            @Override
            public void onResponse(Call<StudyMaterial> call, Response<StudyMaterial> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(CreateStudyMaterialActivity.this, 
                        "Study material submitted successfully", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(CreateStudyMaterialActivity.this, 
                        StudyMaterialStudentActivity.class);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(CreateStudyMaterialActivity.this, 
                        "Failed to submit study material", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<StudyMaterial> call, Throwable t) {
                Toast.makeText(CreateStudyMaterialActivity.this, 
                    "API call failed: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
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

        if (masterData == null || !masterData.containsKey("subjects")) {
            Toast.makeText(this, "No class sections data found.", Toast.LENGTH_SHORT).show();
            return;
        }
        String subjectJson = gson.toJson(masterData.get("subjects"));
        List<Subject> subjectL = gson.fromJson(subjectJson, new TypeToken<List<Subject>>() {
        }.getType());

        for (Subject subject : subjectL) {
            if (subject != null && StringUtils.isNotEmpty(subject.getName())) {
                subjectList.add(subject.getName());
            }
        }
    }

    private void populateClassDropdown() {
        if (classSectionsMap != null && !classSectionsMap.isEmpty()) {
            List<String> classKeys = new ArrayList<>(classSectionsMap.keySet());
            Collections.sort(classKeys);  // Sort the list alphabetically
            ArrayAdapter<String> classAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, classKeys);
            classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);  // Optional: Dropdown view styling
            spinnerClassName.setAdapter(classAdapter);  // Replace 'spinner' with your actual Spinner instance
        } else {
            Toast.makeText(this, "No class data available", Toast.LENGTH_SHORT).show();
            ArrayAdapter<String> emptyAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>());
            spinnerClassName.setAdapter(emptyAdapter);
        }
    }


    private void populateSubjectSpinner() {
        ArrayAdapter<String> subjectAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, subjectList);
        subjectAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSubject.setAdapter(subjectAdapter);
    }

    private String getFileName(Uri uri) {
        String fileName = uri.getLastPathSegment();
        if (fileName != null) {
            int lastSlashIndex = fileName.lastIndexOf('/');
            return lastSlashIndex != -1 ? fileName.substring(lastSlashIndex + 1) : fileName;
        }
        return "Unknown";
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SELECT_DOCUMENT && resultCode == RESULT_OK && data != null) {
            selectedFileUri = data.getData();
            if (selectedFileUri != null) {
                try {
                    // Get file name and extension
                    Cursor returnCursor = getContentResolver().query(selectedFileUri, null, null, null, null);
                    if (returnCursor != null) {
                        int nameIndex = returnCursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        returnCursor.moveToFirst();
                        String fullFileName = returnCursor.getString(nameIndex);
                        returnCursor.close();

                        fileName = fullFileName;
                        int lastDot = fullFileName.lastIndexOf('.');
                        if (lastDot > 0) {
                            fileExtension = fullFileName.substring(lastDot + 1);
                        }

                        // Read file content
                        InputStream inputStream = getContentResolver().openInputStream(selectedFileUri);
                        ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
                        int bufferSize = 1024;
                        byte[] buffer = new byte[bufferSize];
                        int len;
                        while ((len = inputStream.read(buffer)) != -1) {
                            byteBuffer.write(buffer, 0, len);
                        }
                        documentBytes = byteBuffer.toByteArray();

                        // Update UI
                        fileNameTextView.setText(fileName);
                        fileItemLayout.setVisibility(View.VISIBLE);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Error reading file", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }
}
