package com.scholiq.activity.student.dailyActivity;

import static com.scholiq.utils.SharedService.getDailyTask;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.scholiq.R;
import com.scholiq.dto.DailyTask;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class DailyActivityDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ACTIVITY = "activity";
    public static final String EXTRA_TASK = "task";
    private DailyTask dailyTask;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_activity_detail);
        if (getIntent() != null && getIntent().hasExtra(EXTRA_ACTIVITY)) {
            dailyTask = (DailyTask) getIntent().getSerializableExtra(EXTRA_ACTIVITY);
        } else if (getIntent() != null && getIntent().hasExtra(EXTRA_TASK)) {
            dailyTask = (DailyTask) getIntent().getSerializableExtra(EXTRA_TASK);
            DailyTask dailyTask1 = getDailyTask(this);
            dailyTask.setDoc(dailyTask1.getDoc());
            dailyTask.setDocs(dailyTask1.getDocs());
        }
        TextView openDocumentText = findViewById(R.id.openDocumentText);
        TextView subject = findViewById(R.id.subject);
        TextView createdDate = findViewById(R.id.createdDate);
        TextView docsAttachment = findViewById(R.id.docsAttachment);
        TextView staffName = findViewById(R.id.staffName);
        TextView message = findViewById(R.id.message);
        Button downloadButton = findViewById(R.id.downloadButton);
        if (dailyTask != null) {
            subject.setText(dailyTask.getSubject());
            createdDate.setText(dailyTask.getCreatedDate() != null ? dailyTask.getCreatedDate().toString() : "N/A");
            message.setText(dailyTask.getMessage() != null ? dailyTask.getMessage() : "No message available");
            staffName.setText(dailyTask.getStaffName());
            if (dailyTask.getDoc() != null && dailyTask.getDoc().length() > 0) {
                docsAttachment.setText("Document Attached");
                downloadButton.setVisibility(Button.VISIBLE);
                downloadButton.setOnClickListener(v -> downloadDocument(dailyTask.getDoc()));
            } else {
                docsAttachment.setText("No Attachment");
                downloadButton.setVisibility(Button.GONE);
            }
            if (dailyTask != null && dailyTask.getDoc() != null && dailyTask.getDoc().length() > 0) {
                openDocumentText.setText("Open Document");
                openDocumentText.setVisibility(View.VISIBLE);
                openDocumentText.setOnClickListener(v -> openDocument(dailyTask.getDoc()));
            } else {
                openDocumentText.setVisibility(View.GONE);
            }
        }
    }

    private void openDocument(String documentPath) {
        byte[] decodedBytes = Base64.decode(documentPath, Base64.DEFAULT);
        String fileExtension = getFileExtension(decodedBytes);
        String mimeType = getMimeType(fileExtension);
        File documentFile = saveDecodedBytesToFile(decodedBytes, fileExtension);
        if (documentFile == null || !documentFile.exists()) {
            Toast.makeText(this, "Document not found", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri documentUri = FileProvider.getUriForFile(this, "com.scholiq.fileprovider", documentFile);
        Intent openIntent = new Intent(Intent.ACTION_VIEW);
        openIntent.setDataAndType(documentUri, mimeType);
        openIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            startActivity(Intent.createChooser(openIntent, "Open with"));
        } catch (ActivityNotFoundException e) {
            e.printStackTrace();
            Toast.makeText(this, "No app available to open the document", Toast.LENGTH_SHORT).show();
        }
    }

    private File saveDecodedBytesToFile(byte[] decodedBytes, String fileExtension) {
        File directory = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "documents");
        if (!directory.exists()) {
            if (!directory.mkdirs()) {
                return null;
            }
        }

        File documentFile = new File(directory, "document_" + System.currentTimeMillis() + fileExtension);
        try (FileOutputStream fos = new FileOutputStream(documentFile)) {
            fos.write(decodedBytes);
            return documentFile;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void downloadDocument(String docData) {
        try {
            byte[] decodedBytes = Base64.decode(docData, Base64.DEFAULT);
            String fileExtension = getFileExtension(decodedBytes);
            String mimeType = getMimeType(fileExtension);
            String fileName = "document_" + System.currentTimeMillis() + fileExtension;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, mimeType);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri downloadsUri = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
                ContentResolver resolver = getContentResolver();
                Uri uri = resolver.insert(downloadsUri, values);

                if (uri != null) {
                    try (OutputStream outputStream = resolver.openOutputStream(uri)) {
                        if (outputStream != null) {
                            outputStream.write(decodedBytes);
                            Toast.makeText(this, "Document saved to Downloads", Toast.LENGTH_LONG).show();
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                        Toast.makeText(this, "Failed to save document", Toast.LENGTH_SHORT).show();
                    }
                }
            } else {
                // For Android 9 (Pie) and below
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                            STORAGE_PERMISSION_CODE);
                    return;
                }
                File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!downloadsDir.exists()) {
                    downloadsDir.mkdirs();
                }
                File documentFile = new File(downloadsDir, fileName);
                try (FileOutputStream fos = new FileOutputStream(documentFile)) {
                    fos.write(decodedBytes);
                    MediaScannerConnection.scanFile(this,
                            new String[]{documentFile.getAbsolutePath()},
                            new String[]{mimeType},
                            null);

                    Toast.makeText(this, "Document saved to Downloads: " + documentFile.getName(),
                            Toast.LENGTH_LONG).show();
                } catch (IOException e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Failed to save document", Toast.LENGTH_SHORT).show();
                }
            }
        } catch (IllegalArgumentException e) {
            e.printStackTrace();
            Toast.makeText(this, "Invalid document data", Toast.LENGTH_SHORT).show();
        }
    }
    private static final int STORAGE_PERMISSION_CODE = 1001;

    private String getFileExtension(byte[] fileData) {
        if (fileData == null || fileData.length < 4) {
            return ".unknown";
        }
        if (fileData[0] == 0x25 && fileData[1] == 0x50 && fileData[2] == 0x44 && fileData[3] == 0x46) {
            return ".pdf";
        }
        if (fileData[0] == (byte) 0xFF && fileData[1] == (byte) 0xD8 && fileData[2] == (byte) 0xFF) {
            return ".jpg";
        }
        if (fileData[0] == (byte) 0x89 && fileData[1] == 0x50 && fileData[2] == 0x4E && fileData[3] == 0x47 &&
                fileData[4] == 0x0D && fileData[5] == 0x0A && fileData[6] == 0x1A && fileData[7] == 0x0A) {
            return ".png";
        }
        if (fileData[0] == 0x47 && fileData[1] == 0x49 && fileData[2] == 0x46 && fileData[3] == 0x38 &&
                (fileData[4] == 0x39 || fileData[4] == 0x37) && fileData[5] == 0x61) {
            return ".gif";
        }
        return ".unknown";
    }
    private String getMimeType(String extension) {
        switch (extension) {
            case ".pdf":
                return "application/pdf";
            case ".jpg":
            case ".jpeg":
                return "image/jpeg";
            case ".png":
                return "image/png";
            case ".gif":
                return "image/gif";
            default:
                return "*/*"; // Unknown MIME type
        }
    }
    private void saveFileToMediaStore(byte[] decodedBytes, String fileExtension, String mimeType) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, "document_attachment_" + System.currentTimeMillis() + fileExtension);
        values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        Uri uri = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        }
        try (OutputStream os = getContentResolver().openOutputStream(uri)) {
            if (os != null) {
                os.write(decodedBytes);
                Toast.makeText(this, "Document downloaded to: " + uri.toString(), Toast.LENGTH_LONG).show();
            }
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to save document to Downloads", Toast.LENGTH_SHORT).show();
        }
    }
}
