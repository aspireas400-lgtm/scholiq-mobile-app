package com.scholiq.activity.common.pickuptransport.create;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Student;
import com.scholiq.dto.transport.PickupAuthorization;
import com.scholiq.utils.SharedService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class PickUpDropActivity extends AppCompatActivity {
    private static final String TAG = "PickupAuthorization";
    private static final int CAMERA_REQUEST_CODE = 100;
    private static final int GALLERY_REQUEST_CODE = 101;
    private static final int CAMERA_PERMISSION_CODE = 102;

    private ApiService apiService;

    // UI Components - Updated to match XML layout
    private TextView tvStudentName, tvRollNumber, tvClassName, tvSection, tvClassTeacher;
    private TextView tvFatherName, tvMotherName, tvGuardianName;
    private Spinner spinnerParentContact;
    private TextInputEditText etAuthorizedPersonName, etContactNumber, etIdProofNumber;
    private TextInputEditText etValidFromDate, etValidUntilDate;
    private AutoCompleteTextView etRelationship;
    private Spinner spinnerIdProofType;
    private CheckBox cbOneTime;
    private ImageView ivPhoto;
    private Button btnTakePhoto, btnSelectPhoto, btnSubmit;
    private RecyclerView recyclerViewAuthorizations;
    private ProgressBar progressBar;

    private Bitmap selectedPhotoBitmap;

    HomeUser homeUser;
    Student student;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pick_up_drop);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
        loadFromStudentApi();
        initializeViews();
        setupSpinners();
        setupClickListeners();
    }

    private void loadFromStudentApi() {
        // Load student data from API (replace with actual API call)
        String token = SharedService.getAuthToken(this);
        Call<Student> call = apiService.getStudentById( homeUser.getTableId(),token);
        call.enqueue(new Callback<Student>() {
            @Override
            public void onResponse(Call<Student> call, Response<Student> response) {
                if (response.isSuccessful() && response.body() != null) {
                    student = response.body();
                    tvStudentName.setText(student.getStudentName());
                    tvClassName.setText(student.getClassName());
                    tvSection.setText(student.getSection());
                    tvRollNumber.setText(student.getRollNo());
                    tvClassTeacher.setText(student.getClassTeacher());

                    tvFatherName.setText(student.getFatherName());
                    tvMotherName.setText(student.getMotherName());
                    tvGuardianName.setText(student.getLocalGuardianName());

                    ArrayAdapter<String> contactAdapter = getStringArrayAdapter();
                    spinnerParentContact.setAdapter(contactAdapter);

                } else {
                    Log.e(TAG, "Failed to load student details: " + response.message());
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
                ArrayAdapter<String> contactAdapter = new ArrayAdapter<>(PickUpDropActivity.this, android.R.layout.simple_spinner_item, parentContacts);
                contactAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                return contactAdapter;
            }

            @Override
            public void onFailure(Call<Student> call, Throwable t) {
                Log.e(TAG, "API call failed", t);
            }
        });
    }

    private void initializeViews() {
        // Student details (TextViews - read-only)
        tvStudentName = findViewById(R.id.tvStudentName);
        tvRollNumber = findViewById(R.id.tvRollNumber);
        tvClassName = findViewById(R.id.tvClassName);
        tvSection = findViewById(R.id.tvSection);
        tvClassTeacher = findViewById(R.id.tvClassTeacher);

        // Parent details (TextViews - read-only)
        tvFatherName = findViewById(R.id.tvFatherName);
        tvMotherName = findViewById(R.id.tvMotherName);
        tvGuardianName = findViewById(R.id.tvGuardianName);
        spinnerParentContact = findViewById(R.id.spinnerParentContact);

        // Authorized person details
        etAuthorizedPersonName = findViewById(R.id.etAuthorizedPersonName);
        etRelationship = findViewById(R.id.etRelationship);
        etContactNumber = findViewById(R.id.etContactNumber);
        etIdProofNumber = findViewById(R.id.etIdProofNumber);
        spinnerIdProofType = findViewById(R.id.spinnerIdProofType);

        // Authorization validity
        cbOneTime = findViewById(R.id.cbOneTime);
        etValidFromDate = findViewById(R.id.etValidFromDate);
        etValidUntilDate = findViewById(R.id.etValidUntilDate);

        // Photo and buttons
        ivPhoto = findViewById(R.id.ivPhoto);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnSelectPhoto = findViewById(R.id.btnSelectPhoto);
        btnSubmit = findViewById(R.id.btnSubmit);

        // RecyclerView and ProgressBar
        recyclerViewAuthorizations = findViewById(R.id.recyclerViewAuthorizations);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupSpinners() {
        // Setup ID Proof Type Spinner
        String[] idProofTypes = {"Aadhar Card", "PAN Card", "Voter ID", "Driving License", "Passport"};
        ArrayAdapter<String> idProofAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, idProofTypes);
        idProofAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerIdProofType.setAdapter(idProofAdapter);

        // Setup Parent Contact Spinner (you should populate this with actual contact numbers)

        // Setup Relationship AutoCompleteTextView
        String[] relationships = {"Guardian", "Uncle", "Aunt", "Grandfather", "Grandmother", "Brother", "Sister", "Driver","Maid","Staff"};
        ArrayAdapter<String> relationshipAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, relationships);
        etRelationship.setAdapter(relationshipAdapter);
    }

    private void setupClickListeners() {
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndTakePhoto());
        btnSelectPhoto.setOnClickListener(v -> selectPhotoFromGallery());
        btnSubmit.setOnClickListener(v -> submitAuthorization());

        etValidFromDate.setOnClickListener(v -> showDatePicker(etValidFromDate));
        etValidUntilDate.setOnClickListener(v -> showDatePicker(etValidUntilDate));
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

    private void selectPhotoFromGallery() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(galleryIntent, GALLERY_REQUEST_CODE);
    }

    private void showDatePicker(TextInputEditText editText) {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(year, month, dayOfMonth);
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    editText.setText(sdf.format(calendar.getTime()));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void submitAuthorization() {
        if (!validateInputs()) {
            return;
        }

        PickupAuthorization authorization = createAuthorizationFromInputs();

        progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);

        if (selectedPhotoBitmap != null) {
            submitWithPhoto(authorization);
        } else {
            submitWithoutPhoto(authorization);
        }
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

    private boolean validateInputs() {
        if (TextUtils.isEmpty(etAuthorizedPersonName.getText().toString().trim())) {
            etAuthorizedPersonName.setError("Authorized person name is required");
            etAuthorizedPersonName.requestFocus();
            return false;
        }

        if (TextUtils.isEmpty(etRelationship.getText().toString().trim())) {
            etRelationship.setError("Relationship is required");
            etRelationship.requestFocus();
            return false;
        }

        if (TextUtils.isEmpty(etContactNumber.getText().toString().trim())) {
            etContactNumber.setError("Contact number is required");
            etContactNumber.requestFocus();
            return false;
        }

        if (TextUtils.isEmpty(etValidFromDate.getText().toString().trim())) {
            etValidFromDate.setError("Valid from date is required");
            etValidFromDate.requestFocus();
            return false;
        }

        if (TextUtils.isEmpty(etValidUntilDate.getText().toString().trim())) {
            etValidUntilDate.setError("Valid until date is required");
            etValidUntilDate.requestFocus();
            return false;
        }

        // Validate contact number format
        String contactNumber = etContactNumber.getText().toString().trim();
        if (contactNumber.length() < 10) {
            etContactNumber.setError("Please enter a valid contact number");
            etContactNumber.requestFocus();
            return false;
        }

        return true;
    }

    private PickupAuthorization createAuthorizationFromInputs() {
        PickupAuthorization authorization = new PickupAuthorization();

        // Student details (from TextViews)
        authorization.setStudentId(student.getId());
        authorization.setStudentName(tvStudentName.getText().toString());
        authorization.setRollNumber(tvRollNumber.getText().toString());
        authorization.setClassName(tvClassName.getText().toString());
        authorization.setSection(tvSection.getText().toString());
        authorization.setClassTeacher(tvClassTeacher.getText().toString());
        authorization.setSchoolId(homeUser.getSchoolId());
        authorization.setSession(homeUser.getSession());

        authorization.setFatherName(tvFatherName.getText().toString());
        authorization.setMotherName(tvMotherName.getText().toString());
        authorization.setGuardianName(tvGuardianName.getText().toString());

        // Get selected parent contact from spinner
        String selectedContact = spinnerParentContact.getSelectedItem().toString();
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
            clearForm();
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

    private void clearForm() {
        // Clear only editable fields
        etAuthorizedPersonName.setText("");
        etRelationship.setText("");
        etContactNumber.setText("");
        etIdProofNumber.setText("");
        etValidFromDate.setText("");
        etValidUntilDate.setText("");
        cbOneTime.setChecked(false);
        ivPhoto.setImageResource(R.drawable.ic_camera_placeholder);
        selectedPhotoBitmap = null;
        spinnerIdProofType.setSelection(0);
        spinnerParentContact.setSelection(0);
    }

    private void onAuthorizationItemClick(PickupAuthorization authorization) {
        // Handle item click - you can implement edit/view functionality here
        Toast.makeText(this, "Clicked: " + authorization.getAuthorizedPersonName(),
                Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == CAMERA_REQUEST_CODE) {
                Bundle extras = data.getExtras();
                if (extras != null) {
                    selectedPhotoBitmap = (Bitmap) extras.get("data");
                    ivPhoto.setImageBitmap(selectedPhotoBitmap);
                }
            } else if (requestCode == GALLERY_REQUEST_CODE) {
                Uri selectedImageUri = data.getData();
                try {
                    selectedPhotoBitmap = MediaStore.Images.Media.getBitmap(
                            getContentResolver(), selectedImageUri);
                    ivPhoto.setImageBitmap(selectedPhotoBitmap);
                } catch (IOException e) {
                    Log.e(TAG, "Error loading image from gallery", e);
                }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                takePhoto();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}