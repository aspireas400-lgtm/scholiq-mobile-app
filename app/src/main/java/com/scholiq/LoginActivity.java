package com.scholiq;

import static com.scholiq.utils.SharedService.saveInboxEmailToSharedPreferences;
import static com.scholiq.utils.SharedService.setLocaleLanguage;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.scholiq.activity.admin.AdminHomeActivity;
import com.scholiq.activity.common.notificationactivity.MyFirebaseMessagingService;
import com.scholiq.activity.staff.StaffHomeActivity;
import com.scholiq.activity.student.StudentHomeActivity;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.db.DatabaseHelper;
import com.scholiq.db.HomeUserDatabaseHelper;
import com.scholiq.dto.EmailAddress;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.LoginRequest;
import com.scholiq.dto.LoginResponse;
import com.scholiq.dto.MessageEntity;
import com.scholiq.dto.SchoolDetails;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private MaterialButton loginButton;
    private ApiService apiService;
    private ProgressBar progressBar;
    private CardView loginCard;
    DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setLocaleLanguage(this);
        dbHelper = new DatabaseHelper(LoginActivity.this);
        setContentView(R.layout.activity_login);
        
        initializeViews();
        setupLoginButton();
        loadSavedCredentials();
        animateLoginCard();
    }

    private void initializeViews() {
        progressBar = findViewById(R.id.progressBar);
        loginCard = findViewById(R.id.loginCard);
        emailEditText = findViewById(R.id.editTextEmail);
        passwordEditText = findViewById(R.id.editTextPassword);
        loginButton = findViewById(R.id.buttonLogin);
        
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
    }

    private void animateLoginCard() {
        loginCard.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_up));
    }

    private void setupLoginButton() {
        loginButton.setOnClickListener(v -> {
            String email = emailEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();

            if (validateInput(email, password)) {
                dbHelper.saveUser(email, password);
                attemptLogin(email, password);
            }
        });
    }

    private boolean validateInput(String email, String password) {
        boolean isValid = true;

        if (email.isEmpty()) {
            emailEditText.setError("Email is required");
            isValid = false;
        }

        if (password.isEmpty()) {
            passwordEditText.setError("Password is required");
            isValid = false;
        }

        return isValid;
    }

    private void loadSavedCredentials() {
        Cursor cursor = dbHelper.getUser();
        if (cursor.moveToFirst()) {
            String savedEmail = cursor.getString(cursor.getColumnIndexOrThrow("email"));
            String savedPassword = cursor.getString(cursor.getColumnIndexOrThrow("password"));
            emailEditText.setText(savedEmail);
            passwordEditText.setText(savedPassword);
        }
        cursor.close();
        loadCredentialsFromSharedPreferences();
    }

    private void attemptLogin(String email, String password) {
        LoginRequest loginRequest = new LoginRequest(email, password);
        showProgressBar();
        apiService.login(loginRequest).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                if (response.isSuccessful()) {
                    LoginResponse loginResponse = response.body();
                    Integer loginId = loginResponse.getLoginId();  // Get the loginId from the response
                    String token = loginResponse.getToken(); // Assuming there's a token for Authorization
                    saveCredentialsToSharedPreferences(email, password);
                    fetchUserDetails(loginId, token);
                } else {
                    hideProgressBar();
                    runOnUiThread(() -> showLoginFailedDialog());
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                hideProgressBar();
                runOnUiThread(() -> Toast.makeText(LoginActivity.this, "Login failed. Please try again.", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void fetchUserDetails(int loginId, String token) {
        String bearerToken = "Bearer " + token;
        saveTokenToSharedPreferences(bearerToken);
        apiService.getUserDetails(loginId, bearerToken).enqueue(new Callback<HomeUser>() {
            @Override
            public void onResponse(Call<HomeUser> call, Response<HomeUser> response) {
                if (response.isSuccessful()) {
                    // Handle successful user details fetch
                    HomeUser userDetails = response.body();
                    if (userDetails != null) {
                        saveUserDetailsToSharedPreferences(userDetails);
                        runOnUiThread(() -> {
                            String session = userDetails.getSession();
                            Long schoolId = userDetails.getSchoolId();
                            fetchEmails(schoolId, session, bearerToken);
                            fetchSessionData(schoolId, session, bearerToken);
                            fetchMailInbox(userDetails.getEmail(), userDetails.getSchoolId(), userDetails.getRole(), bearerToken);
                            fetchSchoolSession(userDetails.getSchoolId(), userDetails.getSession(), bearerToken);
                        });
                        setupMenuForRole(userDetails.getRole());
                    }
                } else {
                    runOnUiThread(() -> Toast.makeText(LoginActivity.this, "Failed to fetch user details.", Toast.LENGTH_SHORT).show());
                }
            }

            @Override
            public void onFailure(Call<HomeUser> call, Throwable t) {
                runOnUiThread(() -> Toast.makeText(LoginActivity.this, "Error fetching user details. Please try again.", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void fetchSchoolSession(Long schoolId, String session, String token) {
        Call<List<SchoolDetails>> call = apiService.getSchoolSession(schoolId, session, token);
        call.enqueue(new Callback<List<SchoolDetails>>() {
            @Override
            public void onResponse(Call<List<SchoolDetails>> call, Response<List<SchoolDetails>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<SchoolDetails> schoolSessionData = response.body();
                    if (!schoolSessionData.isEmpty()) {
                        saveSchoolSessionToSharedPreferences(schoolSessionData);
                    }
                }
            }

            @Override
            public void onFailure(Call<List<SchoolDetails>> call, Throwable t) {
                Log.e("SessionService", "Error occurred while fetching school session data", t);
            }
        });
    }

    private void saveSchoolSessionToSharedPreferences(List<SchoolDetails> schoolDetails) {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String sessionJson = gson.toJson(schoolDetails);
        editor.putString("schoolDetails", sessionJson);
        editor.apply();
    }

    private void fetchSessionData(Long schoolId, String session, String bearerToken) {
        apiService.getAllMasterData(schoolId, session, bearerToken).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (response.isSuccessful()) {
                    // Handle successful session data fetch
                    Map<String, Object> sessionData = response.body();
                    // Do something with the session data
                    if (sessionData != null) {
                        saveSessionDataToSharedPreferences(sessionData);
                    }
                } else {
                    runOnUiThread(() ->
                            Toast.makeText(LoginActivity.this, "Failed to fetch session data.", Toast.LENGTH_SHORT).show()
                    );
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                runOnUiThread(() ->
                        Toast.makeText(LoginActivity.this, "Error fetching session data. Please try again.", Toast.LENGTH_SHORT).show()
                );
            }
        });
    }


    private void fetchEmails(Long schoolId, String session, String bearerToken) {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        Call<List<EmailAddress>> call = apiService.getEmails(schoolId, session, bearerToken);
        call.enqueue(new Callback<List<EmailAddress>>() {
            @Override
            public void onResponse(Call<List<EmailAddress>> call, Response<List<EmailAddress>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<EmailAddress> emailAddresses = response.body();
                    if (emailAddresses.size() > 0) {
                        saveEmailAddressesToSharedPreferences(emailAddresses);
                    }
                }
            }

            @Override
            public void onFailure(Call<List<EmailAddress>> call, Throwable t) {
                Toast.makeText(LoginActivity.this, "API call failed: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupMenuForRole(String role) {
        Class<?> targetActivity = null;
        switch (role.toLowerCase()) {
            case "student":
                targetActivity = StudentHomeActivity.class;
                break;
            case "teacher":
            case "staff":
            case "driver":
                targetActivity = StaffHomeActivity.class; // Replace with the Staff Activity
                break;
            case "super_admin":
            case "super admin":
                targetActivity = AdminHomeActivity.class; // Replace with the Staff Activity
                break;
            default:
                Toast.makeText(this, "Unknown role", Toast.LENGTH_SHORT).show();
                return;
        }
        // Send pending FCM token to server after successful login

            MyFirebaseMessagingService.sendPendingTokenToServer(this);


        hideProgressBar();
        Intent intent = new Intent(this, targetActivity);
        startActivity(intent);
        finish(); // Close LoginActivity if navigation is successful
    }

    private void showLoginFailedDialog() {
        new AlertDialog.Builder(LoginActivity.this)
                .setTitle("Login Failed")
                .setMessage("Invalid email or password. Please try again.")
                .setPositiveButton("OK", null)
                .show();
    }


    private void fetchMailInbox(String email, Long schoolId, String role, String token) {
        Call<List<MessageEntity>> call = apiService.getEmailInbox(email, schoolId, role, token);
        call.enqueue(new Callback<List<MessageEntity>>() {
            @Override
            public void onResponse(Call<List<MessageEntity>> call, Response<List<MessageEntity>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<MessageEntity> messageEntities = response.body();
                    if (messageEntities.size() > 0) {
                        for (MessageEntity mail : messageEntities) {
                            if (mail.getAttachmentData() != null && !mail.getAttachmentData().isEmpty()) {
                                byte[] decodedAttachments = Base64.decode(mail.getAttachmentData(), Base64.DEFAULT);
                                mail.setAttachmentsData(decodedAttachments);
                            }
                        }
                        saveInboxEmailToSharedPreferences(LoginActivity.this, messageEntities);
                    }
                }
            }

            @Override
            public void onFailure(Call<List<MessageEntity>> call, Throwable t) {
                Log.e("MailService", "Error occurred while sending mail", t);
            }
        });
    }

    private void loadCredentialsFromSharedPreferences() {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String storedEmail = sharedPreferences.getString("email", null);
        String storedPassword = sharedPreferences.getString("password", null);
        if (storedEmail != null) {
            emailEditText.setText(storedEmail);
        }
        if (storedPassword != null) {
            passwordEditText.setText(storedPassword);
        }
    }

    private void saveCredentialsToSharedPreferences(String email, String password) {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("email", email);
        editor.putString("password", password);  // It's not recommended to store passwords in plaintext for security reasons.
        editor.apply(); // Save the credentials
    }

    private void saveUserDetailsToSharedPreferences(HomeUser userDetails) {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String userJson = gson.toJson(userDetails);
        editor.putString("homeUser", userJson);
        editor.apply();
        //save into save user details to databases
        saveUserDetailsToDatabase(userDetails);
    }

    private void saveUserDetailsToDatabase(HomeUser userDetails) {
        HomeUserDatabaseHelper dbHelper = new HomeUserDatabaseHelper(this);
        try {
            dbHelper.saveUser(userDetails);
        } catch (Exception e) {
            Log.d("Database", "User details saved to database." + e.getMessage());
        }
    }

    private void saveTokenToSharedPreferences(String token) {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("token", token);
        editor.apply(); // Save the token
    }

    private void saveEmailAddressesToSharedPreferences(List<EmailAddress> emailAddresses) {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String sessionJson = gson.toJson(emailAddresses);
        editor.putString("emailAddress", sessionJson);
        editor.apply();
    }

    private void saveSessionDataToSharedPreferences(Map<String, Object> sessionData) {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String sessionJson = gson.toJson(sessionData);
        editor.putString("masterData", sessionJson);
        editor.apply();
    }


    // Method to show the progress bar
    private void showProgressBar() {
        progressBar.setVisibility(View.VISIBLE);
        loginButton.setEnabled(false);
        loginButton.setText(R.string.logging_in);
    }

    // Method to hide the progress bar
    private void hideProgressBar() {
        progressBar.setVisibility(View.GONE);
        loginButton.setEnabled(true);
        loginButton.setText(R.string.btn_login);
    }
}