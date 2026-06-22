package com.example.globalcrisismanager.ui.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.globalcrisismanager.R;
import com.example.globalcrisismanager.model.GameState;
import com.example.globalcrisismanager.ui.GameViewModel;
import com.example.globalcrisismanager.ui.MainActivity;
import com.example.globalcrisismanager.ui.widget.CircularGaugeView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;

/**
 * DashboardFragment  ──  Global Command Dashboard.
 *
 * Shows the 3-stat header row, threat map, sector gauges,
 * and the "VIEW POLICIES" directive button.
 */
public class DashboardFragment extends Fragment {

    private GameViewModel viewModel;

    private TextView tvYear, tvFunds, tvCO2;
    private CircularGaugeView gaugeEconomy, gaugeEcology, gaugeHealth, gaugeStability;
    private MaterialButton btnViewPolicies;
    private ChipGroup chipGroupFilters;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(root, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        bindViews(root);
        setupClickListeners();
        observeViewModel();
    }

    private void bindViews(View root) {
        tvYear          = root.findViewById(R.id.tv_year);
        tvFunds         = root.findViewById(R.id.tv_funds_stat);
        tvCO2           = root.findViewById(R.id.tv_co2_stat);
        gaugeEconomy    = root.findViewById(R.id.gauge_economy);
        gaugeEcology    = root.findViewById(R.id.gauge_ecology);
        gaugeHealth     = root.findViewById(R.id.gauge_health);
        gaugeStability  = root.findViewById(R.id.gauge_stability);
        btnViewPolicies = root.findViewById(R.id.btn_view_policies);
        chipGroupFilters= root.findViewById(R.id.chip_group_filters);
    }

    private void setupClickListeners() {
        btnViewPolicies.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToPolicy();
            }
        });

        chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            // Filter map overlay — extend here to change map data layer
        });
    }

    private void observeViewModel() {
        viewModel.getStateLiveData().observe(getViewLifecycleOwner(), this::updateUI);
    }

    private void updateUI(GameState state) {
        tvYear.setText(String.valueOf(state.getCurrentYear()));
        tvFunds.setText(state.getFundsLabel());
        tvCO2.setText(String.valueOf(state.getCo2Ppm()));

        // Update circular gauges
        int primaryColor   = requireContext().getColor(R.color.primary);
        int ecologyColor   = requireContext().getColor(R.color.tertiary_container);
        int healthColor    = requireContext().getColor(R.color.secondary_container);
        int stabilityColor = requireContext().getColor(R.color.primary_container);

        gaugeEconomy.setProgress(state.getEconomyIndex(),   primaryColor);
        gaugeEcology.setProgress(state.getEcologyIndex(),   ecologyColor);
        gaugeHealth.setProgress(state.getHealthIndex(),     healthColor);
        gaugeStability.setProgress(state.getStabilityIndex(), stabilityColor);
    }
}
