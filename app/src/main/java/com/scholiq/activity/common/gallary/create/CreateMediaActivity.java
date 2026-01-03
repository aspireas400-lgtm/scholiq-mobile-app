package com.scholiq.activity.common.gallary.create;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.Gallery;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class CreateMediaActivity extends AppCompatActivity {
    private static final int PICK_FILE_REQUEST = 1;
    private static final int PICK_IMAGE_REQUEST = 2;

    private Spinner spinnerType;
    private EditText editTextTitle, editTextVideoUrl, editTextDescription;
    private Button btnUploadImage, btnAddGallery, btnCancel, btnRemoveFile;
    private TextView fileNameTextView;
    private LinearLayout fileItemLayout;

    private byte[] imageBytes; // To store image bytes
    private byte[] documentBytes; // To store document bytes
    private Uri selectedFileUri;

    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_media);

        // Initialize UI components
        spinnerType = findViewById(R.id.spinnerType);
        editTextTitle = findViewById(R.id.editTextTitle);
        editTextVideoUrl = findViewById(R.id.editTextVideoUrl);
        editTextDescription = findViewById(R.id.editTextDescription);
        btnUploadImage = findViewById(R.id.btnUploadImage);
        btnAddGallery = findViewById(R.id.btnAddGallery);
        btnCancel = findViewById(R.id.btnCancel);
        fileNameTextView = findViewById(R.id.file_name);
        fileItemLayout = findViewById(R.id.file_item_layout);
        fileItemLayout.setVisibility(View.GONE);
        btnRemoveFile=findViewById(R.id.btn_remove_file);

        // Spinner selection listener
        spinnerType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View view, int position, long id) {
                String selectedType = parentView.getItemAtPosition(position).toString();
                updateViewForType(selectedType);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parentView) {
                // Do nothing
            }
        });
        // Button click listeners
        btnUploadImage.setOnClickListener(v -> uploadImage());
        btnAddGallery.setOnClickListener(v -> addGallery());
        btnCancel.setOnClickListener(v -> finish());
        // Remove file button logic
        btnRemoveFile.setOnClickListener(v -> removeSelectedFile());
    }
    /**
     * Remove the selected file and reset UI.
     */
    private void removeSelectedFile() {
        imageBytes = null;
        selectedFileUri = null;
        fileNameTextView.setText("");
        fileItemLayout.setVisibility(View.GONE);
        Toast.makeText(this, "File removed successfully", Toast.LENGTH_SHORT).show();
    }
    /**
     * Update UI visibility based on the selected type (Image/Video).
     */
    private void updateViewForType(String type) {
        if ("Image".equals(type)) {
            btnUploadImage.setVisibility(View.VISIBLE);
            editTextVideoUrl.setVisibility(View.GONE);
        } else if ("Video".equals(type)) {
            btnUploadImage.setVisibility(View.GONE);
            editTextVideoUrl.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Launch image picker for selecting an image.
     */
    private void uploadImage() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    /**
     * Add gallery entry using API.
     */
    private void addGallery() {
        String title = editTextTitle.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();
        String videoUrl = editTextVideoUrl.getText().toString().trim();

        // Validate fields
        if (title.isEmpty() || description.isEmpty() || (imageBytes == null && videoUrl.isEmpty())) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prepare API client
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);

        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);

        if (token == null) {
            Toast.makeText(this, "Authentication token is missing", Toast.LENGTH_SHORT).show();
            return;
        }

        // Prepare gallery object
        Gallery gallery = new Gallery();
        gallery.setTitle(title);
        gallery.setDescription(description);
        gallery.setType(spinnerType.getSelectedItem().toString());
        gallery.setSchoolId(homeUser.getSchoolId());
        gallery.setSession(homeUser.getSession());

        if ("Video".equals(spinnerType.getSelectedItem().toString())) {
            gallery.setVideoURL(videoUrl);
        } else {
            gallery.setImages(imageBytes);
        }

        // Make API call
        apiService.addGallery(gallery, token).enqueue(new Callback<Gallery>() {
            @Override
            public void onResponse(Call<Gallery> call, Response<Gallery> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(CreateMediaActivity.this, "Gallery added successfully", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(CreateMediaActivity.this, "Failed to add gallery", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Gallery> call, Throwable t) {
                Toast.makeText(CreateMediaActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Handle file/image selection result.
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            selectedFileUri = data.getData();
            if (requestCode == PICK_IMAGE_REQUEST && selectedFileUri != null) {
                long fileSize = getFileSize(selectedFileUri);

                if (fileSize > 2 * 1024 * 1024) {  // 2 MB limit
                    Toast.makeText(this, "The file size exceeds the 2 MB limit", Toast.LENGTH_SHORT).show();
                    return;  // Stop processing if the file is too large
                }
                fileNameTextView.setText(getFileName(selectedFileUri));
                try (InputStream inputStream = getContentResolver().openInputStream(selectedFileUri);
                     ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {

                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        byteArrayOutputStream.write(buffer, 0, bytesRead);
                    }
                    imageBytes = byteArrayOutputStream.toByteArray();
                    fileItemLayout.setVisibility(View.VISIBLE);

                    Toast.makeText(this, "Image selected successfully", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Failed to process image", Toast.LENGTH_SHORT).show();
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
    /**
     * Get file name from URI.
     */
    private String getFileName(Uri uri) {
        String fileName = uri.getLastPathSegment();
        if (fileName != null) {
            int lastSlashIndex = fileName.lastIndexOf('/');
            return lastSlashIndex != -1 ? fileName.substring(lastSlashIndex + 1) : fileName;
        }
        return "Unknown";
    }
}
