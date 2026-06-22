package com.example.globalcrisismanager.ui;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import com.example.globalcrisismanager.R;
import com.example.globalcrisismanager.ui.dashboard.DashboardFragment;
import com.example.globalcrisismanager.ui.policy.PolicyFragment;
import com.example.globalcrisismanager.ui.crisislog.IntelLogFragment;
import com.example.globalcrisismanager.ui.worldmap.WorldMapFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

/**
 * MainActivity  ──  Single-Activity host.
 *
 * Owns the BottomNavigationView and the FragmentContainerView.
 * All four screens are Fragments sharing a single GameViewModel.
 */
public class MainActivity extends AppCompatActivity {

    // Fragment tags for back-stack management
    private static final String TAG_DASHBOARD = "DASHBOARD";
    private static final String TAG_MAP       = "WORLD_MAP";
    private static final String TAG_POLICY    = "POLICY";
    private static final String TAG_INTEL     = "INTEL";

    private BottomNavigationView bottomNav;
    private GameViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Obtain shared ViewModel (scoped to this Activity)
        viewModel = new ViewModelProvider(this).get(GameViewModel.class);

        bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(navListener);

        // Show Dashboard on first launch only
        if (savedInstanceState == null) {
            showFragment(new DashboardFragment(), TAG_DASHBOARD);
            bottomNav.setSelectedItemId(R.id.nav_dashboard);
        }

        // Warning icon opens Intel Log
        findViewById(R.id.iv_warning).setOnClickListener(v -> {
            bottomNav.setSelectedItemId(R.id.nav_intel);
        });

        // Globe icon opens World Map
        findViewById(R.id.iv_globe).setOnClickListener(v -> {
            bottomNav.setSelectedItemId(R.id.nav_world_map);
        });
    }

    // ── Bottom Nav Listener ───────────────────────────────────────────────────

    private final NavigationBarView.OnItemSelectedListener navListener =
            item -> {
                int id = item.getItemId();
                if (id == R.id.nav_dashboard) {
                    showFragment(new DashboardFragment(), TAG_DASHBOARD);
                    return true;
                } else if (id == R.id.nav_world_map) {
                    showFragment(new WorldMapFragment(), TAG_MAP);
                    return true;
                } else if (id == R.id.nav_policy) {
                    showFragment(new PolicyFragment(), TAG_POLICY);
                    return true;
                } else if (id == R.id.nav_intel) {
                    showFragment(new IntelLogFragment(), TAG_INTEL);
                    return true;
                }
                return false;
            };

    // ── Fragment Switching ────────────────────────────────────────────────────

    /**
     * Replaces the fragment container with the given fragment.
     * Uses a lightweight fade transition and avoids adding to back stack
     * (tab-style navigation — back always exits the app).
     */
    private void showFragment(@NonNull Fragment fragment, @NonNull String tag) {
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        tx.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);
        tx.replace(R.id.fragment_container, fragment, tag);
        tx.commit();
    }

    /** Allows Fragments to navigate to Policy screen (e.g. from Dashboard CTA). */
    public void navigateToPolicy() {
        bottomNav.setSelectedItemId(R.id.nav_policy);
    }
}
