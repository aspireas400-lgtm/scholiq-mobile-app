package com.scholiq.activity.staff.homework;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.Assignment;

import java.util.ArrayList;
import java.util.List;

public class StaffHomeWorkFragment extends Fragment implements StaffAssignmentAdapter.OnAssignmentClickListener {

    private RecyclerView recyclerView;
    private StaffAssignmentAdapter adapter;
    private List<Assignment> assignmentList;

    public StaffHomeWorkFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_staff_home_work, container, false);
        recyclerView = view.findViewById(R.id.recyclerStaffHomeViewAssignments);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        // Initialize assignment list (replace this with your data source)
        assignmentList = new ArrayList<>();
        loadDummyAssignments();  // For now, we're loading dummy data

        // Set up adapter with this fragment as the click listener
        adapter = new StaffAssignmentAdapter(assignmentList, this);
        recyclerView.setAdapter(adapter);

        return view;
    }

    // Load dummy assignments (Replace with actual API call or database fetch)
    private void loadDummyAssignments() {
        assignmentList.add(new Assignment("Environmental Science - Assignment 1", "Environmental Science", "Grade-02 - A 2018-19", "August 28, 2020"));
        assignmentList.add(new Assignment("Mathematics - Assignment 1", "Mathematics", "Grade-01 - B 2018-19", "September 10, 2020"));
        assignmentList.add(new Assignment("History - Assignment 1", "History", "Grade-03 - C 2018-19", "September 15, 2020"));
        assignmentList.add(new Assignment("Physics - Assignment 2", "Physics", "Grade-04 - A 2018-19", "October 05, 2020"));
        assignmentList.add(new Assignment("Chemistry - Assignment 1", "Chemistry", "Grade-05 - B 2018-19", "October 12, 2020"));
        assignmentList.add(new Assignment("Geography - Assignment 3", "Geography", "Grade-06 - C 2018-19", "November 02, 2020"));
        assignmentList.add(new Assignment("Biology - Assignment 1", "Biology", "Grade-07 - A 2018-19", "November 18, 2020"));
        assignmentList.add(new Assignment("Computer Science - Assignment 1", "Computer Science", "Grade-08 - B 2018-19", "December 01, 2020"));
        assignmentList.add(new Assignment("English Literature - Assignment 2", "English Literature", "Grade-09 - C 2018-19", "December 14, 2020"));
        assignmentList.add(new Assignment("Physical Education - Assignment 1", "Physical Education", "Grade-10 - A 2018-19", "December 20, 2020"));
    }

    // Method to handle when an assignment is clicked
    @Override
    public void onAssignmentClick(Assignment assignment) {
        // Navigate to AssignmentDetailsFragment
        AssignmentStaffDetailsFragment detailsFragment = AssignmentStaffDetailsFragment.newInstance(
                assignment.getTitle(),
                assignment.getSubject(),
                assignment.getBatch(),
                assignment.getDueDate()
        );

        FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
        transaction.replace(R.id.fragment_container, detailsFragment);
        transaction.addToBackStack(null);  // Allows the user to go back
        transaction.commit();
    }
}
