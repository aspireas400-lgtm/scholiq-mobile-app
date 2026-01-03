package com.scholiq.activity.common.attendance;


import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class AttendancePagerAdapter extends FragmentStateAdapter {

    public AttendancePagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        return position == 0 ? new ViewAttendanceFragment() : new TakeAttendanceFragment();
    }

    @Override
    public int getItemCount() {
        return 2; // Two fragments
    }
}
