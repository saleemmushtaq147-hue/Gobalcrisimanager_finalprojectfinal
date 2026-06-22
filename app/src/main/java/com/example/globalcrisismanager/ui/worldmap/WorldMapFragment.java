package com.example.globalcrisismanager.ui.worldmap;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.globalcrisismanager.R;
import com.example.globalcrisismanager.model.GameState;
import com.example.globalcrisismanager.ui.GameViewModel;
import com.example.globalcrisismanager.ui.widget.ProjectionChartView;
import com.google.android.material.tabs.TabLayout;

/**
 * WorldMapFragment  ──  Strategic World Map screen.
 *
 * Shows the crisis level badge, filter tabs, 10-year
 * projection chart, and per-region indicator bars.
 */
public class WorldMapFragment extends Fragment {

    private GameViewModel viewModel;

    private TextView chipCrisisLevel;
    private TabLayout tabLayout;
    private ProjectionChartView chartProjection;
    private ProgressBar pbEconomy, pbEcology, pbHealth, pbStability;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_world_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(root, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        chipCrisisLevel = root.findViewById(R.id.chip_crisis_level);
        tabLayout       = root.findViewById(R.id.tab_layout_map);
        chartProjection = root.findViewById(R.id.chart_projection);
        pbEconomy       = root.findViewById(R.id.pb_na_economy);
        pbEcology       = root.findViewById(R.id.pb_na_ecology);
        pbHealth        = root.findViewById(R.id.pb_na_health);
        pbStability     = root.findViewById(R.id.pb_na_stability);

        setupTabs();
        startCrisisLevelPulse();

        viewModel.getStateLiveData().observe(getViewLifecycleOwner(), this::updateUI);
    }

    private void setupTabs() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                updateChartForTab(tab.getPosition());
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    private void updateChartForTab(int position) {
        if (chartProjection == null) return;
        // Each tab shows a different indicator's 10-year projection
        switch (position) {
            case 0: chartProjection.setMode(ProjectionChartView.Mode.ENVIRONMENT); break;
            case 1: chartProjection.setMode(ProjectionChartView.Mode.ECONOMY);     break;
            case 2: chartProjection.setMode(ProjectionChartView.Mode.STABILITY);   break;
            case 3: chartProjection.setMode(ProjectionChartView.Mode.RESOURCES);   break;
        }
        chartProjection.invalidate();
    }

    /** Animate the crisis level badge with a repeating alpha pulse. */
    private void startCrisisLevelPulse() {
        ObjectAnimator pulse = ObjectAnimator.ofFloat(chipCrisisLevel, "alpha", 1f, 0.5f);
        pulse.setDuration(900);
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.setRepeatMode(ObjectAnimator.REVERSE);
        pulse.setInterpolator(new AccelerateDecelerateInterpolator());
        pulse.start();
    }

    private void updateUI(GameState state) {
        // Crisis level: 1-5 derived from average of inverted indicators
        int avgHealth = (100 - state.getHealthIndex() + 100 - state.getEcologyIndex()
                + 100 - state.getStabilityIndex()) / 3;
        int crisisLevel = Math.max(1, Math.min(5, avgHealth / 20));
        chipCrisisLevel.setText("⚠ CRISIS: " + crisisLevel);

        // Animate progress bars
        animateBar(pbEconomy,   state.getEconomyIndex());
        animateBar(pbEcology,   state.getEcologyIndex());
        animateBar(pbHealth,    state.getHealthIndex());
        animateBar(pbStability, state.getStabilityIndex());

        // Update chart
        if (chartProjection != null) {
            chartProjection.setCurrentState(
                    state.getCo2Ppm(),
                    state.getEconomyIndex(),
                    state.getResilienceScore()
            );
            chartProjection.invalidate();
        }
    }

    private void animateBar(ProgressBar bar, int targetProgress) {
        if (bar == null) return;
        ObjectAnimator anim = ObjectAnimator.ofInt(bar, "progress", bar.getProgress(), targetProgress);
        anim.setDuration(600);
        anim.setInterpolator(new AccelerateDecelerateInterpolator());
        anim.start();
    }
}
