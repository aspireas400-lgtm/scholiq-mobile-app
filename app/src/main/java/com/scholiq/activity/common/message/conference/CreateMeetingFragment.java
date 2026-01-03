package com.scholiq.activity.common.message.conference;

import static com.scholiq.utils.SharedService.getMasterDataFromSharedPreferences;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Section;
import com.scholiq.dto.Subject;
import com.scholiq.dto.conference.CreateRoomRequest;
import com.scholiq.dto.conference.RoomInfo;
import com.scholiq.utils.SharedService;

import org.apache.commons.lang3.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class CreateMeetingFragment extends Fragment {

    private TextInputEditText editName, editDescription, editStartDate, editEndDate, editRecurringEndDate;
    private CheckBox checkboxRecurring, checkMonday, checkTuesday, checkWednesday;
    private CheckBox checkThursday, checkFriday, checkSaturday, checkSunday;
    private LinearLayout layoutRecurring;
    private Button buttonCreateMeeting;
    private ProgressBar progressCreate;

    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private LocalDate recurringEndDate;
    private ApiService apiService;

    // Format for date and time display
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private HomeUser homeUser = null;
    private Spinner spinnerClassName, spinnerSection;
    private Map<String, List<String>> classSectionsMap;
    private List<String> subjects = new ArrayList<>();
    private ArrayAdapter<String> classAdapter;
    private ArrayAdapter<String> sectionAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_create_meeting, container, false);
        initViews(view);
        initializeClassSectionData();
        homeUser = SharedService.getUserDetailsFromSharedPreferences(getContext());
        setupListeners();
        setupSpinnerAdapters();
        return view;
    }

    private void initViews(View view) {
        editName = view.findViewById(R.id.editName);
        editDescription = view.findViewById(R.id.editDescription);

        spinnerClassName = view.findViewById(R.id.spinnerClassName);
        spinnerSection = view.findViewById(R.id.spinnerSection);
        editStartDate = view.findViewById(R.id.editStartDate);
        editEndDate = view.findViewById(R.id.editEndDate);
        editRecurringEndDate = view.findViewById(R.id.editRecurringEndDate);

        checkboxRecurring = view.findViewById(R.id.checkboxRecurring);
        checkMonday = view.findViewById(R.id.checkMonday);
        checkTuesday = view.findViewById(R.id.checkTuesday);
        checkWednesday = view.findViewById(R.id.checkWednesday);
        checkThursday = view.findViewById(R.id.checkThursday);
        checkFriday = view.findViewById(R.id.checkFriday);
        checkSaturday = view.findViewById(R.id.checkSaturday);
        checkSunday = view.findViewById(R.id.checkSunday);

        layoutRecurring = view.findViewById(R.id.layoutRecurring);
        buttonCreateMeeting = view.findViewById(R.id.buttonCreateMeeting);
        progressCreate = view.findViewById(R.id.progressCreate);
    }

    private void setupSpinnerAdapters() {
        // Setup class spinner adapter
        List<String> classList = classSectionsMap != null ?
                new ArrayList<>(new TreeSet<>(classSectionsMap.keySet())) :
                new ArrayList<>();

        classAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, classList);
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClassName.setAdapter(classAdapter);

        // Initialize empty section adapter
        sectionAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, new ArrayList<>());
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSection.setAdapter(sectionAdapter);

        // Setup class selection listener
        spinnerClassName.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedClass = (String) parent.getItemAtPosition(position);
                updateSectionSpinner(selectedClass);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Clear sections when no class is selected
                sectionAdapter.clear();
                sectionAdapter.notifyDataSetChanged();
            }
        });
    }

    private void updateSectionSpinner(String selectedClass) {
        List<String> sections = classSectionsMap.get(selectedClass);
        if (sections == null) {
            sections = new ArrayList<>();
        }

        sectionAdapter.clear();
        sectionAdapter.addAll(sections);
        sectionAdapter.notifyDataSetChanged();

        // Reset section selection
        spinnerSection.setSelection(0);
    }

    private void setupListeners() {
        // Toggle recurring options visibility
        checkboxRecurring.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutRecurring.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        // Date and time pickers
        editStartDate.setOnClickListener(v -> showDateTimePicker(true));
        editEndDate.setOnClickListener(v -> showDateTimePicker(false));
        editRecurringEndDate.setOnClickListener(v -> showDatePicker());

        // Create meeting button
        buttonCreateMeeting.setOnClickListener(v -> validateAndCreateMeeting());
    }

    private void showDateTimePicker(final boolean isStartDate) {
        final Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(),
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    TimePickerDialog timePickerDialog = new TimePickerDialog(requireContext(),
                            (view1, hourOfDay, minute) -> {
                                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                calendar.set(Calendar.MINUTE, minute);

                                LocalDateTime dateTime = null;
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    dateTime = LocalDateTime.of(
                                            year, month + 1, dayOfMonth, hourOfDay, minute);
                                }

                                if (isStartDate) {
                                    startDateTime = dateTime;
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        editStartDate.setText(dateTime.format(dateTimeFormatter));
                                    }
                                } else {
                                    endDateTime = dateTime;
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        editEndDate.setText(dateTime.format(dateTimeFormatter));
                                    }
                                }
                            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false);
                    timePickerDialog.show();
                }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    private void showDatePicker() {
        final Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(),
                (view, year, month, dayOfMonth) -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        recurringEndDate = LocalDate.of(year, month + 1, dayOfMonth);
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        editRecurringEndDate.setText(recurringEndDate.format(dateFormatter));
                    }
                }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.show();
    }

    private void validateAndCreateMeeting() {
        // Validate input fields
        if (editName.getText().toString().trim().isEmpty() ||
                editStartDate.getText().toString().trim().isEmpty() ||
                editEndDate.getText().toString().trim().isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate spinner selections
        if (spinnerClassName.getSelectedItem() == null) {
            Toast.makeText(requireContext(), "Please select a class", Toast.LENGTH_SHORT).show();
            return;
        }

        if (spinnerSection.getSelectedItem() == null) {
            Toast.makeText(requireContext(), "Please select a section", Toast.LENGTH_SHORT).show();
            return;
        }

        // If recurring is checked, validate recurring options
        if (checkboxRecurring.isChecked()) {
            if (editRecurringEndDate.getText().toString().trim().isEmpty()) {
                Toast.makeText(requireContext(), "Please select an end date for recurring meetings", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!checkMonday.isChecked() && !checkTuesday.isChecked() && !checkWednesday.isChecked() &&
                    !checkThursday.isChecked() && !checkFriday.isChecked() &&
                    !checkSaturday.isChecked() && !checkSunday.isChecked()) {
                Toast.makeText(requireContext(), "Please select at least one day for recurring meetings", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        createMeeting();
    }

    private void createMeeting() {
        progressCreate.setVisibility(View.VISIBLE);
        buttonCreateMeeting.setEnabled(false);

        // Get selected values from spinners
        String selectedClassName = spinnerClassName.getSelectedItem().toString();
        String selectedSection = spinnerSection.getSelectedItem().toString();

        // Create request model
        CreateRoomRequest.Builder requestBuilder = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requestBuilder = new CreateRoomRequest.Builder()
                    .schoolId(homeUser.getSchoolId())
                    .name(editName.getText().toString().trim())
                    .description(editDescription.getText().toString().trim())
                    .session(homeUser.getSession())
                    .className(selectedClassName)
                    .section(selectedSection)
                    .scheduledStartTime(startDateTime.format(DateTimeFormatter.ISO_DATE_TIME))
                    .scheduledEndTime(endDateTime.format(DateTimeFormatter.ISO_DATE_TIME))
                    .active(true)
                    .createdBy(homeUser.getName());
        }

        // Add recurring details if necessary
        if (checkboxRecurring.isChecked()) {
            List<String> days = new ArrayList<>();
            if (checkMonday.isChecked()) days.add("monday");
            if (checkTuesday.isChecked()) days.add("tuesday");
            if (checkWednesday.isChecked()) days.add("wednesday");
            if (checkThursday.isChecked()) days.add("thursday");
            if (checkFriday.isChecked()) days.add("friday");
            if (checkSaturday.isChecked()) days.add("saturday");
            if (checkSunday.isChecked()) days.add("sunday");

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                requestBuilder.recurring(true, days, recurringEndDate.format(DateTimeFormatter.ISO_DATE));
            }
        }

        CreateRoomRequest request = requestBuilder.build();

        // Set up Retrofit with custom converter
        String token = SharedService.getAuthToken(getContext());
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
        Call<RoomInfo> call = apiService.createRoom(request, token);

        call.enqueue(new Callback<RoomInfo>() {
            @Override
            public void onResponse(@NonNull Call<RoomInfo> call, @NonNull Response<RoomInfo> response) {
                progressCreate.setVisibility(View.GONE);
                buttonCreateMeeting.setEnabled(true);

                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(requireContext(), "Meeting created successfully", Toast.LENGTH_LONG).show();
                    resetForm();
                } else {
                    Toast.makeText(requireContext(), "Failed to create meeting: " + response.message(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<RoomInfo> call, @NonNull Throwable t) {
                progressCreate.setVisibility(View.GONE);
                buttonCreateMeeting.setEnabled(true);
                Toast.makeText(requireContext(), "Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void resetForm() {
        editName.setText("");
        editDescription.setText("");
        editStartDate.setText("");
        editEndDate.setText("");
        checkboxRecurring.setChecked(false);
        layoutRecurring.setVisibility(View.GONE);

        // Reset checkboxes
        checkMonday.setChecked(false);
        checkTuesday.setChecked(false);
        checkWednesday.setChecked(false);
        checkThursday.setChecked(false);
        checkFriday.setChecked(false);
        checkSaturday.setChecked(false);
        checkSunday.setChecked(false);

        editRecurringEndDate.setText("");

        // Reset spinners
        if (spinnerClassName.getAdapter().getCount() > 0) {
            spinnerClassName.setSelection(0);
        }
        if (spinnerSection.getAdapter().getCount() > 0) {
            spinnerSection.setSelection(0);
        }

        startDateTime = null;
        endDateTime = null;
        recurringEndDate = null;
    }

    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = getMasterDataFromSharedPreferences(getContext());

        if (masterData == null || !masterData.containsKey("classSections")) {
            Toast.makeText(requireContext(), "No class sections data found.", Toast.LENGTH_SHORT).show();
            return;
        }

        Gson gson = new Gson();
        String classSectionsJson = gson.toJson(masterData.get("classSections"));
        List<ClassSection> classSections = gson.fromJson(classSectionsJson, new TypeToken<List<ClassSection>>() {
        }.getType());

        // Load subjects data
        if (masterData.containsKey("subjects")) {
            String subjectJson = gson.toJson(masterData.get("subjects"));
            List<Subject> subjectList = gson.fromJson(subjectJson, new TypeToken<List<Subject>>() {
            }.getType());

            if (subjectList != null) {
                for (Subject subject : subjectList) {
                    if (subject != null && StringUtils.isNotEmpty(subject.getName())) {
                        subjects.add(subject.getName());
                    }
                }
            }
        }

        // Build class-sections mapping
        if (classSections != null) {
            for (ClassSection classSection : classSections) {
                List<String> sectionNames = new ArrayList<>();
                if (classSection.getSections() != null) {
                    for (Section section : classSection.getSections()) {
                        if (section.getName() != null && !section.getName().isEmpty()) {
                            sectionNames.add(section.getName());
                        }
                    }
                }
                classSectionsMap.put(classSection.getName(), sectionNames);
            }
        }
    }
}