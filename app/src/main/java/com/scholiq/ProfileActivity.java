package com.scholiq;

import static com.scholiq.utils.SharedService.getAuthToken;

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
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.util.Optional;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ProfileActivity extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 1;

    private ImageView ivAvatar;
    private EditText etEmail, etPhone;
    private TextView etPassword;
    private TextView etId, etName, etSessionYear, etRole;
    private Button btnUpdate;
    private ApiService apiService;
    private HomeUser homeUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_profile); // Update to your activity layout
        initializeViews();
        loadUserDetails();
        setUpdateButtonClickListener();
        //  setUploadAvatarClickListener();
    }

   private void initializeViews() {
       try {
           etId = findViewById(R.id.et_id);
           etName = findViewById(R.id.et_name);
           etEmail = findViewById(R.id.et_email);
           etPhone = findViewById(R.id.et_phone);
           etRole = findViewById(R.id.et_role);
           etPassword = findViewById(R.id.et_password);
           etSessionYear = findViewById(R.id.et_sessionYear);
           btnUpdate = findViewById(R.id.btn_update);
           ivAvatar = findViewById(R.id.iv_avatar);
       } catch (Exception e) {
           e.printStackTrace();
           Toast.makeText(this, "Error initializing views", Toast.LENGTH_SHORT).show();
       }
   }

    private void loadUserDetails() {
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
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

    private void setUpdateButtonClickListener() {
        btnUpdate.setOnClickListener(v -> updateUser());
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
        createApiService().updateUserDetails(homeUser.getId(), homeUser, getAuthToken(this))
                .enqueue(new Callback<HomeUser>() {
                    @Override
                    public void onResponse(Call<HomeUser> call, Response<HomeUser> response) {
                        SharedService.saveUserDetailsToSharedPreferences(ProfileActivity.this, homeUser);
                        showToast(response.isSuccessful() ? "User updated successfully" : "Failed to update user");
                    }

                    @Override
                    public void onFailure(Call<HomeUser> call, Throwable t) {
                        showToast("Error: " + t.getMessage());
                    }
                });
    }

    private ApiService createApiService() {
        Retrofit retrofit = RetrofitClient.getClient();
        return retrofit.create(ApiService.class);
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

/*    private void setUploadAvatarClickListener() {
        btnUploadAvatar.setOnClickListener(v -> openImageChooser());
    }*/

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
