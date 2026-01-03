package com.scholiq.activity.common.message.chat;

import android.app.Dialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.scholiq.R;
import com.scholiq.activity.common.message.chat.dto.Contact;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.SchoolDetails;
import com.scholiq.dto.chat.ChatMessage;
import com.scholiq.dto.chat.ChatUser;
import com.scholiq.dto.chat.GroupChat;
import com.scholiq.utils.SharedService;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ChatListActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ContactsAdapter adapter;
    private ProgressBar progressBar;
    private ApiService apiService;
    private HomeUser homeUser;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ExecutorService executorService;
    private Handler mainHandler;

    private List<ChatMessage> allMessages = new ArrayList<>();
    private List<GroupChat> allGroups = new ArrayList<>();
    private List<SchoolDetails> schoolDetailsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        schoolDetailsList = SharedService.getSchoolDetailsFromSharedPreferences(this);
        initViews();
        setupRecyclerView();
        initExecutorService();
        setupCreateButton();
        loadContacts();
    }

    private void setupCreateButton() {
        ImageButton btnCreate = findViewById(R.id.btnCreate);
        btnCreate.setOnClickListener(v -> showCreateMenu());
    }

    private void initViews() {
        recyclerView = findViewById(R.id.chatRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        swipeRefreshLayout.setOnRefreshListener(() -> {
            adapter.clearContacts();
            loadContacts();
        });
        swipeRefreshLayout.setColorSchemeResources(
                R.color.colorPrimary,
                android.R.color.holo_green_dark,
                android.R.color.holo_orange_dark,
                android.R.color.holo_blue_dark
        );
        progressBar.setVisibility(View.GONE);
        swipeRefreshLayout.setRefreshing(false);
    }

    private void setupRecyclerView() {
        adapter = new ContactsAdapter(this);
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
    }

    private void initExecutorService() {
        executorService = Executors.newFixedThreadPool(2);
        mainHandler = new Handler(Looper.getMainLooper());
    }

    private void loadContacts() {
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        if (homeUser == null) {
            showError("User not logged in");
            finishLoading();
            return;
        }
        String token = SharedService.getAuthToken(this);
        if (token == null || token.isEmpty()) {
            showError("Authentication token missing");
            finishLoading();
            return;
        }
        progressBar.setVisibility(View.VISIBLE);
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
        allMessages.clear();
        allGroups.clear();
        // Use ExecutorService to make both API calls concurrently
        loadDataConcurrently(token);
    }

    private void loadDataConcurrently(String token) {
        CountDownLatch latch = new CountDownLatch(2);
        AtomicReference<List<ChatMessage>> messagesRef = new AtomicReference<>(new ArrayList<>());
        AtomicReference<List<GroupChat>> groupsRef = new AtomicReference<>(new ArrayList<>());
        AtomicReference<String> errorRef = new AtomicReference<>("");

        // Execute messages API call
        executorService.execute(() -> {
            try {
                Call<List<ChatMessage>> messagesCall = apiService.getAllMessages(
                        token,
                        String.valueOf(homeUser.getTableId()),
                        homeUser.getName(),
                        String.valueOf(homeUser.getSchoolId()),
                        homeUser.getSession(),
                        homeUser.getClassName(),
                        homeUser.getSection()
                );

                Response<List<ChatMessage>> messagesResponse = messagesCall.execute();

                if (messagesResponse.isSuccessful() && messagesResponse.body() != null) {
                    messagesRef.set(messagesResponse.body());

                    // Save messages in background
                    if (!messagesRef.get().isEmpty()) {
                        SharedService.saveChatMessages(ChatListActivity.this, messagesRef.get());
                    }
                } else {
                    errorRef.compareAndSet("", "Failed to load messages");
                }
            } catch (Exception e) {
                String errorMessage = "Unable to fetch messages: " +
                        (e.getMessage() != null ? e.getMessage() : "Unknown error");
                errorRef.compareAndSet("", errorMessage);
            } finally {
                latch.countDown();
            }
        });

        // Execute groups API call
        executorService.execute(() -> {
            try {
                Call<List<GroupChat>> groupsCall = apiService.getGroups(
                        token,
                        String.valueOf(homeUser.getTableId()),
                        homeUser.getName(),
                        String.valueOf(homeUser.getSchoolId()),
                        homeUser.getSession(),
                        homeUser.getClassName(),
                        homeUser.getSection()
                );

                Response<List<GroupChat>> groupsResponse = groupsCall.execute();

                if (groupsResponse.isSuccessful() && groupsResponse.body() != null) {
                    groupsRef.set(groupsResponse.body());

                    // Save groups in background
                    if (!groupsRef.get().isEmpty()) {
                        SharedService.saveGroupChatMessages(ChatListActivity.this, groupsRef.get());
                    }
                } else {
                    errorRef.compareAndSet("", "Failed to load group chats");
                }
            } catch (Exception e) {
                String errorMessage = "Unable to fetch group chats: " +
                        (e.getMessage() != null ? e.getMessage() : "Unknown error");
                errorRef.compareAndSet("", errorMessage);
            } finally {
                latch.countDown();
            }
        });

        // Wait for both API calls to complete and process results
        executorService.execute(() -> {
            try {
                latch.await(); // Wait for both API calls to complete

                // Update the class variables with the results
                allMessages = messagesRef.get();
                allGroups = groupsRef.get();

                // Switch back to main thread for UI updates
                mainHandler.post(() -> {
                    // Show error if any occurred
                    String error = errorRef.get();
                    if (!error.isEmpty()) {
                        showError(error);
                    }

                    // Process contacts regardless of API call success/failure
                    processAllContacts();
                    finishLoading();
                });

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                mainHandler.post(() -> {
                    showError("Loading interrupted");
                    finishLoading();
                });
            }
        });
    }

    private void processAllContacts() {
        Map<String, Contact> contactsMap = new HashMap<>();

// Sort messages by timestamp in descending order (latest first)
        allMessages.sort((m1, m2) -> {
            // Handle null values safely
            if (m1.getTimestamp() == null && m2.getTimestamp() == null) return 0;
            if (m1.getTimestamp() == null) return 1;  // null values go to end
            if (m2.getTimestamp() == null) return -1;

            // Compare timestamps - reverse order for descending sort
            return m1.getTimestamp().compareTo(m2.getTimestamp());
        });
        // Process messages to create contacts
        for (ChatMessage message : allMessages) {
            String otherUserId = "";
            String otherUserName = "";
            ChatUser senderChatUser = message.getSender();
            ChatUser receiverChatUser = message.getReceiver();

            if (senderChatUser != null && receiverChatUser != null) {
                if (senderChatUser.getName().equalsIgnoreCase(homeUser.getName())
                        && senderChatUser.getSchoolId().equals(String.valueOf(homeUser.getSchoolId()))
                        && senderChatUser.getSession().equals(homeUser.getSession())
                        && senderChatUser.getClassName().equals(homeUser.getClassName() == null ? "" : homeUser.getClassName())
                        && senderChatUser.getSection().equals(homeUser.getSection() == null ? "" : homeUser.getSection())) {

                    otherUserId = receiverChatUser.getId() + "|" + receiverChatUser.getName() + "|" +
                            receiverChatUser.getSchoolId() + "|" + receiverChatUser.getSession() + "|" +
                            receiverChatUser.getClassName() + "|" + receiverChatUser.getSection();
                    otherUserName = receiverChatUser.getName();

                } else if (receiverChatUser.getName().equalsIgnoreCase(homeUser.getName())
                        && receiverChatUser.getSchoolId().equals(String.valueOf(homeUser.getSchoolId()))
                        && receiverChatUser.getSession().equals(homeUser.getSession())
                        && receiverChatUser.getClassName().equals(homeUser.getClassName() == null ? "" : homeUser.getClassName())
                        && receiverChatUser.getSection().equals(homeUser.getSection() == null ? "" : homeUser.getSection())) {

                    otherUserId = senderChatUser.getId() + "|" + senderChatUser.getName() + "|" +
                            senderChatUser.getSchoolId() + "|" + senderChatUser.getSession() + "|" +
                            senderChatUser.getClassName() + "|" + senderChatUser.getSection();
                    otherUserName = senderChatUser.getName();
                }

                if (!otherUserId.isEmpty()) {
                    Contact contact = contactsMap.getOrDefault(otherUserId, new Contact());
                    contact.setId(otherUserId);
                    contact.setName(otherUserName);
                    contact.setLastMessage(message.getText());
                    contact.setLastMessageTime(message.getTimestamp());
                    contact.setIsGroupChat("N");
                    contactsMap.put(otherUserId, contact);
                }
            }
        }

        // Process groups to create contacts
        allGroups.sort((g1, g2) -> {
            // Handle null values safely
            if (g1.getCreatedAt() == null && g2.getCreatedAt() == null) return 0;
            if (g1.getCreatedAt() == null) return 1;  // null values go to end
            if (g2.getCreatedAt() == null) return -1;

            // Compare timestamps - reverse order for descending sort
            return g2.getCreatedAt().compareTo(g1.getCreatedAt());
        });

// Process sorted groups
        for (GroupChat group : allGroups) {
            Contact contact = new Contact();
            contact.setId(group.getId());
            contact.setName(group.getName());
            contact.setLastMessage("Group chat");
            contact.setLastMessageTime(group.getCreatedAt());
            contact.setIsGroupChat("Y");
            contactsMap.put(group.getId(), contact);
        }

        // Convert to list and sort by last message time
        List<Contact> contacts = new ArrayList<>(contactsMap.values());
        Collections.sort(contacts, new Comparator<Contact>() {
            @Override
            public int compare(Contact c1, Contact c2) {
                if (c1.getLastMessageTime() == null && c2.getLastMessageTime() == null) return 0;
                if (c1.getLastMessageTime() == null) return 1;
                if (c2.getLastMessageTime() == null) return -1;
                return c2.getLastMessageTime().compareTo(c1.getLastMessageTime());
            }
        });

        adapter.setContacts(contacts);
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void finishLoading() {
        progressBar.setVisibility(View.GONE);
        swipeRefreshLayout.setRefreshing(false);
    }

    private void showCreateMenu() {
        PopupMenu popup = new PopupMenu(this, findViewById(R.id.btnCreate));
        popup.getMenuInflater().inflate(R.menu.menu_chat_create, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.action_create_contact) {
                showCreateContactDialog();
                return true;
            } else if (itemId == R.id.action_create_group) {
                showCreateGroupDialog();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void showCreateContactDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_create_contact);

        EditText searchEditText = dialog.findViewById(R.id.searchEditText);
        RecyclerView userRecyclerView = dialog.findViewById(R.id.userRecyclerView);

        UserAdapter adapter = new UserAdapter(false, (user, isSelected) -> {
            // Start chat with selected user
            startChat(user);
            dialog.dismiss();
        });

        userRecyclerView.setAdapter(adapter);
        userRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter.setUsers(schoolDetailsList);

        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        dialog.show();
    }

    private void showCreateGroupDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_create_group);

        EditText groupNameEditText = dialog.findViewById(R.id.groupNameEditText);
        EditText searchEditText = dialog.findViewById(R.id.searchEditText);
        RecyclerView userRecyclerView = dialog.findViewById(R.id.userRecyclerView);
        Button createGroupButton = dialog.findViewById(R.id.createGroupButton);
        Button cancelButton = dialog.findViewById(R.id.cancelButton);

        // First create the adapter
        UserAdapter adapter = new UserAdapter(true, null);

        // Setup RecyclerView
        userRecyclerView.setAdapter(adapter);
        userRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Set the user data
        adapter.setUsers(schoolDetailsList);

        // Create a method to check and update button state
        Runnable updateButtonState = () -> {
            String groupName = groupNameEditText.getText().toString().trim();
            List<SchoolDetails> selectedUsers = adapter.getSelectedUsers();
            boolean isValid = !groupName.isEmpty() && !selectedUsers.isEmpty();
            createGroupButton.setEnabled(isValid);
            createGroupButton.setAlpha(isValid ? 1.0f : 0.5f);

            // Debug log to check values
            Log.d("GroupDialog", "Group name: '" + groupName + "', Selected users: " + selectedUsers.size() + ", Is valid: " + isValid);
        };

        // Now set the listener after adapter is fully initialized
        adapter.setOnUserSelectedListener((user, isSelected) -> {
            Log.d("GroupDialog", "User selected: " + user.getName() + ", isSelected: " + isSelected);
            updateButtonState.run();
        });

        groupNameEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                Log.d("GroupDialog", "Group name changed: " + s.toString());
                updateButtonState.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        createGroupButton.setOnClickListener(v -> {
            String groupName = groupNameEditText.getText().toString().trim();
            List<SchoolDetails> selectedUsers = adapter.getSelectedUsers();
            if (!groupName.isEmpty() && !selectedUsers.isEmpty()) {
                createGroup(groupName, selectedUsers);
                dialog.dismiss();
            }
        });

        cancelButton.setOnClickListener(v -> dialog.dismiss());

        // Initial button state
        updateButtonState.run();

        dialog.show();
    }

    private void startChat(SchoolDetails user) {
        // Create a contact ID string from user details
        String contactId = user.getId() + "|" + user.getName() + "|" +
                user.getSchoolId() + "|" + user.getSession() + "|" +
                user.getClassName() + "|" + user.getSection();

        // Create a contact object to pass to ChatActivity
        Contact contact = new Contact();
        contact.setId(contactId);
        contact.setName(user.getName());
        contact.setIsGroupChat("N"); // Individual chat

        // Start ChatActivity with the contact
        android.content.Intent intent = new android.content.Intent(this, ChatActivity.class);
        //  intent.putExtra("CONTACT", contact);


        intent.putExtra("contactId", contact.getId());
        intent.putExtra("contactName", contact.getName());
        intent.putExtra("isGroupChat", contact.getIsGroupChat());
        startActivity(intent);
    }

   private void createGroup(String groupName, List<SchoolDetails> members) {
       String token = SharedService.getAuthToken(this);
       if (token == null || token.isEmpty()) {
           showError("Authentication token missing");
           return;
       }

       progressBar.setVisibility(View.VISIBLE);

       List<ChatUser> chatUsers = new ArrayList<>();
       GroupChat groupChat = new GroupChat();
       groupChat.setId("group" + new Random().nextInt(100000000)); // Generate a random ID
       groupChat.setName(groupName);
       groupChat.setGroup(true);
       groupChat.setAvatar(String.valueOf(groupName.charAt(0)));
       groupChat.setCreatedBy(String.valueOf(homeUser.getTableId()));
       groupChat.setSchoolId(String.valueOf(homeUser.getSchoolId()));
       groupChat.setSession(homeUser.getSession());

       for (SchoolDetails member : members) {
           ChatUser chatUser = new ChatUser();
           chatUser.setId(member.getId());
           chatUser.setName(member.getName());
           chatUser.setUsertable(member.getTable());
           chatUser.setSchoolId(member.getSchoolId());
           chatUser.setSession(member.getSession());
           chatUser.setClassName(member.getClassName());
           chatUser.setSection(member.getSection());
           chatUsers.add(chatUser);
       }

       ChatUser currentUser = new ChatUser();
       currentUser.setId(String.valueOf(homeUser.getTableId()));
       currentUser.setName(homeUser.getName());
       currentUser.setUsertable(homeUser.getTableName());
       currentUser.setSchoolId(String.valueOf(homeUser.getSchoolId()));
       currentUser.setSession(homeUser.getSession());
       currentUser.setClassName(homeUser.getClassName());
       currentUser.setSection(homeUser.getSection());
       chatUsers.add(currentUser); // Add current user to the group
       groupChat.setMembers(chatUsers);

       // Make API call to create a group in background
       executorService.execute(() -> {
           Call<GroupChat> createGroupCall = apiService.saveGroupChat(token, groupChat);
           try {
               Response<GroupChat> response = createGroupCall.execute();

               // Switch back to main thread for UI updates
               mainHandler.post(() -> {
                   progressBar.setVisibility(View.GONE);
                   if (response.isSuccessful() && response.body() != null) {
                       GroupChat newGroup = response.body();
                       Contact groupContact = new Contact();
                       groupContact.setId(newGroup.getId());
                       groupContact.setName(newGroup.getName());
                       groupContact.setIsGroupChat("Y");
                       // Open the chat screen for the new group
                       android.content.Intent intent = new android.content.Intent(this, ChatActivity.class);
                       intent.putExtra("contactId", groupContact.getId());
                       intent.putExtra("contactName", groupContact.getName());
                       intent.putExtra("isGroupChat", groupContact.getIsGroupChat());
                       startActivity(intent);
                   } else {
                       showError("Failed to create group chat. Please try again.");
                   }
               });
           } catch (IOException e) {
               mainHandler.post(() -> {
                   progressBar.setVisibility(View.GONE);
                   showError("Network error: " + e.getMessage());
               });
           } catch (Exception e) {
               mainHandler.post(() -> {
                   progressBar.setVisibility(View.GONE);
                   showError("Error creating group: " + e.getMessage());
               });
           }
       });
   }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up ExecutorService
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}