package com.scholiq.activity.common.message.mail;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.scholiq.R;
import com.scholiq.activity.common.message.mail.inbox.InboxMailFragment;
import com.scholiq.activity.common.message.mail.sent.SentMailFragment;

public class MainMailActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_main_mail); // Ensure this layout contains the TabLayout and ViewPager2

        // Initialize the TabLayout and ViewPager2
        tabLayout = findViewById(R.id.tabLayoutMail);
        viewPager = findViewById(R.id.viewPagerMail);

        // Set up ViewPager with the adapter
        viewPager.setAdapter(new MailPagerAdapter(this));

        // Link TabLayout with ViewPager2
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == 0) {
                tab.setText("Inbox");
            } else {
                tab.setText("Sent");
            }
        }).attach();
    }

    private class MailPagerAdapter extends FragmentStateAdapter {
        public MailPagerAdapter(@NonNull AppCompatActivity activity) {
            super(activity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            // Return the appropriate fragment based on the position
            if (position == 0) {
                return new InboxMailFragment(); // Load InboxMailFragment
            } else {
                return new SentMailFragment(); // Load SentMailFragment
            }
        }

        @Override
        public int getItemCount() {
            return 2; // Number of tabs
        }
    }
}
