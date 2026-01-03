package com.scholiq.activity.common.pickuptransport.create;

import static com.android.volley.VolleyLog.TAG;
import static com.scholiq.utils.SharedService.getMasterDataFromSharedPreferences;
import static com.scholiq.utils.SharedService.getSchoolDetailsFromSharedPreferences;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.SchoolDetails;
import com.scholiq.dto.Section;
import com.scholiq.dto.Student;
import com.scholiq.dto.Subject;
import com.scholiq.dto.transport.PickupAuthorization;
import com.scholiq.utils.SharedService;

import org.apache.commons.lang3.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class PickupAuthorizationActivity extends AppCompatActivity {
    // UI Components
    private AutoCompleteTextView acClassName, acSection, etStudentName, etParentContact;
    private TextInputEditText etRollNumber, etClassTeacher, etFatherName, etMotherName, etGuardianName;
    private TextInputEditText etAuthorizedPersonName, etRelationship, etContactNumber, etIdProofNumber;
    private TextInputEditText etValidFromDate, etValidUntilDate;
    private Spinner spinnerIdProofType;
    private CheckBox cbOneTime;
    private ImageView ivPhoto;
    private Button btnTakePhoto, btnSelectPhoto, btnSubmit;
    private ProgressBar progressBar;
    Student student;
    // Data holders
    private Bitmap selectedPhotoBitmap;
    private Map<String, List<String>> classSectionsMap;
    private List<String> subjectList = new ArrayList<>();
    private List<SchoolDetails> students = new ArrayList<>();
    private List<String> parentContacts = new ArrayList<>();
    private List<SchoolDetails> schoolDetails;
    String selectedContact;
    // Constants
    private static final int REQUEST_IMAGE_CAPTURE = 101;
    private static final int REQUEST_PICK_IMAGE = 102;

    private static final int CAMERA_REQUEST_CODE = 100;
    private static final int GALLERY_REQUEST_CODE = 101;
    private static final int CAMERA_PERMISSION_CODE = 102;

    // ID Proof Types for spinner
    private String[] idProofTypes = {"Aadhar Card", "Driving License", "Voter ID", "Passport", "Other"};
    HomeUser homeUser;
    private Calendar calendar;
    private Bitmap photoBitmap;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pickup_authorization);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        calendar = Calendar.getInstance();
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
        schoolDetails = getSchoolDetailsFromSharedPreferences(this);

        // Initialize UI components
        initViews();

        // Initialize class section data first
        initializeClassSectionData();

        // Setup adapters for dropdowns
        setupAdapters();

        // Setup click listeners
        setupListeners();
    }

    private void initViews() {
        // AutoCompleteTextViews
        acClassName = findViewById(R.id.acClassName);
        acSection = findViewById(R.id.acSection);
        etStudentName = findViewById(R.id.etStudentName);
        etParentContact = findViewById(R.id.etParentContact);

        // TextInputEditTexts
        etRollNumber = findViewById(R.id.etRollNumber);
        etClassTeacher = findViewById(R.id.etClassTeacher);
        etFatherName = findViewById(R.id.etFatherName);
        etMotherName = findViewById(R.id.etMotherName);
        etGuardianName = findViewById(R.id.etGuardianName);
        etAuthorizedPersonName = findViewById(R.id.etAuthorizedPersonName);
        etRelationship = findViewById(R.id.etRelationship);
        etContactNumber = findViewById(R.id.etContactNumber);
        etIdProofNumber = findViewById(R.id.etIdProofNumber);
        etValidFromDate = findViewById(R.id.etValidFromDate);
        etValidUntilDate = findViewById(R.id.etValidUntilDate);

        // Other UI elements
        spinnerIdProofType = findViewById(R.id.spinnerIdProofType);
        cbOneTime = findViewById(R.id.cbOneTime);
        ivPhoto = findViewById(R.id.ivPhoto);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnSelectPhoto = findViewById(R.id.btnSelectPhoto);
        btnSubmit = findViewById(R.id.btnSubmit);
        progressBar = findViewById(R.id.progressBar);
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

        // Load subjects
        if (masterData.containsKey("subjects")) {
            String subjectJson = gson.toJson(masterData.get("subjects"));
            List<Subject> subjectL = gson.fromJson(subjectJson, new TypeToken<List<Subject>>() {
            }.getType());

            for (Subject subject : subjectL) {
                if (subject != null && StringUtils.isNotEmpty(subject.getName())) {
                    subjectList.add(subject.getName());
                }
            }
        }
    }

    private void setupAdapters() {
        populateClassDropdown();

        ArrayAdapter<String> idProofAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, idProofTypes);
        idProofAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerIdProofType.setAdapter(idProofAdapter);
    }

    private void populateClassDropdown() {
        if (classSectionsMap != null && !classSectionsMap.isEmpty()) {
            List<String> classKeys = new ArrayList<>(classSectionsMap.keySet());
            Collections.sort(classKeys);
            ArrayAdapter<String> classAdapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_dropdown_item_1line, classKeys);
            acClassName.setAdapter(classAdapter);
        } else {
            Toast.makeText(this, "No class data available", Toast.LENGTH_SHORT).show();
            ArrayAdapter<String> emptyAdapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
            acClassName.setAdapter(emptyAdapter);
        }
    }

    private void populateSectionDropdown(String selectedClass) {
        if (classSectionsMap != null && classSectionsMap.containsKey(selectedClass)) {
            List<String> sections = classSectionsMap.get(selectedClass);
            if (sections != null && !sections.isEmpty()) {
                ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(
                        this, android.R.layout.simple_dropdown_item_1line, sections);
                acSection.setAdapter(sectionAdapter);
                acSection.setEnabled(true);
            } else {
                acSection.setAdapter(null);
                acSection.setEnabled(false);
                Toast.makeText(this, "No sections available for selected class", Toast.LENGTH_SHORT).show();
            }
        } else {
            acSection.setAdapter(null);
            acSection.setEnabled(false);
        }
        acSection.setText("");
    }

    private void setupListeners() {
        // Class selection listener
        acClassName.setOnItemClickListener((parent, view, position, id) -> {
            String selectedClass = (String) parent.getItemAtPosition(position);
            populateSectionDropdown(selectedClass);

            // Clear section and student selections when class changes
            acSection.setText("");
            etStudentName.setText("");
            clearStudentDetails();

            try {
                // Filter students by class using local school details
                filterStudentsByClass(selectedClass);
            } catch (Exception e) {
                Toast.makeText(PickupAuthorizationActivity.this,
                        "Error filtering students: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        });

        // Section selection listener
        acSection.setOnItemClickListener((parent, view, position, id) -> {
            String selectedClass = acClassName.getText().toString().trim();
            String selectedSection = (String) parent.getItemAtPosition(position);

            // Clear student selection when section changes
            etStudentName.setText("");
            clearStudentDetails();

            try {
                if (!selectedClass.isEmpty()) {
                    // Filter students by class and section using local school details
                    filterStudentsByClassAndSection(selectedClass, selectedSection);
                }
            } catch (Exception e) {
                Toast.makeText(PickupAuthorizationActivity.this,
                        "Error filtering students: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        });

        // Student selection listener
        etStudentName.setOnItemClickListener((parent, view, position, id) -> {
            try {
                SchoolDetails selectedStudent = (SchoolDetails) parent.getItemAtPosition(position);
                if (selectedStudent == null) {
                    Toast.makeText(PickupAuthorizationActivity.this,
                            "No student selected", Toast.LENGTH_SHORT).show();
                    return;
                } else {
                    String token = SharedService.getAuthToken(this);
                    Call<Student> call = apiService.getStudentById(Long.valueOf(selectedStudent.getId()), token);
                    call.enqueue(new Callback<Student>() {
                        @Override
                        public void onResponse(Call<Student> call, Response<Student> response) {
                            if (response.isSuccessful() && response.body() != null) {
                                student = response.body();
                                populateStudentDetails(student);
                                ArrayAdapter<String> contactAdapter = getStringArrayAdapter();
                                etParentContact.setAdapter(contactAdapter);
                            }
                        }

                        @NonNull
                        private ArrayAdapter<String> getStringArrayAdapter() {
                            String[] parentContacts = {
                                    "Father: " + (student != null && student.getFatherMobile() != null ? student.getFatherMobile() : ""),
                                    "Mother: " + (student != null && student.getMotherMobile() != null ? student.getMotherMobile() : ""),
                                    "Guardian: " + (student != null && student.getGuardianMobileNo() != null ? student.getGuardianMobileNo() : ""),
                                    "Mobile No: " + (student != null && student.getMobileNo() != null ? student.getMobileNo() : "")
                            };
                            ArrayAdapter<String> contactAdapter = new ArrayAdapter<>(PickupAuthorizationActivity.this, android.R.layout.simple_spinner_item, parentContacts);
                            contactAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                            return contactAdapter;
                        }

                        @Override
                        public void onFailure(Call<Student> call, Throwable t) {
                            Log.e(TAG, "API call failed", t);
                        }
                    });
                }
            } catch (Exception e) {
                Toast.makeText(PickupAuthorizationActivity.this,
                        "Error selecting student: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        });

        etParentContact.setOnItemClickListener((parent, view, position, id) -> {
            selectedContact = (String) parent.getItemAtPosition(position);
        });

        // Date picker listeners
        etValidFromDate.setOnClickListener(v -> showDatePickerDialog(etValidFromDate));
        etValidUntilDate.setOnClickListener(v -> showDatePickerDialog(etValidUntilDate));

        // Photo buttons
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndTakePhoto());
        btnSelectPhoto.setOnClickListener(v -> selectPhotoFromGallery());

        // Submit button
        btnSubmit.setOnClickListener(v -> submitAuthorization());

        // One-time checkbox
        cbOneTime.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                String today = dateFormat.format(Calendar.getInstance().getTime());
                etValidFromDate.setText(today);
                etValidUntilDate.setText(today);
            }
        });
    }

    private void selectPhotoFromGallery() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(galleryIntent, GALLERY_REQUEST_CODE);
    }

    private void filterStudentsByClass(String className) {
        progressBar.setVisibility(View.VISIBLE);
        List<SchoolDetails> filteredStudents = new ArrayList<>();

        try {
            if (schoolDetails != null && !schoolDetails.isEmpty()) {
                for (SchoolDetails school : schoolDetails) {
                    if (school != null && school.getClassName() != null) {
                        if (school.getClassName().equals(className))
                            filteredStudents.add(school);
                    }
                }
            }

            updateStudentAdapter(filteredStudents);

            if (filteredStudents.isEmpty()) {
                Toast.makeText(this, "No students found for class: " + className, Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error filtering students: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
            updateStudentAdapter(new ArrayList<>());
        } finally {
            progressBar.setVisibility(View.GONE);
        }
    }

    private void filterStudentsByClassAndSection(String className, String section) {
        progressBar.setVisibility(View.VISIBLE);
        List<SchoolDetails> filteredStudents = new ArrayList<>();

        try {
            if (schoolDetails != null && !schoolDetails.isEmpty()) {
                for (SchoolDetails school : schoolDetails) {
                    if (school != null && school.getClassName() != null && school.getSection() != null) {
                        if (school.getClassName().equalsIgnoreCase(className) &&
                                school.getSection().equalsIgnoreCase(section)) {
                            filteredStudents.add(school);
                        }
                    }
                }
            }

            updateStudentAdapter(filteredStudents);

            if (filteredStudents.isEmpty()) {
                Toast.makeText(this, "No students found for class: " + className + ", section: " + section, Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error filtering students: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
            updateStudentAdapter(new ArrayList<>());
        } finally {
            progressBar.setVisibility(View.GONE);
        }
    }

    private void updateStudentAdapter(List<SchoolDetails> studentList) {
        try {
            students = new ArrayList<>(studentList);

            // Create adapter using StudentAdapter (custom adapter)
            StudentAdapter adapter = new StudentAdapter(PickupAuthorizationActivity.this, students);
            etStudentName.setAdapter(adapter);

            // Clear student name when filter changes
            etStudentName.setText("");

        } catch (Exception e) {
            Toast.makeText(this, "Error updating student list: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void populateStudentDetails(Student student) {
        try {
            if (student != null) {
                etRollNumber.setText(student.getRollNo() != null ? student.getRollNo() : "");
                etClassTeacher.setText(student.getClassTeacher() != null ? student.getClassTeacher() : "");
                etFatherName.setText(student.getFatherName() != null ? student.getFatherName() : "");
                etMotherName.setText(student.getMotherName() != null ? student.getMotherName() : "");
                etGuardianName.setText(student.getLocalGuardianName() != null ? student.getLocalGuardianName() : "");

                // Set class and section (these should already be set, but just to be sure)
                acClassName.setText(student.getClassName() != null ? student.getClassName() : "");
                acSection.setText(student.getSection() != null ? student.getSection() : "");
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error populating student details: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void clearStudentDetails() {
        etRollNumber.setText("");
        etClassTeacher.setText("");
        etFatherName.setText("");
        etMotherName.setText("");
        etGuardianName.setText("");
        etParentContact.setText("");
    }

    private void showDatePickerDialog(TextInputEditText dateField) {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    dateField.setText(dateFormat.format(calendar.getTime()));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }


    private void checkCameraPermissionAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        } else {
            takePhoto();
        }
    }

    private void takePhoto() {
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (cameraIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(cameraIntent, CAMERA_REQUEST_CODE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_IMAGE_CAPTURE && data != null) {
                Bundle extras = data.getExtras();
                photoBitmap = (Bitmap) extras.get("data");
                ivPhoto.setImageBitmap(photoBitmap);
            } else if (requestCode == REQUEST_PICK_IMAGE && data != null) {
                Uri selectedImage = data.getData();
                try {
                    photoBitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), selectedImage);
                    ivPhoto.setImageBitmap(photoBitmap);
                } catch (IOException e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void submitAuthorization() {
        PickupAuthorization authorization = createAuthorizationFromInputs();

        progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);

        if (selectedPhotoBitmap != null) {
            submitWithPhoto(authorization);
        } else {
            submitWithoutPhoto(authorization);
        }
    }

    private PickupAuthorization createAuthorizationFromInputs() {
        PickupAuthorization authorization = new PickupAuthorization();

        // Student details (from TextViews)
        authorization.setStudentId(student.getId());
        authorization.setStudentName(student.getStudentName());
        authorization.setRollNumber(student.getRollNo().toString());
        authorization.setClassName(student.getClassName().toString());
        authorization.setSection(student.getSection().toString());
        authorization.setClassTeacher(student.getClassTeacher().toString());
        authorization.setSchoolId(homeUser.getSchoolId());
        authorization.setSession(homeUser.getSession());

        authorization.setFatherName(student.getFatherName().toString());
        authorization.setMotherName(student.getMotherName().toString());
        authorization.setGuardianName(student.getLocalGuardianName().toString());

        // Get selected parent contact from spinner
        authorization.setParentContactNumber(selectedContact);

        // Authorized person details
        authorization.setAuthorizedPersonName(etAuthorizedPersonName.getText().toString().trim());
        authorization.setRelationship(etRelationship.getText().toString().trim());
        authorization.setContactNumber(etContactNumber.getText().toString().trim());
        authorization.setIdProofType(spinnerIdProofType.getSelectedItem().toString());
        authorization.setIdProofNumber(etIdProofNumber.getText().toString().trim());


        // Authorization validity
        authorization.setIsOneTime(cbOneTime.isChecked());
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            authorization.setValidFrom(sdf.parse(etValidFromDate.getText().toString()));
            authorization.setValidUntil(sdf.parse(etValidUntilDate.getText().toString()));
        } catch (Exception e) {
            Log.e(TAG, "Error parsing dates", e);
        }

        // School and session info
        authorization.setSchoolId(homeUser.getSchoolId());
        authorization.setSession(homeUser.getSession());
        authorization.setCreatedBy("Parent"); // You can modify this based on user type

        return authorization;
    }

    private void submitWithPhoto(PickupAuthorization authorization) {
        try {
            Gson gson = new Gson();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            selectedPhotoBitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
            byte[] imageBytes = baos.toByteArray();
            authorization.setPhoto(imageBytes);
            String token = SharedService.getAuthToken(this);
            Call<PickupAuthorization> call = apiService.createAuthorization(token, authorization);
            call.enqueue(new Callback<PickupAuthorization>() {
                @Override
                public void onResponse(Call<PickupAuthorization> call, Response<PickupAuthorization> response) {
                    handleSubmissionResponse(response);
                }

                @Override
                public void onFailure(Call<PickupAuthorization> call, Throwable t) {
                    handleSubmissionFailure(t);
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error creating multipart request", e);
            handleSubmissionFailure(e);
        }
    }

    private void submitWithoutPhoto(PickupAuthorization authorization) {
        String token = SharedService.getAuthToken(this);
        Call<PickupAuthorization> call = apiService.createAuthorization(token, authorization);
        call.enqueue(new Callback<PickupAuthorization>() {
            @Override
            public void onResponse(Call<PickupAuthorization> call, Response<PickupAuthorization> response) {
                handleSubmissionResponse(response);
            }

            @Override
            public void onFailure(Call<PickupAuthorization> call, Throwable t) {
                handleSubmissionFailure(t);
            }
        });
    }

    private void handleSubmissionResponse(Response<PickupAuthorization> response) {
        progressBar.setVisibility(View.GONE);
        btnSubmit.setEnabled(true);
        if (response.isSuccessful() && response.body() != null) {
            Toast.makeText(this, "Authorization created successfully!", Toast.LENGTH_SHORT).show();
            resetForm();
        } else {
            Toast.makeText(this, "Failed to create authorization: " + response.message(),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void handleSubmissionFailure(Throwable t) {
        progressBar.setVisibility(View.GONE);
        btnSubmit.setEnabled(true);
        Toast.makeText(this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
        Log.e(TAG, "API call failed", t);
    }

    private void resetForm() {
        try {
            // Clear all fields
            etStudentName.setText("");
            acClassName.setText("");
            acSection.setText("");
            etRollNumber.setText("");
            etClassTeacher.setText("");
            etFatherName.setText("");
            etMotherName.setText("");
            etGuardianName.setText("");
            etParentContact.setText("");
            etAuthorizedPersonName.setText("");
            etRelationship.setText("");
            etContactNumber.setText("");
            etIdProofNumber.setText("");
            etValidFromDate.setText("");
            etValidUntilDate.setText("");
            cbOneTime.setChecked(false);
            ivPhoto.setImageResource(R.drawable.ic_camera_placeholder);
            photoBitmap = null;

            // Reset section dropdown
            acSection.setAdapter(null);
            acSection.setEnabled(false);

            // Clear students list
            students.clear();
            updateStudentAdapter(new ArrayList<>());

        } catch (Exception e) {
            Toast.makeText(this, "Error resetting form: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }
}
