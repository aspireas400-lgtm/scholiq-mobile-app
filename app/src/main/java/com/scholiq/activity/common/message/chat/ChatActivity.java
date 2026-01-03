package com.scholiq.activity.common.message.chat;

import static android.content.ContentValues.TAG;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.chat.ChatMessage;
import com.scholiq.dto.chat.ChatUser;
import com.scholiq.dto.chat.FileData;
import com.scholiq.dto.chat.GroupChat;
import com.scholiq.dto.chat.GroupMessage;
import com.scholiq.utils.SharedService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ChatActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private MessagesAdapter adapter;
    private EditText messageInput;
    private ImageButton sendButton;
    private ImageButton buttonAttachment;
    private ProgressBar progressBar;
    private Toolbar toolbar;
    private TextView titleTextView;
    private String contactId;
    private String contactName;
    private String isGroupChat;
    private ApiService apiService;
    private FileData selectedFileData = null;
    private LinearLayout filePreviewLayout;
    private TextView filePreviewText;
    private ImageButton removeFileButton;
    private List<GroupMessage> groupMessages = new ArrayList<>();
    private static final int FILE_SELECT_CODE = 100;
    private List<ChatMessage> filteredMessages = new ArrayList<>();

    // Add constants for better maintainability
    private static final String EXTRA_CONTACT_ID = "contactId";
    private static final String EXTRA_CONTACT_NAME = "contactName";
    private static final String EXTRA_IS_GROUP_CHAT = "isGroupChat";
    private static final String GROUP_CHAT_YES = "Y";
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB limit

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        try {
            // Get intent data with null checks
            extractIntentData();
            if (!validateContactData()) {
                return;
            }

            initViews();
            setupToolbar();
            setupRecyclerView();
            setupApiService();
            setupClickListeners();
            loadMessages();
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate: " + e.getMessage(), e);
            showError("Failed to initialize chat");
            finish();
        }
    }

    private void extractIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            contactId = intent.getStringExtra(EXTRA_CONTACT_ID);
            contactName = intent.getStringExtra(EXTRA_CONTACT_NAME);
            isGroupChat = intent.getStringExtra(EXTRA_IS_GROUP_CHAT);
        }
    }

    private boolean validateContactData() {
        if (contactId == null || contactId.trim().isEmpty() ||
                contactName == null || contactName.trim().isEmpty()) {
            Log.e(TAG, "Invalid contact information - contactId: " + contactId + ", contactName: " + contactName);
            showError("Invalid contact information");
            finish();
            return false;
        }
        return true;
    }

    private void setupClickListeners() {
        if (sendButton != null) {
            sendButton.setOnClickListener(v -> sendMessage());
        }

        if (buttonAttachment != null) {
            buttonAttachment.setOnClickListener(v -> openFileChooser());
        }

        if (removeFileButton != null) {
            removeFileButton.setOnClickListener(v -> {
                selectedFileData = null;
                hideFilePreview();
            });
        }
    }

    private void openFileChooser() {
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
            startActivityForResult(Intent.createChooser(intent, "Select a file"), FILE_SELECT_CODE);
        } catch (android.content.ActivityNotFoundException ex) {
            Log.e(TAG, "No file manager available", ex);
            showError("Please install a File Manager");
        } catch (Exception e) {
            Log.e(TAG, "Error opening file chooser", e);
            showError("Error opening file chooser");
        }
    }

    private String getFileName(Uri uri) {
        if (uri == null) {
            return "unknown_file";
        }

        String result = null;

        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (columnIndex != -1) {
                        result = cursor.getString(columnIndex);
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting file name from cursor", e);
            }
        }

        if (result == null || result.trim().isEmpty()) {
            String path = uri.getPath();
            if (path != null) {
                int cut = path.lastIndexOf('/');
                if (cut != -1) {
                    result = path.substring(cut + 1);
                } else {
                    result = path;
                }
            }
        }

        return result != null && !result.trim().isEmpty() ? result : "unknown_file";
    }

    private byte[] getBytes(Uri uri) throws IOException {
        if (uri == null) {
            throw new IOException("URI is null");
        }

        try (InputStream inputStream = getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                throw new IOException("Cannot open input stream for URI");
            }

            try (ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream()) {
                int bufferSize = 4096; // Increased buffer size for better performance
                byte[] buffer = new byte[bufferSize];
                long totalBytes = 0;

                int len;
                while ((len = inputStream.read(buffer)) != -1) {
                    totalBytes += len;
                    if (totalBytes > MAX_FILE_SIZE) {
                        throw new IOException("File size exceeds maximum limit of " + (MAX_FILE_SIZE / (1024 * 1024)) + "MB");
                    }
                    byteBuffer.write(buffer, 0, len);
                }
                return byteBuffer.toByteArray();
            }
        }
    }

    private void initViews() {
        try {
            recyclerView = findViewById(R.id.messagesRecyclerView);
            messageInput = findViewById(R.id.editTextMessage);
            sendButton = findViewById(R.id.buttonSend);
            buttonAttachment = findViewById(R.id.buttonAttachment);
            progressBar = findViewById(R.id.progressBar);
            toolbar = findViewById(R.id.toolbar);
            titleTextView = findViewById(R.id.textTitle);
            filePreviewLayout = findViewById(R.id.filePreviewLayout);
            filePreviewText = findViewById(R.id.filePreviewText);
            removeFileButton = findViewById(R.id.removeFileButton);

            // Validate critical views
            if (recyclerView == null || messageInput == null || sendButton == null ||
                    progressBar == null || toolbar == null) {
                throw new RuntimeException("Critical views not found in layout");
            }

            hideFilePreview();
        } catch (Exception e) {
            Log.e(TAG, "Error initializing views", e);
            throw e;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_SELECT_CODE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null) {
                showError("No file selected");
                return;
            }

            processSelectedFile(uri);
        }
    }

    private void processSelectedFile(Uri uri) {
        try {
            String fileName = getFileName(uri);
            byte[] fileBytes = getBytes(uri);
            String mimeType = getContentResolver().getType(uri);

            if (fileBytes == null || fileBytes.length == 0) {
                showError("Could not read the selected file or file is empty");
                return;
            }

            // Create FileData object
            selectedFileData = new FileData();
            selectedFileData.setName(fileName);
            selectedFileData.setType(mimeType != null ? mimeType : "application/octet-stream");
            selectedFileData.setSize(fileBytes.length);
            selectedFileData.setData(android.util.Base64.encodeToString(fileBytes, android.util.Base64.DEFAULT));

            // Show file preview in UI
            showFilePreview(fileName);
            Toast.makeText(this, "File selected: " + fileName + " (" + formatFileSize(fileBytes.length) + ")", Toast.LENGTH_SHORT).show();

        } catch (IOException e) {
            Log.e(TAG, "File processing error", e);
            showError("Error processing file: " + e.getMessage());
        } catch (Exception e) {
            Log.e(TAG, "Unexpected error processing file", e);
            showError("Unexpected error occurred while processing file");
        }
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private void showFilePreview(String fileName) {
        if (filePreviewLayout != null && filePreviewText != null) {
            filePreviewText.setText("📎 " + (fileName != null ? fileName : "Unknown file"));
            filePreviewLayout.setVisibility(View.VISIBLE);
        }
    }

    private void hideFilePreview() {
        if (filePreviewLayout != null) {
            filePreviewLayout.setVisibility(View.GONE);
        }
    }

    private void setupToolbar() {
        try {
            if (toolbar != null) {
                setSupportActionBar(toolbar);
                if (getSupportActionBar() != null) {
                    getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                    getSupportActionBar().setDisplayShowTitleEnabled(false);
                }

                if (titleTextView != null) {
                    titleTextView.setText(contactName != null ? contactName : "Chat");
                }

                toolbar.setNavigationOnClickListener(v -> finish());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up toolbar", e);
        }
    }

    private void setupRecyclerView() {
        try {
            if (recyclerView != null && contactId != null) {
                adapter = new MessagesAdapter(this, contactId);
                LinearLayoutManager layoutManager = new LinearLayoutManager(this);
                layoutManager.setStackFromEnd(true);
                recyclerView.setLayoutManager(layoutManager);
                recyclerView.setAdapter(adapter);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up RecyclerView", e);
            showError("Error setting up message list");
        }
    }

    private void setupApiService() {
        try {
            Retrofit retrofit = RetrofitClient.getClient();
            if (retrofit != null) {
                apiService = retrofit.create(ApiService.class);
            } else {
                throw new RuntimeException("Failed to create Retrofit client");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up API service", e);
            showError("Error setting up network connection");
        }
    }

    private void loadMessages() {
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        try {
            if (GROUP_CHAT_YES.equalsIgnoreCase(isGroupChat)) {
                loadGroupMessages();
            } else {
                loadDirectMessages();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading messages", e);
            showError("Error loading messages");
        } finally {
            if (progressBar != null) {
                progressBar.setVisibility(View.GONE);
            }
        }
    }

    private void loadGroupMessages() {
        List<GroupChat> groupChatMessages = SharedService.getGroupChatMessages(ChatActivity.this);
        if (groupChatMessages != null) {
            loadGroupMessagesFromApi(contactId, isGroupChat);
        } else {
            Log.w(TAG, "No group chat messages found in local storage");
            // Still try to load from API
            loadGroupMessagesFromApi(contactId, isGroupChat);
        }
    }

    private void loadDirectMessages() {
        List<ChatMessage> allMessages = SharedService.getChatMessages(ChatActivity.this);
        if (allMessages != null) {
            filteredMessages = filterMessagesForContact(allMessages);
        } else {
            filteredMessages = new ArrayList<>();
        }

        if (adapter != null) {
            adapter.setMessages(filteredMessages);
        }
        scrollToBottom();
    }

    private List<ChatMessage> convertIntoGroupMessageToMessage(List<GroupMessage> groupMessages, String isGroupChat) {
        List<ChatMessage> chatMessages = new ArrayList<>();

        if (groupMessages == null) {
            return chatMessages;
        }

        for (GroupMessage groupMessage : groupMessages) {
            if (groupMessage != null) {
                try {
                    ChatMessage chatMessage = new ChatMessage();
                    chatMessage.setId(groupMessage.getId());
                    checkForSenderAndReceiver(groupMessage.getSender(), groupMessage.getReceiverMembers(), chatMessage);
                    chatMessage.setText(groupMessage.getText());
                    chatMessage.setFileData(groupMessage.getFileData());
                    chatMessage.setTimestamp(groupMessage.getTimestamp());
                    chatMessage.setIsGroupChat(isGroupChat);
                    chatMessages.add(chatMessage);
                } catch (Exception e) {
                    Log.e(TAG, "Error converting group message: " + e.getMessage(), e);
                }
            }
        }
        return chatMessages;
    }

    private void checkForSenderAndReceiver(ChatUser sender, List<ChatUser> receiverMembers, ChatMessage chatMessage) {
        if (chatMessage == null) {
            return;
        }

        chatMessage.setSender(sender);

        try {
            HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
            if (homeUser != null) {
                String currentUserContactId = homeUser.getTableId() + "|" + homeUser.getName() + "|" +
                        homeUser.getSchoolId() + "|" + homeUser.getSession() + "|" +
                        (homeUser.getClassName() != null ? homeUser.getClassName() : "") + "|" +
                        (homeUser.getSection() != null ? homeUser.getSection() : "");

                if (receiverMembers != null && !receiverMembers.isEmpty()) {
                    for (ChatUser receiver : receiverMembers) {
                        if (isCurrentUser(receiver, currentUserContactId)) {
                            chatMessage.setReceiver(receiver);
                            break;
                        }
                    }
                } else {
                    chatMessage.setReceiver(sender);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting sender and receiver", e);
            chatMessage.setReceiver(sender); // Fallback
        }
    }

    public void loadGroupMessagesFromApi(String groupId, String isGroupChat) {
        if (apiService == null) {
            showError("API service not available");
            return;
        }

        String token = SharedService.getAuthToken(this);
        if (token == null || token.trim().isEmpty()) {
            showError("Authentication token not available");
            return;
        }

        Call<List<GroupMessage>> call = apiService.getGroupMessages(token, groupId);
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        call.enqueue(new Callback<List<GroupMessage>>() {
            @Override
            public void onResponse(Call<List<GroupMessage>> call, Response<List<GroupMessage>> response) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                if (response.isSuccessful() && response.body() != null) {
                    groupMessages = response.body();
                    List<ChatMessage> convertedMessages = convertIntoGroupMessageToMessage(groupMessages, isGroupChat);
                    if (adapter != null) {
                        adapter.setMessages(convertedMessages);
                    }
                    scrollToBottom();
                } else {
                    Log.e(TAG, "Failed to load group messages: " + response.code() + " - " + response.message());
                    showError("Failed to load messages: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<GroupMessage>> call, Throwable t) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Log.e(TAG, "API call failed: " + t.getMessage(), t);
                showError("Connection error: " + t.getMessage());
            }
        });
    }

    private List<ChatMessage> filterMessagesForContact(List<ChatMessage> allMessages) {
        if (allMessages == null || contactId == null) {
            return new ArrayList<>();
        }

        List<ChatMessage> filteredMessages = new ArrayList<>();

        try {
            for (ChatMessage message : allMessages) {
                if (message != null) {
                    ChatUser senderChatUser = message.getSender();
                    ChatUser receiverChatUser = message.getReceiver();

                    // If current user is sender, check if this contact is receiver
                    if (isCurrentUser(senderChatUser, contactId) || isCurrentUser(receiverChatUser, contactId)) {
                        filteredMessages.add(message);
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error filtering messages", e);
        }

        return filteredMessages;
    }

    private boolean isCurrentUser(ChatUser chatUser, String contactId) {
        if (chatUser == null || contactId == null) {
            return false;
        }

        try {
            String otherUserId = chatUser.getId() + "|" + chatUser.getName() + "|" +
                    chatUser.getSchoolId() + "|" + chatUser.getSession() + "|" +
                    (chatUser.getClassName() != null ? chatUser.getClassName() : "") + "|" +
                    (chatUser.getSection() != null ? chatUser.getSection() : "");
            return contactId.equalsIgnoreCase(otherUserId);
        } catch (Exception e) {
            Log.e(TAG, "Error comparing users", e);
            return false;
        }
    }

    private void sendMessage() {
        String messageText = messageInput != null ? messageInput.getText().toString().trim() : "";

        // Check if we have either text or file
        boolean hasText = !messageText.isEmpty();
        boolean hasFile = selectedFileData != null && selectedFileData.getSize() > 0;

        if (!hasText && !hasFile) {
            showError("Please enter a message or select a file");
            return;
        }

        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        try {
            String token = SharedService.getAuthToken(this);
            if (token == null || token.trim().isEmpty()) {
                showError("Authentication token not available");
                return;
            }

            HomeUser currentUser = SharedService.getUserDetailsFromSharedPreferences(this);
            if (currentUser == null) {
                showError("User information not available");
                return;
            }

            ChatUser sender = createChatUserFromHomeUser(currentUser);

            // Handle group chat vs direct message
            if (GROUP_CHAT_YES.equalsIgnoreCase(isGroupChat)) {
                sendGroupChatMessage(token, messageText, sender);
            } else {
                sendDirectChatMessage(token, messageText, sender);
            }

            // Clear input and file after initiating send
            if (messageInput != null) {
                messageInput.setText("");
            }
            selectedFileData = null;
            hideFilePreview();

        } catch (Exception e) {
            Log.e(TAG, "Error sending message", e);
            showError("Error sending message: " + e.getMessage());
        } finally {
            if (progressBar != null) {
                progressBar.setVisibility(View.GONE);
            }
        }
    }

    private ChatUser createChatUserFromHomeUser(HomeUser user) {
        if (user == null) {
            return new ChatUser();
        }

        ChatUser chatUser = new ChatUser();
        chatUser.setId(String.valueOf(user.getTableId()));
        chatUser.setName(user.getName() != null ? user.getName() : "");
        chatUser.setSchoolId(String.valueOf(user.getSchoolId()));
        chatUser.setSession(user.getSession() != null ? user.getSession() : "");
        chatUser.setClassName(user.getClassName() != null ? user.getClassName() : "");
        chatUser.setSection(user.getSection() != null ? user.getSection() : "");
        chatUser.setUsertable(user.getTableName() != null ? user.getTableName() : "");
        return chatUser;
    }

    private void sendDirectChatMessage(String token, String messageText, ChatUser sender) {
        ChatUser receiver = findReceiverFromExistingChats();

        ChatMessage message = new ChatMessage();
        message.setText(messageText);
        message.setSender(sender);
        message.setReceiver(receiver);

        // Add file data if available
        if (selectedFileData != null) {
            message.setFileData(selectedFileData);
        }

        sendDirectMessage(token, message);
    }

    private ChatUser findReceiverFromExistingChats() {
        ChatUser receiver = new ChatUser();

        try {
            List<ChatMessage> chatMessageList = SharedService.getChatMessages(ChatActivity.this);

            if (chatMessageList != null && !chatMessageList.isEmpty()) {
                ChatMessage existingChat = null;

                for (ChatMessage message : chatMessageList) {
                    if (message != null &&
                            ((message.getSender() != null && message.getSender().getName() != null &&
                                    message.getSender().getName().equalsIgnoreCase(contactName)) ||
                                    (message.getReceiver() != null && message.getReceiver().getName() != null &&
                                            message.getReceiver().getName().equalsIgnoreCase(contactName)))) {
                        existingChat = message;
                        break;
                    }
                }

                if (existingChat != null) {
                    copyUserDetails(receiver, existingChat);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error finding receiver from existing chats", e);
        }
        if (receiver.getId() == null || receiver.getId().trim().isEmpty() ||
                receiver.getName() == null || receiver.getName().trim().isEmpty()) {
            // If no existing chat found, create a new receiver

            HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
            //  contactId= 4|Rehan Ansari|4|2025-2026|8|A
            // contactId= 4|Rehan Ansari|4|2025-2026||

            //   String contactId = user.getId() + "|" + user.getName() + "|" +
            //                user.getSchoolId() + "|" + user.getSession() + "|" +
            //                user.getClassName() + "|" + user.getSection();

            if (contactId != null && !contactId.isEmpty()) {
                String[] parts = contactId.split("\\|");
                // Handle various formats of contactId
                if (parts.length >= 6) {
                    receiver.setId(parts[0]);
                    receiver.setName(parts[1]);
                    receiver.setSchoolId(parts[2]);
                    receiver.setSession(parts[3]);
                    receiver.setClassName(parts[4] != null && !parts[4].trim().isEmpty() ? parts[4] : "");
                    receiver.setSection(parts[5] != null && !parts[5].trim().isEmpty() ? parts[5] : "");
                } else if (parts.length == 5) {
                    // Handle case with missing section
                    receiver.setId(parts[0]);
                    receiver.setName(parts[1]);
                    receiver.setSchoolId(parts[2]);
                    receiver.setSession(parts[3]);
                    receiver.setClassName(parts[4] != null && !parts[4].trim().isEmpty() ? parts[4] : "");
                    receiver.setSection("");
                } else if (parts.length == 4) {
                    // Handle case with missing class name and section
                    receiver.setId(parts[0]);
                    receiver.setName(parts[1]);
                    receiver.setSchoolId(parts[2]);
                    receiver.setSession(parts[3]);
                    receiver.setClassName("");
                    receiver.setSection("");
                } else {
                    // Fallback if contactId doesn't have enough parts
                    receiver.setId(parts.length > 0 ? parts[0] : "");
                    receiver.setName(parts.length > 1 ? parts[1] : contactName);
                    receiver.setSchoolId(parts.length > 2 ? parts[2] : "");
                    receiver.setSession(parts.length > 3 ? parts[3] : "");
                    receiver.setClassName("");
                    receiver.setSection("");
                }
            } else {
                receiver.setId("");
                receiver.setName(contactName);
                receiver.setSchoolId("");
                receiver.setSession("");
                receiver.setClassName("");
                receiver.setSection("");
            }
        }
        if (receiver.getClassName() == null || receiver.getClassName().trim().isEmpty()
                || receiver.getClassName().equalsIgnoreCase("null") ||
                receiver.getClassName().equalsIgnoreCase("undefined")) {
            receiver.setUsertable("staff");
        } else {
            receiver.setUsertable("student");
        }

        return receiver;
    }

    private void copyUserDetails(ChatUser target, ChatMessage source) {
        if (target == null || source == null) {
            return;
        }

        try {
            ChatUser chatContact = null;

            if (source.getSender() != null && source.getSender().getName() != null &&
                    source.getSender().getName().equalsIgnoreCase(contactName)) {
                chatContact = source.getSender();
            } else if (source.getReceiver() != null && source.getReceiver().getName() != null &&
                    source.getReceiver().getName().equalsIgnoreCase(contactName)) {
                chatContact = source.getReceiver();
            }

            if (chatContact != null) {
                target.setId(chatContact.getId() != null ? chatContact.getId() : "");
                target.setName(chatContact.getName() != null ? chatContact.getName() : "");
                target.setSchoolId(chatContact.getSchoolId() != null ? chatContact.getSchoolId() : "");
                target.setSession(chatContact.getSession() != null ? chatContact.getSession() : "");
                target.setClassName(chatContact.getClassName() != null ? chatContact.getClassName() : "");
                target.setSection(chatContact.getSection() != null ? chatContact.getSection() : "");
                target.setUsertable(chatContact.getUsertable() != null ? chatContact.getUsertable() : "");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error copying user details", e);
        }
    }

    private void sendGroupChatMessage(String token, String messageText, ChatUser sender) {
        GroupMessage groupMessage = new GroupMessage();
        groupMessage.setText(messageText);
        groupMessage.setSender(sender);
        groupMessage.setGroupId(contactId);
        groupMessage.setGroupName(contactName);
        groupMessage.setGroupMessage(true);

        if (selectedFileData != null) {
            groupMessage.setFileData(selectedFileData);
        }

        try {
            // Find existing group message for receiver information
            GroupMessage existingGroupMessage = null;
            if (groupMessages != null) {
                for (GroupMessage msg : groupMessages) {
                    if (msg != null && msg.getGroupId() != null &&
                            msg.getGroupId().equalsIgnoreCase(contactId) &&
                            msg.getGroupName() != null &&
                            msg.getGroupName().equalsIgnoreCase(contactName)) {
                        existingGroupMessage = msg;
                        break;
                    }
                }
            }

            if (existingGroupMessage != null) {
                groupMessage.setReceiverMembers(existingGroupMessage.getReceiverMembers());
                groupMessage.setReceiverIds(existingGroupMessage.getReceiverIds());
            } else {
                groupMessage.setReceiverMembers(new ArrayList<>());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up group message receivers", e);
            groupMessage.setReceiverMembers(new ArrayList<>());
        }

        sendGroupMessage(token, groupMessage);
    }

    private void sendDirectMessage(String token, ChatMessage message) {
        if (apiService == null) {
            showError("API service not available");
            return;
        }

        Call<ChatMessage> call = apiService.sendMessage(token, message);
        call.enqueue(new Callback<ChatMessage>() {
            @Override
            public void onResponse(Call<ChatMessage> call, Response<ChatMessage> response) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                if (response.isSuccessful() && response.body() != null) {
                    ChatMessage newMessage = response.body();
                    if (filteredMessages != null) {
                        filteredMessages.add(newMessage);
                    }
                    if (adapter != null) {
                        adapter.setMessages(filteredMessages);
                    }
                    scrollToBottom();
                } else {
                    Log.e(TAG, "Failed to send message: " + response.code() + " - " + response.message());
                    showError("Failed to send message: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<ChatMessage> call, Throwable t) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Log.e(TAG, "API call failed: " + t.getMessage(), t);
                showError("Connection error: " + t.getMessage());
            }
        });
    }

    private void sendGroupMessage(String token, GroupMessage message) {
        if (apiService == null) {
            showError("API service not available");
            return;
        }

        // Start with a loading indicator
        if (progressBar != null) {
            progressBar.setVisibility(View.VISIBLE);
        }

        // First get the group info
        apiService.getByChatGroupId(token, message.getGroupId())
                .enqueue(new Callback<GroupChat>() {
                    @Override
                    public void onResponse(Call<GroupChat> call, Response<GroupChat> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            // Update the message with the latest group info from API
                            GroupChat groupChat = response.body();
                            if (groupChat.getMembers() != null && !groupChat.getMembers().isEmpty()) {
                                message.setReceiverMembers(groupChat.getMembers());
                                // Extract IDs for API compatibility
                                List<String> receiverIds = new ArrayList<>();
                                for (ChatUser member : groupChat.getMembers()) {
                                    if (member != null && member.getId() != null) {
                                        receiverIds.add(member.getId());
                                    }
                                }
                                message.setReceiverIds(receiverIds);
                            }
                        } else {
                            Log.e(TAG, "Failed to get group info: " + response.code());
                        }

                        // Only send the message after getting group info (success or failure)
                        sendGroupMessageToApi(token, message);
                    }

                    @Override
                    public void onFailure(Call<GroupChat> call, Throwable throwable) {
                        Log.e(TAG, "Failed to get group info: " + throwable.getMessage());
                        // Still proceed with sending the message with existing recipient info
                        sendGroupMessageToApi(token, message);
                    }
                });
    }

    private void sendGroupMessageToApi(String token, GroupMessage message) {
        Call<GroupMessage> call = apiService.sendGroupMessage(token, message);
        call.enqueue(new Callback<GroupMessage>() {
            @Override
            public void onResponse(Call<GroupMessage> call, Response<GroupMessage> response) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }

                if (response.isSuccessful() && response.body() != null) {
                    // Reload messages to show the updated group chat
                    loadGroupMessagesFromApi(contactId, isGroupChat);
                } else {
                    Log.e(TAG, "Failed to send group message: " + response.code() + " - " + response.message());
                    showError("Failed to send message: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<GroupMessage> call, Throwable t) {
                if (progressBar != null) {
                    progressBar.setVisibility(View.GONE);
                }
                Log.e(TAG, "API call failed: " + t.getMessage(), t);
                showError("Connection error: " + t.getMessage());
            }
        });
    }

    private void scrollToBottom() {
        try {
            if (adapter != null && recyclerView != null && adapter.getItemCount() > 0) {
                recyclerView.post(() -> {
                    try {
                        recyclerView.smoothScrollToPosition(adapter.getItemCount() - 1);
                    } catch (Exception e) {
                        Log.e(TAG, "Error scrolling to bottom", e);
                    }
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in scrollToBottom", e);
        }
    }

    private void showError(String message) {
        try {
            if (message != null && !message.trim().isEmpty()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                Log.e(TAG, "Error shown to user: " + message);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error showing error message: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onDestroy() {
        try {
            // Clean up resources
            selectedFileData = null;
            if (filteredMessages != null) {
                filteredMessages.clear();
            }
            if (groupMessages != null) {
                groupMessages.clear();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onDestroy", e);
        }
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        try {
            // Hide progress bar if visible
            if (progressBar != null) {
                progressBar.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onPause", e);
        }
        super.onPause();
    }
}