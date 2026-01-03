package com.scholiq.utils;

import static android.content.Context.MODE_PRIVATE;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.dto.DailyTask;
import com.scholiq.dto.EmailAddress;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.MessageEntity;
import com.scholiq.dto.SchoolDetails;
import com.scholiq.dto.StudyMaterial;
import com.scholiq.dto.chat.ChatMessage;
import com.scholiq.dto.chat.GroupChat;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SharedService {
    private static Gson gson = new Gson();
    private static final String PREFS_NAME = "MyAppPrefs";

    public static void saveInboxEmailToSharedPreferences(Context context, List<MessageEntity> sessionData) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String sessionJson = gson.toJson(sessionData);
        editor.putString("emailInbox", sessionJson);
        editor.apply();
    }
    public static void saveToSharedPreferences(Context context, String key, List<StudyMaterial> data) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        String json = gson.toJson(data);
        editor.putString(key, json);
        editor.apply();
    }
    public static List<StudyMaterial> getListFromSharedPreferences(Context context, String key) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        String json = sharedPreferences.getString(key, null);
        if (json != null) {
            Type listType = new TypeToken<List<StudyMaterial>>() {
            }.getType();
            return gson.fromJson(json, listType);
        }
        return null;
    }
    public static void saveToSharedPreferences(Context context, String key, Map<String, List<StudyMaterial>> data) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String json = gson.toJson(data);
        editor.putString(key, json);
        editor.apply();
    }
    public static Map<String, List<StudyMaterial>> getFromSharedPreferences(Context context, String key) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE);
        String json = sharedPreferences.getString(key, null);
        if (json != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<Map<String, List<StudyMaterial>>>() {
            }.getType();
            return gson.fromJson(json, type);
        }
        return new HashMap<>(); // Return an empty map instead of null to avoid null checks
    }
    public static void setLocaleLanguage(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String selectedLanguage = sharedPreferences.getString("language", "en"); // Default to English
        Locale locale = new Locale(selectedLanguage);
        Locale.setDefault(locale);
        Configuration config = context.getResources().getConfiguration();
        config.setLocale(locale);
        context.getResources().updateConfiguration(config, context.getResources().getDisplayMetrics());
    }
    public static List<EmailAddress> getEmailAddressesFromSharedPreferences(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String emailJson = sharedPreferences.getString("emailAddress", null);
        if (emailJson != null) {
            Gson gson = new Gson();
            Type emailListType = new TypeToken<List<EmailAddress>>() {
            }.getType();
            return gson.fromJson(emailJson, emailListType);
        } else {
            return null;
        }
    }
    public static List<MessageEntity> getEmailInboxFromSharedPreferences(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String emailJson = sharedPreferences.getString("emailInbox", null);

        if (emailJson != null) {
            Gson gson = new Gson();
            Type emailListType = new TypeToken<List<MessageEntity>>() {
            }.getType();
            return gson.fromJson(emailJson, emailListType); // Correctly deserialize List<EmailAddress>
        } else {
            return null; // or handle the case when no email addresses are found
        }
    }
    public static Map<String, Object> getMasterDataFromSharedPreferences(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String masterDataJson = sharedPreferences.getString("masterData", null);

        if (masterDataJson != null) {
            Gson gson = new Gson();
            Type mapType = new TypeToken<Map<String, Object>>() {
            }.getType();
            return gson.fromJson(masterDataJson, mapType); // Correctly deserialize Map<String, Object>
        } else {
            return null; // or handle the case when no master data is found
        }
    }
    public static HomeUser getUserDetailsFromSharedPreferences(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String userJson = sharedPreferences.getString("homeUser", null);

        if (userJson != null) {
            return gson.fromJson(userJson, HomeUser.class);
        } else {
            return null; // or handle the case when no user details are found
        }
    }
    public static void saveUserDetailsToSharedPreferences(Context context, HomeUser userDetails) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        String userJson = gson.toJson(userDetails);
        editor.putString("homeUser", userJson);
        editor.apply();
    }
    public static String getTokenFromSharedPreferences(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String token = sharedPreferences.getString("token", null);
        return token;
    }
    public static String getAuthToken(Context context) {
        return SharedService.getTokenFromSharedPreferences(context);
    }
    public static void saveEmailInboxToSharedPreferences(Context context, List<MessageEntity> sentMailList) {
        // Get shared preferences
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE);
        // Create an editor to modify the preferences
        SharedPreferences.Editor editor = sharedPreferences.edit();
        // Convert the sentMailList to JSON using Gson
        Gson gson = new Gson();
        String sentMailJson = gson.toJson(sentMailList);
        // Save the serialized list of sent mails in the preferences with the key "sentMailList"
        editor.putString("sentMailList", sentMailJson);
        // Apply the changes
        editor.apply();
    }
    public static DailyTask getDailyTask(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        String json = sharedPreferences.getString("dailyTask", null);
        if (json != null) {
            Gson gson = new Gson();
            return gson.fromJson(json, DailyTask.class);
        } else {
            return null;
        }
    }
    public static void saveDailyTask(Context context, DailyTask dailyTask) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String json = gson.toJson(dailyTask);
        editor.putString("dailyTask", json);
        editor.apply();
    }
    public static void saveChatMessages(Context context, List<ChatMessage> chatMessageList) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        String json = gson.toJson(chatMessageList);
        editor.putString("chatMessages", json);
        editor.apply();
    }
    public static List<ChatMessage> getChatMessages(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        String json = sharedPreferences.getString("chatMessages", null);
        if (json != null) {
            Type type = new TypeToken<List<ChatMessage>>() {
            }.getType();
            return gson.fromJson(json, type);
        }
        return java.util.Collections.emptyList();
    }
    public static void saveGroupChatMessages(Context context, List<GroupChat> groups) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        String json = gson.toJson(groups);
        editor.putString("groupChatMessages", json);
        editor.apply();
    }
    public static List<GroupChat> getGroupChatMessages(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        String json = sharedPreferences.getString("groupChatMessages", null);
        if (json != null) {
            Type type = new TypeToken<List<GroupChat>>() {
            }.getType();
            return gson.fromJson(json, type);
        }
        return java.util.Collections.emptyList();
    }
    public static List<SchoolDetails> getSchoolDetailsFromSharedPreferences(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String schoolJson = sharedPreferences.getString("schoolDetails", null);
        if (schoolJson != null) {
            Type type = new TypeToken<List<SchoolDetails>>() {
            }.getType();
            return gson.fromJson(schoolJson, type);
        }
        return java.util.Collections.emptyList();
    }
    public static void saveTokenToSharedPreferences(Context context, String token) {
        SharedPreferences sharedPreferences = context.getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("token", token);
        editor.apply();
    }
}
