package com.scholiq.activity.common.gallary.view;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.Gallery;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ImageViewHolder> {

    private final Context context;
    private final List<Gallery> galleryList;

    public ImageAdapter(Context context, List<Gallery> galleryList) {
        this.context = context;
        this.galleryList = galleryList;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_image, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        try {
            Gallery gallery = galleryList.get(position);

            byte[] imageBytes = gallery.getImages();
            if (imageBytes != null && imageBytes.length > 0) {
                //Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);

                Bitmap bitmap = decodeSampledBitmapFromBytes(imageBytes, 500, 500);
                holder.imageView.setImageBitmap(bitmap);
                holder.imageView.setOnClickListener(v -> openImage(gallery));
            } else {
                holder.imageView.setImageResource(R.drawable.image_placeholder);
            }

            holder.titleText.setText(gallery.getTitle());
            holder.descriptionText.setText(gallery.getDescription());
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", context.getResources().getConfiguration().locale);
            holder.dateText.setText(dateFormat.format(gallery.getCreatedDate()));

            holder.downloadIcon.setOnClickListener(v -> downloadImage(gallery));
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Error loading image", Toast.LENGTH_SHORT).show();
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;

            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    // Helper method to decode bitmap with sampling
    private static Bitmap decodeSampledBitmapFromBytes(byte[] imageBytes, int reqWidth, int reqHeight) {
        // First decode with inJustDecodeBounds=true to check dimensions
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length, options);

        // Calculate inSampleSize
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);

        // Decode bitmap with inSampleSize set
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length, options);
    }

    // Helper method to compress bitmap
    private byte[] compressBitmap(Bitmap bitmap, int quality) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream);
        return stream.toByteArray();
    }

    private void openImage(Gallery gallery) {
        byte[] imageBytes = gallery.getImages();
        if (imageBytes != null && imageBytes.length > 0) {
            try {
                // Create a directory inside cache for our images
                Bitmap bitmap = decodeSampledBitmapFromBytes(imageBytes, 2048, 2048);
                byte[] compressedImageBytes = compressBitmap(bitmap, 80);

                // First try to open with external app
                File imagesDir = new File(context.getCacheDir(), "images");
                if (!imagesDir.exists()) {
                    imagesDir.mkdirs();
                }

                String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
                String sanitizedTitle = gallery.getTitle().replaceAll("[^a-zA-Z0-9]", "_");
                File tempFile = new File(imagesDir, sanitizedTitle + "_" + timeStamp + ".jpg");

                try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                    fos.write(compressedImageBytes);
                    fos.flush();
                }

                Uri imageUri = FileProvider.getUriForFile(context, "com.scholiq.fileprovider", tempFile);
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(imageUri, "image/*");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                PackageManager packageManager = context.getPackageManager();
                List<ResolveInfo> activities = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);

                if (activities.size() > 0) {
                    for (ResolveInfo resolveInfo : activities) {
                        context.grantUriPermission(
                                resolveInfo.activityInfo.packageName,
                                imageUri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    }
                    context.startActivity(Intent.createChooser(intent, "View Image"));
                } else {
                    Intent fullscreenIntent = new Intent(context, FullscreenImageActivity.class);
                    fullscreenIntent.putExtra(FullscreenImageActivity.EXTRA_IMAGE_BYTES, compressedImageBytes);
                    context.startActivity(fullscreenIntent);
                }

                // Clean up bitmap to free memory
                bitmap.recycle();
            } catch (IOException e) {
                e.printStackTrace();
                showToast("Error opening image");
            } catch (OutOfMemoryError e) {
                e.printStackTrace();
                showToast("Image is too large to display");
            }
        } else {
            showToast("No image data available");
        }
    }

    @Override
    public int getItemCount() {
        return galleryList.size();
    }

    private void downloadImage(Gallery gallery) {
        byte[] imageBytes = gallery.getImages();
        if (imageBytes != null && imageBytes.length > 0) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);

            // Get the public Downloads directory
            File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);

            // Create a unique filename using timestamp to avoid overwrites
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String fileName = gallery.getTitle() + "_" + timeStamp + ".jpg";
            File imageFile = new File(downloadsDir, fileName);

            try (FileOutputStream fos = new FileOutputStream(imageFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);

                // Notify the system about the new file so it appears immediately in Downloads
                MediaScannerConnection.scanFile(context,
                        new String[]{imageFile.getAbsolutePath()},
                        new String[]{"image/jpeg"},
                        null);

                showToast("Image saved to Downloads: " + fileName);
            } catch (IOException e) {
                e.printStackTrace();
                showToast("Failed to save image");
            }
        } else {
            showToast("No image data available");
        }
    }
/*
    private void downloadImage(Gallery gallery) {
        byte[] imageBytes = gallery.getImages();
        if (imageBytes != null && imageBytes.length > 0) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
            File rootDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "schoolerp");
            if (!rootDir.exists()) {
                if (rootDir.mkdirs()) {
                    Log.d("Directory", "Directory created at: " + rootDir.getAbsolutePath());
                } else {
                    Log.e("Directory", "Failed to create directory at: " + rootDir.getAbsolutePath());
                    showToast("Failed to create directory");
                    return; // Exit if directory creation fails
                }
            }
            File imageFile = new File(rootDir, gallery.getTitle() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(imageFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
                showToast("Image saved: " + imageFile.getAbsolutePath());
            } catch (IOException e) {
                e.printStackTrace();
                showToast("Failed to save image");
            }
        } else {
            showToast("No image data available");
        }
    }
*/

    private void showToast(final String message) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        } else {
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    public static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView, downloadIcon, shareIcon;
        TextView titleText, descriptionText, dateText;

        public ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.imageView);
            titleText = itemView.findViewById(R.id.titleText);
            descriptionText = itemView.findViewById(R.id.descriptionText);
            dateText = itemView.findViewById(R.id.dateText);
            downloadIcon = itemView.findViewById(R.id.downloadIcon);
            //  shareIcon = itemView.findViewById(R.id.shareIcon);
        }
    }
}
