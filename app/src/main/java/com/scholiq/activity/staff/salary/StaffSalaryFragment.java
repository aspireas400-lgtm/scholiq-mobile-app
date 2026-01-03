package com.scholiq.activity.staff.salary;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Spinner;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.Salary;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class StaffSalaryFragment extends Fragment {

    private Spinner monthSpinner;
    private RecyclerView salaryRecyclerView;
    private SalaryAdapter salaryAdapter;
    private List<Salary> salaryList;
    private Button downloadPdfButton, downloadImageButton;

    public StaffSalaryFragment() {
        // Required empty public constructor
    }

    public static StaffSalaryFragment newInstance(String param1, String param2) {
        StaffSalaryFragment fragment = new StaffSalaryFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_staff_salary, container, false);

        monthSpinner = view.findViewById(R.id.month_spinner);
        salaryRecyclerView = view.findViewById(R.id.salary_recycler_view);
        downloadPdfButton = view.findViewById(R.id.download_pdf_button);
        downloadImageButton = view.findViewById(R.id.download_image_button);

        // Initialize RecyclerView
        salaryList = getDummySalaryData(); // Fetch salary data from backend
        salaryAdapter = new SalaryAdapter(salaryList);
        salaryRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        salaryRecyclerView.setAdapter(salaryAdapter);

        // Set up PDF download
        downloadPdfButton.setOnClickListener(v -> downloadPdf());

        // Set up Image download
        downloadImageButton.setOnClickListener(v -> downloadImage());

        return view;
    }

    private List<Salary> getDummySalaryData() {
        // Replace with real backend data
        List<Salary> salaries = new ArrayList<>();
        salaries.add(new Salary("John Doe", "January", 50000));
        salaries.add(new Salary("Jane Smith", "January", 60000));
        return salaries;
    }

    private void downloadPdf() {
        PdfUtils.generatePdfFromRecyclerView(salaryRecyclerView, getContext());
    }

    private void downloadImage() {
        salaryRecyclerView.setDrawingCacheEnabled(true);
        Bitmap bitmap = Bitmap.createBitmap(salaryRecyclerView.getDrawingCache());
        salaryRecyclerView.setDrawingCacheEnabled(false);

        File file = new File(Environment.getExternalStorageDirectory(), "salary_list.png");
        PdfUtils.saveBitmapAsImage(bitmap, file);
    }
}
