package com.example.globalcrisismanager.ui.crisislog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.globalcrisismanager.R;
import com.example.globalcrisismanager.model.GameState;
import com.example.globalcrisismanager.ui.GameViewModel;
import com.example.globalcrisismanager.ui.widget.CircularGaugeView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

/**
 * IntelLogFragment  ──  Intel & Crisis Log screen.
 *
 * Shows the Global Resilience Score gauge, quick delta stats,
 * and the live news-feed / event cards.
 */
public class IntelLogFragment extends Fragment {

    private GameViewModel viewModel;
    private CircularGaugeView gaugeResilience;
    private TextView tvHealthDelta, tvEconDelta;
    private MaterialButton btnFilter;
    private MaterialCardView cardPandemic, cardEconomy;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_intel_log, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(root, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        gaugeResilience = root.findViewById(R.id.gauge_resilience);
        tvHealthDelta   = root.findViewById(R.id.tv_health_delta);
        tvEconDelta     = root.findViewById(R.id.tv_econ_delta);
        btnFilter       = root.findViewById(R.id.btn_filter);
        cardPandemic    = root.findViewById(R.id.card_event_pandemic);
        cardEconomy     = root.findViewById(R.id.card_event_economy);

        btnFilter.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Filter coming soon", Toast.LENGTH_SHORT).show());

        cardPandemic.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Navigate to Policy to respond", Toast.LENGTH_SHORT).show());
        cardEconomy.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Navigate to Policy to respond", Toast.LENGTH_SHORT).show());

        root.findViewById(R.id.btn_respond_pandemic).setOnClickListener(v -> {
            if (getActivity() != null) {
                // Navigate to Policy screen
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container,
                                new com.example.globalcrisismanager.ui.policy.PolicyFragment())
                        .commit();
            }
        });

        viewModel.getStateLiveData().observe(getViewLifecycleOwner(), this::updateUI);
    }

    private void updateUI(GameState state) {
        int primaryColor = requireContext().getColor(R.color.primary);
        gaugeResilience.setProgressWithLabel(
                state.getResilienceScore(),
                primaryColor,
                state.getResilienceScore() + "%",
                "Stable"
        );

        // Health delta (compare to a baseline of 70)
        int healthDiff = state.getHealthIndex() - 70;
        tvHealthDelta.setText((healthDiff >= 0 ? "+" : "") + healthDiff + "%");
        tvHealthDelta.setTextColor(requireContext().getColor(
                healthDiff >= 0 ? R.color.primary : R.color.tertiary));

        // Economy delta (compare to baseline of 65)
        int econDiff = state.getEconomyIndex() - 65;
        tvEconDelta.setText((econDiff >= 0 ? "+" : "") + econDiff + "%");
        tvEconDelta.setTextColor(requireContext().getColor(
                econDiff >= 0 ? R.color.primary : R.color.tertiary));
    }
}
