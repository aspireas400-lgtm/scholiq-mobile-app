package com.scholiq.activity.common.message.conference;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.scholiq.R;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

public class RoomActivity extends AppCompatActivity {
    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private ViewPagerAdapter viewPagerAdapter;
    private boolean isSchoolOrStaff = false; // Flag to check user type

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_room);

        // Check user type (You'll need to implement this based on your authentication system)
        checkUserType();

        // Initialize views
        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);

        // Set up the ViewPager with the adapter
        viewPagerAdapter = new ViewPagerAdapter(this, isSchoolOrStaff);
        viewPager.setAdapter(viewPagerAdapter);

        // Connect the TabLayout with the ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (isSchoolOrStaff) {
                // Show both tabs for school or staff users
                switch (position) {
                    case 0:
                        tab.setText("All Meetings");
                        break;
                    case 1:
                        tab.setText("Create Meeting");
                        break;
                }
            } else {
                // Only show "All Meetings" tab for other users
                tab.setText("All Meetings");
            }
        }).attach();
    }

    private void checkUserType() {
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        if (homeUser != null && homeUser.getTableName()!=null && !homeUser.getTableName().equalsIgnoreCase("student")) {
            isSchoolOrStaff = true;
        } else {
            isSchoolOrStaff = false;
        }
    }
}