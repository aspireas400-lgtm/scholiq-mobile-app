package com.scholiq.activity.common.attendance;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.scholiq.R;
import com.scholiq.activity.common.attendance.staff.StaffAttendancePagerAdapter;

public class StaffAttendanceActivity extends AppCompatActivity {
    private ViewPager2 viewPager;
    private StaffAttendancePagerAdapter pagerAdapter;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_attendance);
        viewPager = findViewById(R.id.viewPager);
        TabLayout tabLayout = findViewById(R.id.tabLayout);

        // Setup ViewPager and Adapter
        pagerAdapter = new StaffAttendancePagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);

        // Link TabLayout and ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            tab.setText(position == 0 ? "View Staff Attendance" : "Take Staff Attendance");
        }).attach();
    }
}