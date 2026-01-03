package com.scholiq.activity.common.message.chat;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.chat.ChatMessage;
import com.scholiq.dto.chat.ChatUser;
import com.scholiq.dto.chat.FileData;
import com.scholiq.dto.chat.GroupChat;
import com.scholiq.dto.chat.GroupMessage;
import com.scholiq.utils.SharedService;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MessagesAdapter extends RecyclerView.Adapter<MessagesAdapter.MessageViewHolder> {
    private static final String TAG = "MessagesAdapter";
    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;
    private static final int STORAGE_PERMISSION_CODE = 1001;

    private Context context;
    private List<ChatMessage> messages;

    List<GroupMessage> groupMessages;
    private List<GroupChat> groupChatMessages;
    private String currentUserId;
    private FileData pendingFileDownload;

    public MessagesAdapter(Context context, String currentUserId) {
        this.context = context;
        this.messages = new ArrayList<>();
        this.currentUserId = currentUserId;
        this.groupChatMessages = new ArrayList<>();
    }

    public void setMessages(List<ChatMessage> messages) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && messages != null) {
            messages.sort((m1, m2) -> {
                try {
                    LocalDateTime date1 = LocalDateTime.parse(m1.getTimestamp());
                    LocalDateTime date2 = LocalDateTime.parse(m2.getTimestamp());
                    return date1.compareTo(date2);
                } catch (Exception e) {
                    return 0;
                }
            });
        }
        this.messages = messages != null ? messages : new ArrayList<>();
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        ChatMessage message = messages.get(position);
        if (message.getIsGroupChat() != null && message.getIsGroupChat().equalsIgnoreCase("Y")) {
            if (message.getSender() != null && isCurrentUser(message.getSender(), currentUserId, message.getIsGroupChat())) {
                return VIEW_TYPE_SENT;
            } else {
                return VIEW_TYPE_RECEIVED;
            }
        } else {
            if (message.getSender() != null && isCurrentUser(message.getSender(), currentUserId, message.getIsGroupChat())) {
                return VIEW_TYPE_RECEIVED;
            } else {
                return VIEW_TYPE_SENT;
            }
        }
    }

    private boolean isCurrentUser(ChatUser senderChatUser, String contactId, String isGroupChat) {
        if (senderChatUser == null) return false;
        if (isGroupChat != null && isGroupChat.equalsIgnoreCase("Y")) {
            HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(context);
            String contactIds = homeUser.getTableId() + "|" + homeUser.getName() + "|" +
                    homeUser.getSchoolId() + "|" + homeUser.getSession() + "|" +
                    (homeUser.getClassName() != null ? homeUser.getClassName() : "") + "|" + (homeUser.getSection() != null ? homeUser.getSection() : "");
            String otherUserId = senderChatUser.getId() + "|" + senderChatUser.getName() + "|" +
                    senderChatUser.getSchoolId() + "|" + senderChatUser.getSession() + "|" +
                    senderChatUser.getClassName() + "|" + senderChatUser.getSection();
            return contactIds.equalsIgnoreCase(otherUserId);
        }

        String otherUserId = senderChatUser.getId() + "|" + senderChatUser.getName() + "|" +
                senderChatUser.getSchoolId() + "|" + senderChatUser.getSession() + "|" +
                senderChatUser.getClassName() + "|" + senderChatUser.getSection();
        return contactId.equalsIgnoreCase(otherUserId);
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view;
        if (viewType == VIEW_TYPE_SENT) {
            view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_message_sent, parent, false);
        } else {
            view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_message_received, parent, false);
        }
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        holder.bind(message);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    class MessageViewHolder extends RecyclerView.ViewHolder {
        private TextView messageTextView;
        private TextView timestampTextView;
        private LinearLayout fileAttachmentLayout;
        private TextView fileName;
        private TextView fileSize;
        private ImageButton btnDownload;
        private ImageView fileIcon;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageTextView = itemView.findViewById(R.id.textMessage);
            timestampTextView = itemView.findViewById(R.id.textTimestamp);
            fileAttachmentLayout = itemView.findViewById(R.id.fileAttachmentLayout);

            // Check if views exist to prevent null pointer exceptions
            try {
                fileName = itemView.findViewById(R.id.fileName);
                fileSize = itemView.findViewById(R.id.fileSize);
                btnDownload = itemView.findViewById(R.id.btnDownload);
                fileIcon = itemView.findViewById(R.id.fileIcon);
            } catch (Exception e) {
                Log.e(TAG, "Error finding views: " + e.getMessage());
            }
        }

        public void bind(ChatMessage message) {
            // Display message text
            if (message.getText() != null && !message.getText().isEmpty()) {
                messageTextView.setText(message.getText());
                messageTextView.setVisibility(View.VISIBLE);
            } else {
                messageTextView.setVisibility(View.GONE);
            }

            // Display timestamp
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && message.getTimestamp() != null) {
                    LocalDateTime dateTime = LocalDateTime.parse(message.getTimestamp());
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
                    timestampTextView.setText(formatter.format(dateTime));
                } else if (message.getTimestamp() != null) {
                    timestampTextView.setText(message.getTimestamp());
                } else {
                    timestampTextView.setText("");
                }
            } catch (Exception e) {
                if (message.getTimestamp() != null) {
                    timestampTextView.setText(message.getTimestamp());
                } else {
                    timestampTextView.setText("");
                }
            }

            // Handle file attachment
            if (fileAttachmentLayout != null) {
                try {
                    FileData fileData = message.getFileData();

                    if (fileData != null && fileData.getData() != null && fileData.getSize() > 0) {
                        fileAttachmentLayout.setVisibility(View.VISIBLE);

                        // Ensure all child views are properly referenced
                        if (fileName != null) {
                            fileName.setText(fileData.getName() != null ? fileData.getName() : "File");
                        }

                        if (fileSize != null) {
                            String formattedSize = formatFileSize(fileData.getSize());
                            fileSize.setText(formattedSize);
                        }

                        if (btnDownload != null) {
                            btnDownload.setOnClickListener(v -> downloadFile(fileData));
                        }

                        // Set appropriate file icon based on file type
                        if (fileIcon != null && fileData.getName() != null) {
                            setFileIcon(fileIcon, fileData.getName());
                        }
                    } else {
                        fileAttachmentLayout.setVisibility(View.GONE);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "File attachment error: " + e.getMessage());
                    fileAttachmentLayout.setVisibility(View.GONE);
                }
            }
        }

        private void setFileIcon(ImageView imageView, String fileName) {
            // Set icon based on file extension
            String extension = "";
            int lastDot = fileName.lastIndexOf('.');
            if (lastDot > 0) {
                extension = fileName.substring(lastDot + 1).toLowerCase();
            }

            // You can add more file type icons as needed
            switch (extension) {
                case "pdf":
                    imageView.setImageResource(android.R.drawable.ic_menu_agenda);
                    break;
                case "doc":
                case "docx":
                    imageView.setImageResource(android.R.drawable.ic_menu_edit);
                    break;
                case "jpg":
                case "jpeg":
                case "png":
                case "gif":
                    imageView.setImageResource(android.R.drawable.ic_menu_gallery);
                    break;
                default:
                    imageView.setImageResource(android.R.drawable.ic_menu_save);
                    break;
            }
        }

        private String formatFileSize(long size) {
            if (size <= 0) return "0 B";
            final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
            int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
            return String.format("%.1f %s", size / Math.pow(1024, digitGroups), units[digitGroups]);
        }

        private void downloadFile(FileData fileData) {
            // Save file data for permission callback
            pendingFileDownload = fileData;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // For Android 10+, use MediaStore API (no permission needed)
                saveFileUsingMediaStore(fileData);
            } else {
                // For Android 9 and below, check and request permissions
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions((Activity) context,
                            new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                            STORAGE_PERMISSION_CODE);
                } else {
                    // Permission already granted
                    saveFileToExternalStorage(fileData);
                }
            }
        }

        private void saveFileUsingMediaStore(FileData fileData) {
            try {
                byte[] fileBytes = Base64.decode(fileData.getData(), Base64.DEFAULT);

                ContentValues contentValues = new ContentValues();
                contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileData.getName());
                contentValues.put(MediaStore.MediaColumns.MIME_TYPE, getMimeType(fileData.getName()));
                contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
                }

                if (uri != null) {
                    try (OutputStream outputStream = context.getContentResolver().openOutputStream(uri)) {
                        if (outputStream != null) {
                            outputStream.write(fileBytes);
                            outputStream.flush();
                            Toast.makeText(context, "File downloaded successfully", Toast.LENGTH_SHORT).show();
                            openFile(uri, getMimeType(fileData.getName()));
                        }
                    }
                } else {
                    // Fallback to app-specific storage if MediaStore fails
                    saveFileToAppStorage(fileData);
                }
            } catch (Exception e) {
                Log.e(TAG, "MediaStore download failed: " + e.getMessage());
                Toast.makeText(context, "Failed to download file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                // Try fallback method
                saveFileToAppStorage(fileData);
            }
        }

        private void saveFileToExternalStorage(FileData fileData) {
            try {
                byte[] fileBytes = Base64.decode(fileData.getData(), Base64.DEFAULT);

                // Try to get the Downloads directory
                File downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);

                // Create directories if they don't exist
                if (!downloadDir.exists()) {
                    boolean created = downloadDir.mkdirs();
                    if (!created) {
                        Log.e(TAG, "Failed to create Downloads directory");
                        Toast.makeText(context, "Failed to create Downloads directory", Toast.LENGTH_SHORT).show();
                        // Fall back to app storage if public storage fails
                        saveFileToAppStorage(fileData);
                        return;
                    }
                }

                // Generate a unique filename if the file already exists
                String originalName = fileData.getName();
                String baseName = originalName;
                String extension = "";
                int dotIndex = originalName.lastIndexOf('.');
                if (dotIndex > 0) {
                    baseName = originalName.substring(0, dotIndex);
                    extension = originalName.substring(dotIndex);
                }

                File file = new File(downloadDir, originalName);
                int counter = 1;
                while (file.exists()) {
                    String newName = baseName + "(" + counter + ")" + extension;
                    file = new File(downloadDir, newName);
                    counter++;
                }

                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(fileBytes);
                    fos.flush();
                    Toast.makeText(context, "File downloaded to Downloads folder", Toast.LENGTH_SHORT).show();

                    // Open the file
                    Uri fileUri;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        fileUri = FileProvider.getUriForFile(context,
                                context.getApplicationContext().getPackageName() + ".fileprovider",
                                file);
                    } else {
                        fileUri = Uri.fromFile(file);
                    }

                    // Add a delay before opening to ensure file is completely written
                    try {
                        Thread.sleep(300);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }

                    openFile(fileUri, getMimeType(file.getName()));
                }
            } catch (IOException e) {
                Log.e(TAG, "External storage error: " + e.getMessage());
                Toast.makeText(context, "Error saving to Downloads: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                e.printStackTrace();
                // Try fallback method
                saveFileToAppStorage(fileData);
            }
        }

        private void saveFileToAppStorage(FileData fileData) {
            try {
                byte[] fileBytes = Base64.decode(fileData.getData(), Base64.DEFAULT);

                // Use app's private external storage (doesn't require permissions)
                File appDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "ScholiqFiles");
                if (!appDir.exists()) {
                    boolean created = appDir.mkdirs();
                    if (!created) {
                        Log.e(TAG, "Failed to create app directory");
                        Toast.makeText(context, "Failed to create app directory", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }

                // Create a unique filename
                String originalName = fileData.getName();
                String uniqueName = originalName;
                File file = new File(appDir, uniqueName);
                int counter = 1;
                while (file.exists()) {
                    String baseName = originalName;
                    String extension = "";
                    int dotIndex = originalName.lastIndexOf('.');
                    if (dotIndex > 0) {
                        baseName = originalName.substring(0, dotIndex);
                        extension = originalName.substring(dotIndex);
                    }
                    uniqueName = baseName + "(" + counter + ")" + extension;
                    file = new File(appDir, uniqueName);
                    counter++;
                }

                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(fileBytes);
                    fos.flush();
                    Toast.makeText(context, "File saved to app storage", Toast.LENGTH_SHORT).show();

                    // Open the file
                    Uri fileUri = FileProvider.getUriForFile(context,
                            context.getApplicationContext().getPackageName() + ".fileprovider",
                            file);

                    // Slight delay to ensure file is completely written
                    try {
                        Thread.sleep(300);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }

                    openFile(fileUri, getMimeType(file.getName()));
                }
            } catch (IOException e) {
                Log.e(TAG, "App storage error: " + e.getMessage());
                Toast.makeText(context, "Failed to save file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        }

        private String getMimeType(String fileName) {
            String mimeType = "*/*";
            int lastDot = fileName.lastIndexOf('.');

            if (lastDot >= 0) {
                String extension = fileName.substring(lastDot + 1).toLowerCase();
                switch (extension) {
                    case "pdf":
                        return "application/pdf";
                    case "doc":
                    case "docx":
                        return "application/msword";
                    case "xls":
                    case "xlsx":
                        return "application/vnd.ms-excel";
                    case "ppt":
                    case "pptx":
                        return "application/vnd.ms-powerpoint";
                    case "jpg":
                    case "jpeg":
                        return "image/jpeg";
                    case "png":
                        return "image/png";
                    case "gif":
                        return "image/gif";
                    case "txt":
                        return "text/plain";
                    case "mp3":
                        return "audio/mpeg";
                    case "mp4":
                        return "video/mp4";
                    case "zip":
                        return "application/zip";
                    case "rar":
                        return "application/x-rar-compressed";
                }
            }
            return mimeType;
        }

        private void openFile(Uri fileUri, String mimeType) {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(fileUri, mimeType);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                if (intent.resolveActivity(context.getPackageManager()) != null) {
                    context.startActivity(intent);
                } else {
                    Toast.makeText(context, "No app found to open this file type", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "File open error: " + e.getMessage());
                Toast.makeText(context, "Cannot open file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        }
    }

    // Method to be called from the Activity's onRequestPermissionsResult
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, download the pending file
                if (pendingFileDownload != null) {
                    new MessageViewHolder(LayoutInflater.from(context)
                            .inflate(R.layout.item_message_sent, null, false))
                            .saveFileToExternalStorage(pendingFileDownload);
                    pendingFileDownload = null;
                }
            } else {
                // Permission denied, but we can still save to app-specific storage
                if (pendingFileDownload != null) {
                    new MessageViewHolder(LayoutInflater.from(context)
                            .inflate(R.layout.item_message_sent, null, false))
                            .saveFileToAppStorage(pendingFileDownload);
                    pendingFileDownload = null;
                }
            }
        }
    }
}