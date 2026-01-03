package com.scholiq.activity.common.gallary.view;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.scholiq.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class FullscreenImageActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_BYTES = "image_bytes";
    private ImageView imageView;
    private ScaleGestureDetector scaleGestureDetector;
    private float scaleFactor = 1.0f;
    private Matrix matrix = new Matrix();
    private byte[] imageBytes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fullscreen_image);

        imageView = findViewById(R.id.fullscreen_image);
        ImageView closeButton = findViewById(R.id.close_button);
        ImageView shareButton = findViewById(R.id.share_button);

        imageBytes = getIntent().getByteArrayExtra(EXTRA_IMAGE_BYTES);
        if (imageBytes != null) {
            try {
                Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
                imageView.setImageBitmap(bitmap);
            } catch (OutOfMemoryError e) {
                Toast.makeText(this, "Image is too large to display", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        }

        // Initialize ScaleGestureDetector
        scaleGestureDetector = new ScaleGestureDetector(this, new ScaleListener());

        // Set click listeners
        closeButton.setOnClickListener(v -> finish());
        shareButton.setOnClickListener(v -> shareImage());
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Let the ScaleGestureDetector inspect all events
        scaleGestureDetector.onTouchEvent(event);
        return true;
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            scaleFactor *= detector.getScaleFactor();

            // Don't let the image get too small or too large
            scaleFactor = Math.max(0.1f, Math.min(scaleFactor, 10.0f));

            imageView.setScaleX(scaleFactor);
            imageView.setScaleY(scaleFactor);
            return true;
        }
    }

    private void shareImage() {
        if (imageBytes != null) {
            try {
                // Create a file in the cache directory
                File cachePath = new File(getCacheDir(), "images");
                cachePath.mkdirs();
                File imageFile = new File(cachePath, "shared_image.jpg");

                FileOutputStream stream = new FileOutputStream(imageFile);
                stream.write(imageBytes);
                stream.close();

                Uri imageUri = FileProvider.getUriForFile(this,
                        "com.scholiq.fileprovider",
                        imageFile);

                // Create sharing intent
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("image/*");
                shareIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                // Start sharing activity
                startActivity(Intent.createChooser(shareIntent, "Share Image"));
            } catch (IOException e) {
                Toast.makeText(this, "Error sharing image", Toast.LENGTH_SHORT).show();
            }
        }
    }
}