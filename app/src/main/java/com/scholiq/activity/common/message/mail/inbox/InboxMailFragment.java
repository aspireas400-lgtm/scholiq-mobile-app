package com.scholiq.activity.common.message.mail.inbox;

import static com.scholiq.utils.SharedService.getEmailAddressesFromSharedPreferences;
import static com.scholiq.utils.SharedService.getEmailInboxFromSharedPreferences;
import static com.scholiq.utils.SharedService.getMasterDataFromSharedPreferences;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.activity.common.message.mail.sent.SentMailAdapter;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ClassSection;
import com.scholiq.dto.EmailAddress;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Mail;
import com.scholiq.dto.MailResponse;
import com.scholiq.dto.MessageEntity;
import com.scholiq.dto.Section;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class InboxMailFragment extends Fragment {
    private FrameLayout inboxMailDetailsContainer;
    private RecyclerView recyclerView;
    private InboxMailAdapter inboxMailAdapter;
    private List<Mail> mailList;
    private FloatingActionButton composeMailButton;
    private Map<String, List<String>> classSectionsMap;
    private String selectedRecipientType;
    private String selectedMailType;
    private ApiService apiService;
    private String selectedClass = "";
    private String selectedSection = "";
    StringBuilder updatedEmails = new StringBuilder();
    private SentMailAdapter adapter;
    private InboxMailFragment inboxMailFragment;

    public InboxMailFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_mail, container, false);
        // Initialize RecyclerView
        inboxMailDetailsContainer = view.findViewById(R.id.inboxMailDetailsContainer);
        recyclerView = view.findViewById(R.id.recycler_view_mails);
        composeMailButton = view.findViewById(R.id.btn_compose_mail);
        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        loadDummyData();
        initializeClassSectionData();
        composeMailButton.setOnClickListener(v -> showComposeMailDialog());
        return view;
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
                        Collections.sort(messageEntities, new Comparator<MessageEntity>() {
                            @Override
                            public int compare(MessageEntity m1, MessageEntity m2) {
                                return m2.getDate().compareTo(m1.getDate());
                            }
                        });
                        inboxMailAdapter = new InboxMailAdapter(messageEntities, getContext(), new InboxMailAdapter.OnItemClickListener() {
                            @Override
                            public void onItemClick(MessageEntity message) {
                                // Navigate to MessageDetailFragment with the selected message
                                FragmentTransaction transaction = getActivity().getSupportFragmentManager().beginTransaction();
                                MessageDetailFragment fragment = MessageDetailFragment.newInstance(message); // Create a new instance of the detail fragment
                                transaction.replace(R.id.inboxMailDetailsContainer, fragment); // 'fragment_container' is the ID of your FrameLayout where the fragment will be placed
                                transaction.addToBackStack(null); // Add to back stack so user can navigate back
                                transaction.commit();
                                recyclerView.setAdapter(inboxMailAdapter);
                                inboxMailAdapter.notifyDataSetChanged();
                            }
                        });

                    }
                }
            }

            @Override
            public void onFailure(Call<List<MessageEntity>> call, Throwable t) {
                showEmptyStateMessage();
                Log.e("MailService", "Error occurred while sending mail", t);
            }
        });
    }


    private void handleEmailInput(String inputText, AutoCompleteTextView etRecipientEmail, List<String> emailList, String recipientType) {
        String[] emails = inputText.split(",");
        String lastEmail = emails[emails.length - 1].trim();
        if ("Group".equals(recipientType)) {
            if (!lastEmail.isEmpty()) {
                ArrayAdapter<String> groupEmailAdapter = (ArrayAdapter<String>) etRecipientEmail.getAdapter();
                groupEmailAdapter.getFilter().filter(lastEmail);
                etRecipientEmail.showDropDown();
            } else {
                etRecipientEmail.dismissDropDown();
            }
            etRecipientEmail.setOnItemClickListener((adapterView, view, position, id) -> {
                String selectedEmail = adapterView.getItemAtPosition(position).toString();
                for (int i = 0; i < emails.length - 1; i++) {
                    updatedEmails.append(emails[i].trim()).append(", ");
                }
                updatedEmails.append(selectedEmail).append(", ");
                etRecipientEmail.setText(updatedEmails.toString());
                etRecipientEmail.setSelection(updatedEmails.length());
            });
        } else if ("Individual".equals(recipientType)) {
            ArrayAdapter<String> individualEmailAdapter = (ArrayAdapter<String>) etRecipientEmail.getAdapter();
            individualEmailAdapter.getFilter().filter(inputText);
            etRecipientEmail.showDropDown();
        }
    }

    private void showComposeMailDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.compose_mail_dialog, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        Spinner mailTypeSpinner = dialogView.findViewById(R.id.spinner_mail_type);
        Spinner recipientTypeSpinner = dialogView.findViewById(R.id.spinner_recipient_type);
        AutoCompleteTextView etRecipientEmail = dialogView.findViewById(R.id.et_recipient_email);
        Spinner spinnerClass = dialogView.findViewById(R.id.spinner_class);
        Spinner spinnerSection = dialogView.findViewById(R.id.spinner_section);
        EditText etSubject = dialogView.findViewById(R.id.et_subject);
        EditText etMessageBody = dialogView.findViewById(R.id.et_message_body);
        Button btnChooseFile = dialogView.findViewById(R.id.btn_choose_file);
        Button btnSend = dialogView.findViewById(R.id.btn_send);
        ArrayAdapter<String> recipientTypeAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, getRecipientTypes());
        recipientTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        recipientTypeSpinner.setAdapter(recipientTypeAdapter);
        recipientTypeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedRecipientType = parent.getItemAtPosition(position).toString();
                etRecipientEmail.setVisibility(View.GONE);
                spinnerClass.setVisibility(View.GONE);
                spinnerSection.setVisibility(View.GONE);
                handleRecipientSelection(selectedRecipientType, etRecipientEmail, spinnerClass, spinnerSection);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedRecipientType = null;
            }
        });
        ArrayAdapter<String> mailTypeTypeAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, getMailType());
        mailTypeTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mailTypeSpinner.setAdapter(mailTypeTypeAdapter);
        mailTypeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMailType = parent.getItemAtPosition(position).toString();
                etRecipientEmail.setVisibility(View.GONE);
                spinnerClass.setVisibility(View.GONE);
                spinnerSection.setVisibility(View.GONE);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedMailType = null;
            }
        });
        btnSend.setOnClickListener(v -> {
            String subject = etSubject.getText().toString();
            String messageBody = etMessageBody.getText().toString();
            String recipientEmails = etRecipientEmail.getText().toString();
            String mailType = selectedMailType;
            String mailDate = new Date().toString(); // or get actual date
            String className = selectedClass; // Optional, based on your logic
            String section = selectedSection; // Optional
            String type = selectedRecipientType;

            sendMail(subject, type, messageBody, recipientEmails, mailType, mailDate, className, section, dialog);
        });

        btnChooseFile.setOnClickListener(v -> openFileChooser());


        dialog.show();
    }


    public void sendMail(String subject, String type, String messageBody, String recipientEmails, String mailType, String mailDate, String className, String section, AlertDialog dialog) {
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(requireContext());
        RequestBody subjectBody = RequestBody.create(MultipartBody.FORM, subject);
        RequestBody messageBodyBody = RequestBody.create(MultipartBody.FORM, messageBody);
        RequestBody fromBody = RequestBody.create(MultipartBody.FORM, homeUser.getEmail()); // Replace with dynamic sender email
        RequestBody typeBody = RequestBody.create(MultipartBody.FORM, type);
        RequestBody schoolIdBody = RequestBody.create(MultipartBody.FORM, String.valueOf(homeUser.getSchoolId()));
        RequestBody sessionBody = RequestBody.create(MultipartBody.FORM, String.valueOf(homeUser.getSession()));
        RequestBody classBody = RequestBody.create(MultipartBody.FORM, className);
        RequestBody sectionBody = RequestBody.create(MultipartBody.FORM, section);
        RequestBody dateBody = RequestBody.create(MultipartBody.FORM, mailDate);
        RequestBody roleBody = RequestBody.create(MultipartBody.FORM, homeUser.getRole());
        RequestBody mailCategoryBody = RequestBody.create(MultipartBody.FORM, mailType);
        String[] recipientsArray = recipientEmails.split(",");
        String recipientsString = TextUtils.join(",", recipientsArray);
        RequestBody recipientsBody = RequestBody.create(MultipartBody.FORM, recipientsString);
        String token = SharedService.getAuthToken(requireContext());

        if (subject != null && !subject.trim().isEmpty()) {
            if ((type.equals("Group") || type.equals("Individual")) && !TextUtils.isEmpty(recipientEmails.trim())) {
                sendingMailAPI(dialog, subjectBody, messageBodyBody, fromBody, typeBody, schoolIdBody,sessionBody, classBody, sectionBody, dateBody, roleBody, mailCategoryBody, recipientsBody, token);
            } else if (type.equals("Class") || type.equals("Class Section")) {
                sendingMailAPI(dialog, subjectBody, messageBodyBody, fromBody, typeBody, schoolIdBody,sessionBody, classBody, sectionBody, dateBody, roleBody, mailCategoryBody, recipientsBody, token);
            } else {
                Toast.makeText(getContext(), "Please select Email Address", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(getContext(), "Please enter subject", Toast.LENGTH_SHORT).show();
        }
    }
    private void sendingMailAPI(AlertDialog dialog, RequestBody subjectBody, RequestBody messageBodyBody, RequestBody fromBody, RequestBody typeBody, RequestBody schoolIdBody,RequestBody sessionBody, RequestBody classBody, RequestBody sectionBody, RequestBody dateBody, RequestBody roleBody, RequestBody mailCategoryBody, RequestBody recipientsBody, String token) {
        apiService.sendMail(subjectBody, messageBodyBody, fromBody, typeBody, schoolIdBody,sessionBody, classBody, sectionBody, dateBody, roleBody, mailCategoryBody, recipientsBody, token).enqueue(new Callback<MailResponse>() {
            @Override
            public void onResponse(Call<MailResponse> call, Response<MailResponse> response) {
                if (response.isSuccessful()) {
                    MailResponse responseBody = response.body();
                    if (responseBody != null) {
                        dialog.dismiss();
                        Toast.makeText(getContext(), "Mail sent successfully", Toast.LENGTH_SHORT).show();
                        Log.d("MailService", "Message: " + responseBody.getMessage());
                    } else {
                        Log.e("MailService", "Response body is null");
                    }
                }
            }

            @Override
            public void onFailure(Call<MailResponse> call, Throwable t) {
                Log.e("MailService", "Error occurred while sending mail", t);
            }
        });
    }

    private void handleRecipientSelection(String recipientType, AutoCompleteTextView etRecipientEmail, Spinner spinnerClass, Spinner spinnerSection) {
        etRecipientEmail.setVisibility(View.GONE);
        spinnerClass.setVisibility(View.GONE);
        spinnerSection.setVisibility(View.GONE);

        if ("Individual".equals(recipientType) || "Group".equals(recipientType)) {
            etRecipientEmail.setVisibility(View.VISIBLE);
            fetchEmails(etRecipientEmail, recipientType);
            etRecipientEmail.setHint("Individual".equals(recipientType) ? "Enter email address" : "Enter multiple email addresses, separated by commas");
        } else if ("Class".equals(recipientType)) {
            spinnerClass.setVisibility(View.VISIBLE);
            populateClassSpinner(spinnerClass);
            spinnerClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    selectedClass = parent.getItemAtPosition(position).toString();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
        } else if ("Class Section".equals(recipientType)) {
            spinnerClass.setVisibility(View.VISIBLE);
            spinnerSection.setVisibility(View.VISIBLE);
            populateClassSpinner(spinnerClass);
            spinnerClass.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    selectedClass = parent.getItemAtPosition(position).toString();
                    populateSectionSpinner(spinnerSection, selectedClass);
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });

            spinnerSection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    selectedSection = parent.getItemAtPosition(position).toString();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
        }
    }

    private void openFileChooser() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        startActivityForResult(intent, 101);
    }

    private void populateClassSpinner(Spinner spinnerClass) {
        // Get keys from the map and sort them
        List<String> sortedKeys = new ArrayList<>(classSectionsMap.keySet());
        Collections.sort(sortedKeys); // Sort keys alphabetically

        // Create and set the adapter with the sorted list
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, sortedKeys);
        classAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerClass.setAdapter(classAdapter);
    }


    private void populateSectionSpinner(Spinner spinnerSection, String selectedClass) {
        List<String> sections = classSectionsMap.get(selectedClass);
        if (sections != null) {
            ArrayAdapter<String> sectionAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, sections);
            sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerSection.setAdapter(sectionAdapter);
        }
    }

    private void loadDummyData() {

        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(requireContext());

        fetchMailInbox(homeUser.getEmail(), homeUser.getSchoolId(), homeUser.getRole(), SharedService.getAuthToken(requireContext()));

        List<MessageEntity> messageEntities = getEmailInboxFromSharedPreferences(requireContext());
        if (messageEntities != null && !messageEntities.isEmpty()) {
            Collections.sort(messageEntities, new Comparator<MessageEntity>() {
                @Override
                public int compare(MessageEntity m1, MessageEntity m2) {
                    return m2.getDate().compareTo(m1.getDate()); // Sort in descending order
                }
            });

            inboxMailAdapter = new InboxMailAdapter(messageEntities, getContext(), new InboxMailAdapter.OnItemClickListener() {
                @Override
                public void onItemClick(MessageEntity message) {
                    Fragment mailDetailsFragment = MessageDetailFragment.newInstance(message);
                    getChildFragmentManager().beginTransaction()
                            .replace(R.id.inboxMailDetailsContainer, mailDetailsFragment)
                            .addToBackStack(null) // Add to back stack
                            .commit();
                    getView().findViewById(R.id.inboxMailDetailsContainer).setVisibility(View.VISIBLE);
                    getView().findViewById(R.id.btn_compose_mail).setVisibility(View.GONE);
                    getView().findViewById(R.id.search_mail).setVisibility(View.GONE);
                    showDetailsContainer();
                }
            });

            recyclerView.setAdapter(inboxMailAdapter);
            recyclerView.setVisibility(View.VISIBLE); // Make sure RecyclerView is visible
        } else {
            fetchMailInbox(homeUser.getEmail(), homeUser.getSchoolId(), homeUser.getRole(), SharedService.getAuthToken(requireContext()));
        }
    }

    private void showDetailsContainer() {
        recyclerView.setVisibility(View.GONE); // Hide the RecyclerView
        inboxMailDetailsContainer.setVisibility(View.VISIBLE); // Show the details container
    }

    private void showInboxList() {
        inboxMailDetailsContainer.setVisibility(View.GONE); // Hide the details container
        recyclerView.setVisibility(View.VISIBLE); // Show the RecyclerView
    }

    @Override
    public void onResume() {
        super.onResume();
        getChildFragmentManager().addOnBackStackChangedListener(() -> {
            if (getChildFragmentManager().getBackStackEntryCount() == 0) {
                recyclerView.setVisibility(View.VISIBLE);
                getView().findViewById(R.id.inboxMailDetailsContainer).setVisibility(View.GONE);
                getView().findViewById(R.id.btn_compose_mail).setVisibility(View.VISIBLE);
                getView().findViewById(R.id.search_mail).setVisibility(View.VISIBLE);
                showInboxList(); // Show the inbox list when returning from details
            }
        });
    }

    private void showEmptyStateMessage() {
        Toast.makeText(requireContext(), "No emails to display.", Toast.LENGTH_SHORT).show();
    }

    private void initializeClassSectionData() {
        classSectionsMap = new HashMap<>();
        Map<String, Object> masterData = getMasterDataFromSharedPreferences(requireContext());
        if (masterData == null || !masterData.containsKey("classSections")) {
            Toast.makeText(getContext(), "No class sections data found.", Toast.LENGTH_SHORT).show();
            return;
        }
        Gson gson = new Gson();
        String classSectionsJson = gson.toJson(masterData.get("classSections"));
        if (classSectionsJson == null || classSectionsJson.isEmpty()) {
            Toast.makeText(getContext(), "Class sections data is empty.", Toast.LENGTH_SHORT).show();
            return;
        }
        TypeToken<List<ClassSection>> classSectionTypeToken = new TypeToken<List<ClassSection>>() {
        };
        List<ClassSection> classSections = gson.fromJson(classSectionsJson, classSectionTypeToken.getType());
        if (classSections == null || classSections.isEmpty()) {
            Toast.makeText(getContext(), "No class sections available.", Toast.LENGTH_SHORT).show();
            return;
        }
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
        if (classSectionsMap.isEmpty()) {
            Toast.makeText(getContext(), "No sections found for the classes.", Toast.LENGTH_SHORT).show();
        }
    }

    private List<String> getRecipientTypes() {
        List<String> recipientTypes = new ArrayList<>();
        recipientTypes.add("Individual");
        recipientTypes.add("Group");
        recipientTypes.add("Class");
        recipientTypes.add("Class Section");
        return recipientTypes;
    }

    private List<String> getMailType() {
        List<String> recipientTypes = new ArrayList<>();
        recipientTypes.add("Information");
        recipientTypes.add("Appreciation");
        recipientTypes.add("Announcement");
        recipientTypes.add("Warning");
        recipientTypes.add("Complain'");
        recipientTypes.add("Reminder");
        return recipientTypes;
    }

    private void fetchEmails(AutoCompleteTextView etRecipientEmail, String recipientType) {
        List<EmailAddress> emailAddresses = getEmailAddressesFromSharedPreferences(requireContext());
        if (emailAddresses == null || emailAddresses.isEmpty()) {
            Toast.makeText(getContext(), "No email addresses available.", Toast.LENGTH_SHORT).show();
            return;
        }
        List<String> emailList = new ArrayList<>();
        for (EmailAddress email : emailAddresses) {
            if (email.getEmail() != null && !email.getEmail().isEmpty()) {
                emailList.add(email.getEmail());
            }
        }
        if (emailList.isEmpty()) {
            Toast.makeText(getContext(), "No valid email addresses found.", Toast.LENGTH_SHORT).show();
            return;
        }
        ArrayAdapter<String> emailAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, emailList);
        etRecipientEmail.setAdapter(emailAdapter);
        etRecipientEmail.setThreshold(1);
        etRecipientEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                handleEmailInput(editable.toString(), etRecipientEmail, emailList, recipientType);
            }
        });
    }
}
