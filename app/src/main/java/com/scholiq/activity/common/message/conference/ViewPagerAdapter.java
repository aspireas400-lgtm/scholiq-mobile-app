package com.scholiq.activity.common.message.conference;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class ViewPagerAdapter extends FragmentStateAdapter {
    private boolean isSchoolOrStaff;

    public ViewPagerAdapter(@NonNull FragmentActivity fragmentActivity, boolean isSchoolOrStaff) {
        super(fragmentActivity);
        this.isSchoolOrStaff = isSchoolOrStaff;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (isSchoolOrStaff) {
            // For school or staff users, show both fragments
            switch (position) {
                case 0:
                    return new MeetingsListFragment();
                case 1:
                    return new CreateMeetingFragment();
                default:
                    return new MeetingsListFragment();
            }
        } else {
            // For other users, only show MeetingsListFragment
            return new MeetingsListFragment();
        }
    }

    @Override
    public int getItemCount() {
        // Return 2 tabs for school/staff, 1 tab for others
        return isSchoolOrStaff ? 2 : 1;
    }
}