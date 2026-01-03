package com.scholiq.activity.common.gallary.view;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.scholiq.R;

public class MediaStudentActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private TabLayout tabLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_media_student);

        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);

        // Set up ViewPager with the adapter
        viewPager.setAdapter(new MediaPagerAdapter(this));

        // Link TabLayout with ViewPager
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == 0) {
                tab.setText("Images");
            } else {
                tab.setText("Videos");
            }
        }).attach();
    }

    private class MediaPagerAdapter extends FragmentStateAdapter {
        public MediaPagerAdapter(AppCompatActivity fa) {
            super(fa);
        }

        @Override
        public Fragment createFragment(int position) {
            if (position == 0) {
                return new ImageFragment(); // Load ImageFragment
            } else {
                return new VideoFragment(); // Load VideoFragment
            }
        }

        @Override
        public int getItemCount() {
            return 2; // Number of tabs
        }
    }
}
