package com.scholiq.activity.admin.salary;


import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Staff;
import com.scholiq.dto.StaffSalary;
import com.scholiq.utils.SharedService;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class CreateSalaryActivity extends AppCompatActivity {
    private static final int PICK_FILE_REQUEST = 1;
    private static final int REQUEST_CODE_SELECT_DOCUMENT = 1;
    private EditText editDeductions, editNetSalary, editBasicSalary,
            editTotalSubmission, editTransactionId, editComment, editMonthlySalary,
            editUPI, editAmountInWords, editBankAccountNumber, editBankIfsc,
            editBankAccountName;
    private Spinner spinnerPaymentMode;
    private Spinner spinnerMonth, spinnerName;
    private Button btnSave, btnClear;
    private ImageButton btnUploadFile;
    private String uploadedFileData;
    Staff selectedStaff;
    List<Staff> staffList = new ArrayList<>();
    byte[] documentBytes;
    private ShimmerFrameLayout shimmerFrameLayout;
    private Button btnRemoveFile;
    private TextView fileNameTextView;
    private LinearLayout fileItemLayout;
    private Uri selectedFileUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_salary);
        initViews();
        btnSave.setOnClickListener(v -> saveStaffSalary());
    }

    private void initViews() {
        spinnerName = findViewById(R.id.spinnerName);
        spinnerMonth = findViewById(R.id.spinnerMonth);
        editDeductions = findViewById(R.id.editDeductions);
        editNetSalary = findViewById(R.id.editNetSalary);
        editBasicSalary = findViewById(R.id.editBasicSalary);
        editTotalSubmission = findViewById(R.id.editTotalSubmission);
        editTransactionId = findViewById(R.id.editTransactionId);
        editComment = findViewById(R.id.editComment);
        editMonthlySalary = findViewById(R.id.editMonthlySalary);
        editUPI = findViewById(R.id.editUPI);
        editAmountInWords = findViewById(R.id.editAmountInWords);
        editBankAccountNumber = findViewById(R.id.editBankAccountNumber);
        editBankIfsc = findViewById(R.id.editBankIfsc);
        editBankAccountName = findViewById(R.id.editBankAccountName);
        spinnerPaymentMode = findViewById(R.id.spinnerPaymentMode);
        btnUploadFile = findViewById(R.id.btnUploadFile);

        btnRemoveFile = findViewById(R.id.btn_remove_file);
        fileNameTextView = findViewById(R.id.file_name);
        fileItemLayout = findViewById(R.id.file_item_layout);
        fileItemLayout.setVisibility(View.GONE);

        btnUploadFile.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "application/pdf"});
            startActivityForResult(intent, PICK_FILE_REQUEST);
        });
        btnSave = findViewById(R.id.btnSave);
        btnClear = findViewById(R.id.btnClear);
        btnClear.setOnClickListener(v -> clearFields());
        btnRemoveFile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                removeFile();
            }
        });
        initializeStaffData();
        setupTextWatchers();
    }

    private void setupTextWatchers() {
        TextWatcher salaryTextWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateSalaryFields();
            }
        };

        editBasicSalary.addTextChangedListener(salaryTextWatcher);
        editDeductions.addTextChangedListener(salaryTextWatcher);
    }

    private void removeFile() {
        selectedFileUri = null;
        // Clear the file name and hide the layout
        fileNameTextView.setText("");
        fileItemLayout.setVisibility(View.GONE);
        documentBytes = null;
        Toast.makeText(this, "File removed", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SELECT_DOCUMENT && resultCode == RESULT_OK && data != null) {
            selectedFileUri = data.getData();
            if (selectedFileUri != null) {
                long fileSize = getFileSize(selectedFileUri);
                if (fileSize > 2 * 1024 * 1024) {  // 2 MB limit
                    Toast.makeText(this, "The file size exceeds the 2 MB limit", Toast.LENGTH_SHORT).show();
                    return;  // Stop processing if the file is too large
                }
                String fileName = getFileName(selectedFileUri);
                fileNameTextView.setText(fileName);
                try (InputStream inputStream = getContentResolver().openInputStream(selectedFileUri);
                     ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        byteArrayOutputStream.write(buffer, 0, bytesRead);
                    }
                    documentBytes = byteArrayOutputStream.toByteArray();
                    fileItemLayout.setVisibility(View.VISIBLE);
                    // Use documentBytes as needed
                    Toast.makeText(this, "Document selected and converted to byte array", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Failed to process document: " + selectedFileUri.getPath(), Toast.LENGTH_SHORT).show();
                }
            }
        }
    }
    private long getFileSize(Uri fileUri) {
        long fileSize = 0;
        try (Cursor cursor = getContentResolver().query(fileUri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex != -1) {
                    fileSize = cursor.getLong(sizeIndex);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return fileSize;
    }
    private void updateSalaryFields() {
        BigDecimal basicSalary = getBigDecimalFromEditText(editBasicSalary);
        BigDecimal deductions = getBigDecimalFromEditText(editDeductions);
        BigDecimal netSalary = basicSalary.subtract(deductions);
        BigDecimal totalSubmission = netSalary; // Assuming totalSubmission is the same as netSalary

        editNetSalary.setText(netSalary.toString());
        editTotalSubmission.setText(totalSubmission.toString());
        editAmountInWords.setText(convertNumberToWords(totalSubmission));
    }

    private String convertNumberToWords(BigDecimal number) {
        if (number == null) {
            return "Zero";
        }
        return NumberToWordsConverter.convert(number.longValue());
    }


    public class NumberToWordsConverter {
        private static final String[] UNITS = {
                "Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine"
        };
        private static final String[] TENS = {
                "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
        };
        private static final String[] TEENS = {
                "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
        };

        public static String convert(long number) {
            if (number < 10) return UNITS[(int) number];
            else if (number < 20) return TEENS[(int) number - 10];
            else if (number < 100)
                return TENS[(int) number / 10] + ((number % 10 != 0) ? " " + convert(number % 10) : "");
            else if (number < 1000)
                return convert(number / 100) + " Hundred" + ((number % 100 != 0) ? " and " + convert(number % 100) : "");
            else if (number < 1_000_000)
                return convert(number / 1000) + " Thousand" + ((number % 1000 != 0) ? " " + convert(number % 1000) : "");
            else if (number < 1_000_000_000)
                return convert(number / 1_000_000) + " Million" + ((number % 1_000_000 != 0) ? " " + convert(number % 1_000_000) : "");
            else
                return convert(number / 1_000_000_000) + " Billion" + ((number % 1_000_000_000 != 0) ? " " + convert(number % 1_000_000_000) : "");
        }
    }


    private void initializeStaffData() {

        Map<String, Object> masterData = SharedService.getMasterDataFromSharedPreferences(this);
        if (masterData != null && masterData.containsKey("staff")) {
            Gson gson = new Gson();
            String staffSectionsJson = gson.toJson(masterData.get("staff"));
            staffList = gson.fromJson(staffSectionsJson, new TypeToken<List<Staff>>() {
            }.getType());
        }
        ArrayAdapter<Staff> staffAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, staffList) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                return createCustomView(position, convertView, parent);
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                return createCustomView(position, convertView, parent);
            }

            private View createCustomView(int position, View convertView, ViewGroup parent) {
                if (convertView == null) {
                    convertView = LayoutInflater.from(getContext()).inflate(android.R.layout.simple_spinner_item, parent, false);
                }
                TextView textView = (TextView) convertView;
                Staff staff = getItem(position);
                if (staff != null) {
                    textView.setText(staff.getName() + " - " + staff.getPost() + " (ID: " + staff.getId() + ")");
                }
                return convertView;
            }
        };
        staffAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerName.setAdapter(staffAdapter);
        spinnerName.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedStaff = (Staff) parent.getItemAtPosition(position);
                if (selectedStaff != null) {
                    editBasicSalary.setText(selectedStaff.getMonthSalary());
                    editMonthlySalary.setText(selectedStaff.getMonthSalary());
                    editNetSalary.setText(selectedStaff.getMonthSalary());
                    editTotalSubmission.setText(selectedStaff.getMonthSalary());
                    editUPI.setText(selectedStaff.getUpiId());
                    editBankAccountNumber.setText(selectedStaff.getBankAccountNumber());
                    editBankIfsc.setText(selectedStaff.getBankIfsc());
                    editBankAccountName.setText(selectedStaff.getBankAccountName());
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void clearFields() {
        // Reset all EditText fields
        editMonthlySalary.setText("");
        editDeductions.setText("");
        editNetSalary.setText("");
        editBasicSalary.setText("");
        editTotalSubmission.setText("");
        editTransactionId.setText("");
        editComment.setText("");
        editAmountInWords.setText("");
        editUPI.setText("");
        editBankAccountNumber.setText("");
        editBankIfsc.setText("");
        editBankAccountName.setText("");

        // Reset Spinner selections if necessary
        spinnerName.setSelection(0);
        spinnerMonth.setSelection(0);
        spinnerPaymentMode.setSelection(0);
    }

    private void saveStaffSalary() {
        if (selectedStaff == null) {
            Toast.makeText(this, "Please select a staff member.", Toast.LENGTH_SHORT).show();
            return;
        }
        Retrofit retrofit = RetrofitClient.getClient();
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        ApiService apiService = retrofit.create(ApiService.class);
        String token = SharedService.getAuthToken(this);
        StaffSalary staffSalary = new StaffSalary();
        staffSalary.setStaffId(selectedStaff.getId());
        staffSalary.setDeductions(getBigDecimalFromEditText(editDeductions));
        staffSalary.setNetSalary(getBigDecimalFromEditText(editNetSalary));
        staffSalary.setBasicSalary(getBigDecimalFromEditText(editBasicSalary));
        staffSalary.setTotalSubmission(getBigDecimalFromEditText(editTotalSubmission));
        staffSalary.setTransactionId(editTransactionId.getText().toString());
        staffSalary.setComment(editComment.getText().toString());
        staffSalary.setMonthlySalary(getBigDecimalFromEditText(editMonthlySalary));
        staffSalary.setUpiId(editUPI.getText().toString());
        staffSalary.setMonth(spinnerMonth.getSelectedItem().toString());
        staffSalary.setName(selectedStaff.getName());
        staffSalary.setAmountInWords(editAmountInWords.getText().toString());
        staffSalary.setBankAccountNumber(editBankAccountNumber.getText().toString());
        staffSalary.setBankIfsc(editBankIfsc.getText().toString());
        staffSalary.setBankAccountName(editBankAccountName.getText().toString());
        staffSalary.setPaymentMode(spinnerPaymentMode.getSelectedItem().toString());
        staffSalary.setCreatedBy(homeUser.getName());
        staffSalary.setUploadedFileData(uploadedFileData);
        staffSalary.setUploadedFile(documentBytes);
        staffSalary.setSchoolId(homeUser.getSchoolId());
        staffSalary.setSession(homeUser.getSession());
        apiService.createStaffSalary(token, staffSalary).enqueue(new Callback<StaffSalary>() {
            @Override
            public void onResponse(Call<StaffSalary> call, Response<StaffSalary> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(CreateSalaryActivity.this, "Salary saved successfully.", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(CreateSalaryActivity.this, "Failed to save salary. Error: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<StaffSalary> call, Throwable t) {
                Toast.makeText(CreateSalaryActivity.this, "API call failed: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private BigDecimal getBigDecimalFromEditText(EditText editText) {
        String text = editText.getText().toString();
        return text.isEmpty() ? BigDecimal.ZERO : new BigDecimal(text);
    }


    private String getFileName(Uri uri) {
        String fileName = null;
        if (uri.getScheme().equals("content")) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex);
                    }
                }
            }
        } else if (uri.getScheme().equals("file")) {
            fileName = new File(uri.getPath()).getName();
        }
        return fileName;
    }

    private String encodeFileToBase64(Uri fileUri) throws IOException {
        try (FileInputStream fileInputStream = (FileInputStream) getContentResolver().openInputStream(fileUri);
             ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {

            byte[] buffer = new byte[1024];
            int length;
            while ((length = fileInputStream.read(buffer)) != -1) {
                byteArrayOutputStream.write(buffer, 0, length);
            }

            byte[] byteArray = byteArrayOutputStream.toByteArray();
            return Base64.encodeToString(byteArray, Base64.DEFAULT);
        }
    }
}
