package com.scholiq.activity.common.attendance.staff;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class StaffAttendancePagerAdapter extends FragmentStateAdapter {

    public StaffAttendancePagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return position == 0 ? new ViewStaffAttendanceFragment() : new TakeStaffAttendanceFragment();
    }

    @Override
    public int getItemCount() {
        return 2; // Two fragments
    }
}
