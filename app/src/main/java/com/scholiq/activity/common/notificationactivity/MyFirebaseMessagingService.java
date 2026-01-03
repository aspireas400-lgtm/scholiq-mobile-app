package com.scholiq.activity.common.notificationactivity;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.scholiq.R;
import com.scholiq.SplashActivity;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.db.HomeUserDatabaseHelper;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.TokenRequest;
import com.scholiq.utils.SharedService;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Retrofit;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "MyFirebaseMsgService"; // Updated tag
    private static final String CHANNEL_ID = "default_channel";
    HomeUser homeUser = null;
    private ApiService apiService;

    @Override
    public void onCreate() {
        super.onCreate();

        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        FirebaseMessaging.getInstance().subscribeToTopic("global_notifications")
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Subscribed to global_notifications topic successfully.");
                    } else {
                        Log.e(TAG, "Failed to subscribe to global_notifications topic.");
                    }
                });
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        Log.d(TAG, "Message received: " + remoteMessage.getData());
        // Check if user is logged in before processing notification
        HomeUser homeUser = getUserDetailsFromDatabase();
        if (homeUser == null) {
            Log.d(TAG, "User not logged in. Ignoring notification.");
            return;
        }
        Map<String, String> data = remoteMessage.getData();
        if (data.isEmpty()) {
            Log.e(TAG, "No data found in the notification message.");
            return;
        }
        // Process mandatory fields
        String title = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            title = data.getOrDefault("title", "No Title");
        }
        String body = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            body = data.getOrDefault("body", "No Content");
        }
        // Optional fields
        String schoolId = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            schoolId = data.getOrDefault("schoolId", "N/A");
        }
        String session = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            session = data.getOrDefault("session", "N/A");
        }
        String createDateTime = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            createDateTime = data.getOrDefault("createDateTime", "N/A");
        }
        String type = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            type = data.getOrDefault("type", "N/A");
        }
        String createdBy = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            createdBy = data.getOrDefault("createdBy", "N/A");
        }
        String className = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            className = data.getOrDefault("className", "N/A");
        }
        String section = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            section = data.getOrDefault("section", "N/A");
        }
        String eventStartDate = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            eventStartDate = data.getOrDefault("eventStartDate", "N/A");
        }
        String eventEndDate = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            eventEndDate = data.getOrDefault("eventEndDate", "N/A");
        }
        String isHalfDay = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            isHalfDay = data.getOrDefault("isHalfDay", "N/A");
        }
        HomeUser usesar = getUserDetailsFromDatabase();
        if (homeUser != null) {
            String homeUserType = homeUser.getTableName();
            Long homeUserSchoolId = homeUser.getSchoolId();
            String homeUserSchoolIds = null;
            if (homeUser.getSchoolId() > 0) {
                homeUserSchoolIds = String.valueOf(homeUserSchoolId);
            }
            if (schoolId.equals(homeUserSchoolIds) && session.equals(homeUser.getSession())) {
                boolean shouldShowNotification = false;
                if ("all".equalsIgnoreCase(type.toLowerCase())) {
                    shouldShowNotification = true; // Show to everyone
                } else if (type.toLowerCase().equals(homeUserType.toLowerCase()) && type.toLowerCase().equals("staff")) {
                    shouldShowNotification = true; // Show only to staff
                } else if (type.toLowerCase().equals(homeUserType.toLowerCase()) && type.toLowerCase().equals("student")) {
                    if (className.equalsIgnoreCase(homeUser.getClassName()) &&
                            section.equalsIgnoreCase(homeUser.getSection())) {
                        shouldShowNotification = true; // Show only to the matching student
                    } else if (className.equalsIgnoreCase(homeUser.getClassName())) {
                        shouldShowNotification = true;
                    }
                }
                if (shouldShowNotification) {
                    showNotification(title, body);
                } else {
                    Log.d(TAG, "Notification type does not match user role. Ignoring.");
                }
            }
        }

        // Log all fields for debugging
        Log.d(TAG, "Notification Details:");
        Log.d(TAG, "School ID: " + schoolId);
        Log.d(TAG, "Session: " + session);
        Log.d(TAG, "Create DateTime: " + createDateTime);
        Log.d(TAG, "Type: " + type);
        Log.d(TAG, "Created By: " + createdBy);
        Log.d(TAG, "Class Name: " + className);
        Log.d(TAG, "Section: " + section);
        Log.d(TAG, "Event Start Date: " + eventStartDate);
        Log.d(TAG, "Event End Date: " + eventEndDate);
        Log.d(TAG, "Is Half Day: " + isHalfDay);
    }

    private HomeUser getUserDetailsFromDatabase() {
        HomeUserDatabaseHelper dbHelper = new HomeUserDatabaseHelper(this);
        HomeUser user = dbHelper.getUser();
        if (user != null) {
            Log.d("Database", "User details retrieved: " + user.toString());
        } else {
            Log.d("Database", "No user details found in the database.");
        }
        return user;
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "New FCM Token: " + token);
        // Optionally send the token to your backend if needed
        storeTokenLocally(token);
    }

    private void sendTokenToServer(String token, HomeUser homeUser, String bearerToken) {
        if (homeUser == null) {
            Log.d(TAG, "HomeUser is null, cannot send token to server.");
            return;
        } else {
            TokenRequest tokenRequest = new TokenRequest();
            tokenRequest.setFcmToken(token);
            tokenRequest.setDeviceId(getUniqueDeviceId());

            // Core User Information
            tokenRequest.setUserId(homeUser.getUserId());
            tokenRequest.setTableId(homeUser.getTableId());
            tokenRequest.setImageRefId(homeUser.getImageRefId());
            tokenRequest.setName(homeUser.getName());
            tokenRequest.setEmail(homeUser.getEmail());
            tokenRequest.setPhone(homeUser.getPhone());
            tokenRequest.setTableName(homeUser.getTableName());
            tokenRequest.setRole(homeUser.getRole());

            // Authentication fields
            tokenRequest.setPassword(homeUser.getPassword());
            tokenRequest.setTempPassword(homeUser.getTempPassword());
            tokenRequest.setLoginUserId(homeUser.getLoginUserId());

            // School and Session Information
            tokenRequest.setSchoolId(homeUser.getSchoolId());
            tokenRequest.setSession(homeUser.getSession());
            tokenRequest.setCreatedUserId(homeUser.getCreatedUserId());

            // Staff Information
            tokenRequest.setCtClassName(homeUser.getCtClassName());
            tokenRequest.setCtSectionName(homeUser.getCtSectionName());
            tokenRequest.setClassTeacher(homeUser.isClassTeacher());

            // Student Information
            tokenRequest.setRollNo(homeUser.getRollNo());
            tokenRequest.setAdmissionNo(homeUser.getAdmissionNo());
            tokenRequest.setClassName(homeUser.getClassName());
            tokenRequest.setSection(homeUser.getSection());

            // Transport/Vehicle Information
            tokenRequest.setVehicleDriver(homeUser.isVehicleDriver());
            tokenRequest.setVehicleCoDriver(homeUser.isVehicleCoDriver());
            tokenRequest.setVehicleUser(homeUser.isVehicleUser());
            tokenRequest.setPickUpLocation(homeUser.getPickUpLocation());
            tokenRequest.setPickUpLatitude(homeUser.getPickUpLatitude());
            tokenRequest.setPickUpLongitude(homeUser.getPickUpLongitude());
            tokenRequest.setDropLocation(homeUser.getDropLocation());
            tokenRequest.setDropLatitude(homeUser.getDropLatitude());
            tokenRequest.setDropLongitude(homeUser.getDropLongitude());
            tokenRequest.setVehiclePrice(homeUser.getVehiclePrice());
            tokenRequest.setVehicleId(homeUser.getVehicleId());
            tokenRequest.setVehicleType(homeUser.getVehicleType());
            tokenRequest.setVehicleName(homeUser.getVehicleName());

            try {
                Call<Void> call = apiService.sendTokenToBackend(bearerToken, tokenRequest);
                call.enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull retrofit2.Response<Void> response) {
                        if (response.isSuccessful()) {
                            Log.d(TAG, "Token sent to server successfully.");
                        } else {
                            Log.e(TAG, "Failed to send token to server: " + response.message());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                        Log.e(TAG, "Error sending token to server: " + t.getMessage());
                    }
                });
            } catch (Exception e) {
                Log.d(TAG, "Error sending token to server: " + e.getMessage());
            }
        }
    }

    private String getUniqueDeviceId() {
        String deviceId = null;
        try {
            deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
            deviceId = Build.SERIAL + Build.MANUFACTURER + Build.MODEL;
        } catch (Exception e) {
            // If that fails too, generate a random UUID
            deviceId = java.util.UUID.randomUUID().toString();
        }
        return deviceId;
    }

    private void storeTokenLocally(String token) {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("fcm_token", token);
        editor.apply();
    }

    public static void sendPendingTokenToServer(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE);
        String token = prefs.getString("fcm_token", null);
        String bearerToken = SharedService.getAuthToken(context);

        if (token != null) {
            HomeUserDatabaseHelper dbHelper = new HomeUserDatabaseHelper(context);
            HomeUser homeUser = dbHelper.getUser();

            if (homeUser != null) {
                // Create service instance to send token
                MyFirebaseMessagingService service = new MyFirebaseMessagingService();
                service.apiService = RetrofitClient.getClient().create(ApiService.class);
                service.sendTokenToServer(token, homeUser, bearerToken);
            }
        }
    }

    private void showNotification(String title, String body) {
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Default Channel", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Default notification channel for the app");
            notificationManager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(this, SplashActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        notificationManager.notify(0, notificationBuilder.build());
    }
}
