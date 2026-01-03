package com.scholiq.activity.student.profile;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Student;
import com.scholiq.utils.SharedService;

import java.util.Optional;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class StudentProfileActivity extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 1;
    private EditText etId, etName, etEmail, etPhone, etRole, etPassword, etSessionYear;
    private EditText etClassName, etSection, etRoll, etAdmissionNo;
    private EditText etMotherName, etMotherMobile, etMotherEmail;
    private EditText etFatherName, etFatherMobile, etFatherEmail, etAddress;
    private EditText etTeacherName;
    private ImageView ivAvatar, ivMotherAvatar, ivFatherAvatar;
    private ApiService apiService;
    private HomeUser homeUser;
    private Student student;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_profile);
        initializeViews();
        loadUserDetails();
    }

    private void initializeViews() {
        etId = findViewById(R.id.et_id);
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etPhone = findViewById(R.id.et_phone);
        etRole = findViewById(R.id.et_role);
        etPassword = findViewById(R.id.et_password);
        etSessionYear = findViewById(R.id.et_sessionYear);
        etClassName = findViewById(R.id.et_className);
        etSection = findViewById(R.id.et_section);
        etRoll = findViewById(R.id.et_roll);
        etAdmissionNo = findViewById(R.id.et_admissionNo);
        etMotherName = findViewById(R.id.et_mother_name);
        etMotherMobile = findViewById(R.id.et_mother_mobile);
        etMotherEmail = findViewById(R.id.et_mother_email);
        etFatherName = findViewById(R.id.et_father_name);
        etFatherMobile = findViewById(R.id.et_father_mobile);
        etFatherEmail = findViewById(R.id.et_father_email);
        etAddress = findViewById(R.id.et_address);
        etTeacherName = findViewById(R.id.et_teacher_name);

        // Initialize ImageViews for avatars
        ivAvatar = findViewById(R.id.iv_avatar);
        ivMotherAvatar = findViewById(R.id.iv_mother_avatar);
        ivFatherAvatar = findViewById(R.id.iv_father_avatar);
    }

    private void loadUserDetails() {
        apiService=RetrofitClient.getClient().create(ApiService.class);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<Student> call = apiService.getStudentById(homeUser.getTableId(), token);
        call.enqueue(new Callback<Student>() {
            @Override
            public void onResponse(Call<Student> call, Response<Student> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Handle the successful response
                    student = response.body();
                    if (student != null) {
                        etClassName.setText(student.getClassName());
                        etSection.setText(student.getSection());
                        etRoll.setText(student.getRollNo());
                        etAdmissionNo.setText(student.getAdmissionNo());
                        etMotherName.setText(student.getMotherName());
                        etMotherMobile.setText(student.getMotherMobile());
                        etMotherEmail.setText(student.getMotherEmail());
                        etFatherName.setText(student.getFatherName());
                        etFatherMobile.setText(student.getFatherMobile());
                        etFatherEmail.setText(student.getFatherEmail());
                        etAddress.setText(student.getAddress() + "," + student.getCity() + "," + student.getDistrict() + "," + student.getState() + "," + student.getPinCode());
                        etTeacherName.setText(student.getClassTeacher());
                        byte[] imageFatherPhoto = student.getFatherPhoto();
                        byte[] imageMotherPhoto = student.getMotherPhoto();
                        if (imageMotherPhoto != null && imageMotherPhoto.length > 0) {
                            Bitmap bitmap = BitmapFactory.decodeByteArray(imageMotherPhoto, 0, imageMotherPhoto.length);
                            ivMotherAvatar.setImageBitmap(bitmap);
                        } else {
                            // Generate initials
                            String initials = getInitials(student.getMotherName());
                            ivMotherAvatar.setImageDrawable(createTextDrawable(initials));
                        }
                        if (imageFatherPhoto != null && imageFatherPhoto.length > 0) {
                            Bitmap bitmap = BitmapFactory.decodeByteArray(imageFatherPhoto, 0, imageFatherPhoto.length);
                            ivFatherAvatar.setImageBitmap(bitmap);
                        } else {
                            // Generate initials
                            String initials = getInitials(student.getFatherName());
                            ivFatherAvatar.setImageDrawable(createTextDrawable(initials));
                        }
                    }
                } else {
                    // Handle unsuccessful response or no data
                    Toast.makeText(StudentProfileActivity.this, "Student not found", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Student> call, Throwable t) {
                // Handle failure (e.g., no internet connection)
                Toast.makeText(StudentProfileActivity.this, "Failed to load student data", Toast.LENGTH_SHORT).show();
            }
        });
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Optional.ofNullable(homeUser).ifPresent(this::bindDataToViews);
        }
    }

    private void bindDataToViews(HomeUser homeUser) {
        etId.setText(String.valueOf(homeUser.getId()));
        etName.setText(homeUser.getName());
        etEmail.setText(homeUser.getEmail());
        etPhone.setText(homeUser.getPhone());
        etRole.setText(homeUser.getRole());
        etPassword.setText(homeUser.getPassword());
        etSessionYear.setText(homeUser.getSession());
        byte[] imageBytes = homeUser.getImage();
        if (imageBytes != null && imageBytes.length > 0) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
            ivAvatar.setImageBitmap(bitmap);
        } else {
            // Generate initials
            String initials = getInitials(homeUser.getName());
            ivAvatar.setImageDrawable(createTextDrawable(initials));
        }


    }

    private String getInitials(String name) {
        if (name == null || name.isEmpty()) {
            return "?"; // Default for no name
        }
        String[] words = name.split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                initials.append(word.charAt(0));
            }
        }
        return initials.toString().toUpperCase();
    }

    /**
     * Creates a TextDrawable with initials.
     */
    private Drawable createTextDrawable(String text) {
        int backgroundColor = Color.RED; // Change to a dynamic color if needed
        Paint paint = new Paint();
        paint.setColor(Color.WHITE); // Text color
        paint.setTextSize(40); // Text size
        paint.setFakeBoldText(true); // Bold text
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setAntiAlias(true);

        Bitmap bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888); // Size of drawable
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(backgroundColor); // Background color

        // Draw the text in the center
        int xPos = canvas.getWidth() / 2;
        int yPos = (int) ((canvas.getHeight() / 2) - ((paint.descent() + paint.ascent()) / 2));
        canvas.drawText(text, xPos, yPos, paint);

        return new BitmapDrawable(getResources(), bitmap);
    }

    private void updateUser() {
        if (homeUser == null) return;

        // Update HomeUser object with new values
        homeUser.setName(etName.getText().toString());
        homeUser.setEmail(etEmail.getText().toString());
        homeUser.setPhone(etPhone.getText().toString());
        homeUser.setRole(etRole.getText().toString());
        homeUser.setPassword(etPassword.getText().toString());
        homeUser.setSession(etSessionYear.getText().toString());
        homeUser.setCreationDateTime(null); // Clear the creation date if not needed

        // Initialize Retrofit and make API call
      /*  createApiService().updateUserDetails(homeUser.getId(), homeUser, getAuthToken(this))
                .enqueue(new Callback<HomeUser>() {
                    @Override
                    public void onResponse(Call<HomeUser> call, Response<HomeUser> response) {
                        SharedService.saveUserDetailsToSharedPreferences(StudentProfileActivity.this, homeUser);
                        showToast(response.isSuccessful() ? "User updated successfully" : "Failed to update user");
                    }

                    @Override
                    public void onFailure(Call<HomeUser> call, Throwable t) {
                        showToast("Error: " + t.getMessage());
                    }
                });*/
    }

    private ApiService createApiService() {
        Retrofit retrofit = RetrofitClient.getClient();
        return retrofit.create(ApiService.class);
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void openImageChooser() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri imageUri = data.getData();
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                ivAvatar.setImageBitmap(bitmap);
                //    uploadAvatarToServer(bitmap);
            } catch (Exception e) {
                showToast("Failed to load image");
            }
        }
    }
}
