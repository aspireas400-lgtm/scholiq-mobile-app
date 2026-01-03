package com.scholiq.activity.staff.homework;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.scholiq.R;

public class AssignmentStaffDetailsFragment extends Fragment {

    private static final String ARG_TITLE = "assignment_title";
    private static final String ARG_SUBJECT = "assignment_subject";
    private static final String ARG_BATCH = "assignment_batch";
    private static final String ARG_DUE_DATE = "assignment_due_date";

    private String title;
    private String subject;
    private String batch;
    private String dueDate;

    private TextView tvTitle, tvSubject, tvBatch, tvDueDate;

    public AssignmentStaffDetailsFragment() {
        // Required empty public constructor
    }
    public static AssignmentStaffDetailsFragment newInstance(String title, String subject, String batch, String dueDate) {
        AssignmentStaffDetailsFragment fragment = new AssignmentStaffDetailsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putString(ARG_SUBJECT, subject);
        args.putString(ARG_BATCH, batch);
        args.putString(ARG_DUE_DATE, dueDate);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            title = getArguments().getString(ARG_TITLE);
            subject = getArguments().getString(ARG_SUBJECT);
            batch = getArguments().getString(ARG_BATCH);
            dueDate = getArguments().getString(ARG_DUE_DATE);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_assignment_staff_details, container, false);

        // Initialize views
        tvTitle = view.findViewById(R.id.tvTitle);
        tvSubject = view.findViewById(R.id.tvSubject);
        tvBatch = view.findViewById(R.id.tvBatch);
        tvDueDate = view.findViewById(R.id.tvDueDate);

        // Set the data to views
        tvTitle.setText(title);
        tvSubject.setText(subject);
        tvBatch.setText(batch);
        tvDueDate.setText(dueDate);

        return view;
    }
}