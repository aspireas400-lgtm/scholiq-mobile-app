package com.scholiq.activity.common.notificationactivity;

import static com.scholiq.utils.SharedService.getMasterDataFromSharedPreferences;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Notification;
import com.scholiq.dto.Section;
import com.scholiq.dto.Subject;
import com.scholiq.utils.SharedService;

import org.apache.commons.lang3.StringUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class NotificationCreation extends AppCompatActivity {

    private TextInputEditText notificationTitle, notificationMessage, eventStartDate, eventEndDate;
    private SwitchMaterial isHalfDay;
    private MaterialButton saveNotificationButton;
    private AutoCompleteTextView notificationTypeSpinner, classNameSpinner, sectionSpinner;
    private TextInputLayout classNameLayout, sectionLayout;
    private Map<String, List<String>> classSectionsMap;
    private List<String> subjects = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private final Calendar calendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_creation);

        initializeUI();
        initializeClassSectionData();
        setupNotificationTypeSpinner();
        setupClassNameSpinner();
        setupSectionSpinner();
        setupDatePickers();
        setupSaveButton();
    }

    private void initializeUI() {
        notificationTitle = findViewById(R.id.notificationTitle);
        notificationMessage = findViewById(R.id.notificationMessage);
        eventStartDate = findViewById(R.id.eventStartDate);
        eventEndDate = findViewById(R.id.eventEndDate);
        isHalfDay = findViewById(R.id.isHalfDay);
        saveNotificationButton = findViewById(R.id.saveNotificationButton);
        notificationTypeSpinner = findViewById(R.id.notificationTypeSpinner);
        classNameSpinner = findViewById(R.id.classNameSpinner);
        sectionSpinner = findViewById(R.id.sectionSpinner);
        classNameLayout = findViewById(R.id.classNameLayout);
        sectionLayout = findViewById(R.id.sectionLayout);
    }

    private void setupNotificationTypeSpinner() {
        ArrayAdapter<CharSequence> typeAdapter = ArrayAdapter.createFromResource(this,
                R.array.notification_type_options, R.layout.dropdown_menu_popup_item);
        notificationTypeSpinner.setAdapter(typeAdapter);

        notificationTypeSpinner.setOnItemClickListener((parent, view, position, id) -> {
            String selectedType = (String) parent.getItemAtPosition(position);
            boolean isStudent = "Student".equals(selectedType);
            classNameLayout.setVisibility(isStudent ? View.VISIBLE : View.GONE);
            sectionLayout.setVisibility(isStudent ? View.VISIBLE : View.GONE);
        });
    }

    private void setupClassNameSpinner() {
        List<String> classes = new ArrayList<>(classSectionsMap != null ? 
            new TreeSet<>(classSectionsMap.keySet()) : new ArrayList<>());
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(this,
                R.layout.dropdown_menu_popup_item, classes);
        classNameSpinner.setAdapter(classAdapter);
    }

    private void setupSectionSpinner() {
        ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(this,
                R.layout.dropdown_menu_popup_item, new ArrayList<>());
        sectionSpinner.setAdapter(sectionAdapter);

        classNameSpinner.setOnItemClickListener((parent, view, position, id) -> {
            String selectedClass = (String) parent.getItemAtPosition(position);
            if (selectedClass != null && classSectionsMap.containsKey(selectedClass)) {
                List<String> sections = classSectionsMap.get(selectedClass);
                sectionAdapter.clear();
                sectionAdapter.addAll(sections);
                sectionAdapter.notifyDataSetChanged();
            }
        });
    }

    private void setupDatePickers() {
        DatePickerDialog.OnDateSetListener startDateListener = (view, year, month, day) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, day);
            eventStartDate.setText(dateFormat.format(calendar.getTime()));
        };

        DatePickerDialog.OnDateSetListener endDateListener = (view, year, month, day) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, day);
            eventEndDate.setText(dateFormat.format(calendar.getTime()));
        };

        eventStartDate.setOnClickListener(v -> showDatePicker(startDateListener));
        eventEndDate.setOnClickListener(v -> showDatePicker(endDateListener));
    }

    private void showDatePicker(DatePickerDialog.OnDateSetListener listener) {
        DatePickerDialog datePickerDialog = new DatePickerDialog(this, listener,
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    private void setupSaveButton() {
        saveNotificationButton.setOnClickListener(v -> validateAndSaveNotification());
    }

    private void validateAndSaveNotification() {
        if (validateInputs()) {
            saveNotification();
        }
    }

    private boolean validateInputs() {
        boolean isValid = true;

        if (StringUtils.isEmpty(notificationTitle.getText())) {
            notificationTitle.setError("Title is required");
            isValid = false;
        }

        if (StringUtils.isEmpty(notificationMessage.getText())) {
            notificationMessage.setError("Message is required");
            isValid = false;
        }

        if (StringUtils.isEmpty(notificationTypeSpinner.getText())) {
            notificationTypeSpinner.setError("Please select a notification type");
            isValid = false;
        }

        if ("Student".equals(notificationTypeSpinner.getText().toString())) {
            if (StringUtils.isEmpty(classNameSpinner.getText())) {
                classNameSpinner.setError("Please select a class");
                isValid = false;
            }
            if (StringUtils.isEmpty(sectionSpinner.getText())) {
                sectionSpinner.setError("Please select a section");
                isValid = false;
            }
        }

        return isValid;
    }

    private void saveNotification() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService notificationApi = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        Notification notification = new Notification();
        notification.setSchoolId(homeUser.getSchoolId());
        notification.setSession(homeUser.getSession());
        notification.setTitle(notificationTitle.getText().toString());
        notification.setMessage(notificationMessage.getText().toString());
        notification.setType(notificationTypeSpinner.getText().toString());
        notification.setClassName(classNameSpinner.getText().toString());
        notification.setSection(sectionSpinner.getText().toString());
        notification.setCreatedBy(homeUser.getName());
        notification.setEventStartDate(eventStartDate.getText().toString());
        notification.setEventEndDate(eventEndDate.getText().toString());
        notification.setHalfDay(isHalfDay.isChecked());

        saveNotificationButton.setEnabled(false);
        notificationApi.saveNotification(notification, token).enqueue(new Callback<Notification>() {
            @Override
            public void onResponse(Call<Notification> call, Response<Notification> response) {
                saveNotificationButton.setEnabled(true);
                if (response.isSuccessful()) {
                    Toast.makeText(NotificationCreation.this, 
                        "Notification created successfully!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(NotificationCreation.this, ViewNotification.class);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(NotificationCreation.this, 
                        "Failed to create notification", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Notification> call, Throwable t) {
                saveNotificationButton.setEnabled(true);
                Toast.makeText(NotificationCreation.this, 
                    "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = getMasterDataFromSharedPreferences(this);

        if (masterData == null) {
            Toast.makeText(this, "No master data found.", Toast.LENGTH_SHORT).show();
            return;
        }

        Gson gson = new Gson();
        if (masterData.containsKey("classSections")) {
            String classSectionsJson = gson.toJson(masterData.get("classSections"));
            List<ClassSection> classSections = gson.fromJson(classSectionsJson, 
                new TypeToken<List<ClassSection>>() {}.getType());
            if (classSections != null) {
                for (ClassSection classSection : classSections) {
                    List<String> sectionNames = new ArrayList<>();
                    if (classSection.getSections() != null) {
                        for (Section section : classSection.getSections()) {
                            if (!StringUtils.isEmpty(section.getName())) {
                                sectionNames.add(section.getName());
                            }
                        }
                    }
                    classSectionsMap.put(classSection.getName(), sectionNames);
                }
            }
        }

        if (masterData.containsKey("subjects")) {
            String subjectJson = gson.toJson(masterData.get("subjects"));
            List<Subject> subjectList = gson.fromJson(subjectJson, 
                new TypeToken<List<Subject>>() {}.getType());
            if (subjectList != null) {
                for (Subject subject : subjectList) {
                    if (!StringUtils.isEmpty(subject.getName())) {
                        subjects.add(subject.getName());
                    }
                }
            }
        }
    }
}
