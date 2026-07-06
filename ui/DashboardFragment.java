package com.example.studently.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.studently.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class DashboardFragment extends Fragment {

    private BottomNavigationView bottomNav;
    private Fragment activeTab;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);
        initViews(view, savedInstanceState);
        return view;
    }

    private void initViews(View view, @Nullable Bundle savedInstanceState) {
        bottomNav = view.findViewById(R.id.bottom_nav);

        // Handle window insets to remove extra space below bottom nav
        ViewCompat.setOnApplyWindowInsetsListener(bottomNav, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, v.getPaddingTop(), systemBars.right, 0);
            return insets;
        });

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment targetFragment;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                targetFragment = new HomeTabFragment();
            } else if (itemId == R.id.nav_fyp) {
                targetFragment = new FypTabFragment();
            } else if (itemId == R.id.nav_scan) {
                targetFragment = new ScanTabFragment();
            } else if (itemId == R.id.nav_help) {
                targetFragment = new HelpTabFragment();
            } else if (itemId == R.id.nav_friends) {
                targetFragment = new FriendsFragment();
            } else {
                return false;
            }

            switchTab(targetFragment);
            return true;
        });

        // Set default tab on launch
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    private void switchTab(Fragment fragment) {
        if (fragment == null) return;
        
        FragmentManager childFragmentManager = getChildFragmentManager();
        childFragmentManager.beginTransaction()
            .replace(R.id.tab_container, fragment)
            .commit();
        
        activeTab = fragment;
    }

    public void selectTab(int itemId) {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(itemId);
        }
    }
}
