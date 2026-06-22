package com.example.globalcrisismanager.ui.policy;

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
import com.example.globalcrisismanager.engine.GameEngine;
import com.example.globalcrisismanager.model.Policy;
import com.example.globalcrisismanager.ui.GameViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * PolicyFragment  ──  Policy Command Center screen.
 *
 * Displays the available-funds hero card, all policy cards,
 * and the "AUTHORIZE DEPLOYMENT" sticky button.
 *
 * All state mutations go through {@link GameViewModel}.
 */
public class PolicyFragment extends Fragment {

    private GameViewModel viewModel;

    // ── Views ─────────────────────────────────────────────────────────────────
    private TextView tvFunds;
    private MaterialCardView cardGreen, cardVaccine, cardTrade, cardPeace;
    private MaterialButton btnAuthorize;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_policy, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View root, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(root, savedInstanceState);

        // Shared ViewModel scoped to Activity
        viewModel = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        bindViews(root);
        setupClickListeners();
        observeViewModel();
    }

    // ── View Binding ──────────────────────────────────────────────────────────

    private void bindViews(View root) {
        tvFunds      = root.findViewById(R.id.tv_available_funds);
        cardGreen    = root.findViewById(R.id.card_green_investment);
        cardVaccine  = root.findViewById(R.id.card_vaccination);
        cardTrade    = root.findViewById(R.id.card_trade);
        cardPeace    = root.findViewById(R.id.card_peace);
        btnAuthorize = root.findViewById(R.id.btn_authorize);
    }

    // ── Click Listeners ───────────────────────────────────────────────────────

    private void setupClickListeners() {
        Policy greenPolicy   = findPolicy(1);
        Policy vaccinePolicy = findPolicy(2);
        Policy tradePolicy   = findPolicy(3);
        Policy peacePolicy   = findPolicy(4);

        cardGreen.setOnClickListener(v   -> onPolicyCardClicked(cardGreen, greenPolicy));
        cardVaccine.setOnClickListener(v -> onPolicyCardClicked(cardVaccine, vaccinePolicy));
        cardTrade.setOnClickListener(v   -> onPolicyCardClicked(cardTrade, tradePolicy));
        cardPeace.setOnClickListener(v   -> onPolicyCardClicked(cardPeace, peacePolicy));

        btnAuthorize.setOnClickListener(v -> viewModel.onAuthorizeClicked());
    }

    private void onPolicyCardClicked(MaterialCardView card, Policy policy) {
        if (policy == null) return;
        viewModel.togglePolicy(policy);
        updateCardSelectionState(card, policy.isSelected());
    }

    // ── Visual Selection State ────────────────────────────────────────────────

    private void updateCardSelectionState(MaterialCardView card, boolean selected) {
        if (selected) {
            card.setStrokeColor(requireContext().getColor(R.color.primary));
            card.setStrokeWidth(3);
            card.setCardBackgroundColor(requireContext().getColor(R.color.primary_fixed));
        } else {
            card.setStrokeColor(requireContext().getColor(R.color.outline_variant));
            card.setStrokeWidth(1);
            card.setCardBackgroundColor(requireContext().getColor(R.color.surface_container_lowest));
        }
    }

    // ── ViewModel Observers ───────────────────────────────────────────────────

    private void observeViewModel() {
        // Update funds display whenever state changes
        viewModel.getStateLiveData().observe(getViewLifecycleOwner(), state -> {
            tvFunds.setText(state.getFundsLabel());
            refreshAllCardStates();
        });

        // Show toast messages
        viewModel.getToastMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });

        // Show deploy confirmation dialog
        viewModel.getShowDeployDialog().observe(getViewLifecycleOwner(), show -> {
            if (Boolean.TRUE.equals(show)) showDeployConfirmDialog();
        });

        // Show turn result after deployment
        viewModel.getLastTurnResult().observe(getViewLifecycleOwner(), result -> {
            if (result != null) showTurnResultDialog(result);
        });
    }

    // ── Dialogs ───────────────────────────────────────────────────────────────

    private void showDeployConfirmDialog() {
        String costLabel = viewModel.getPendingCostLabel();
        int policyCount  = viewModel.getGameState().getPendingPolicies().size();

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("⚡ Authorize Deployment")
                .setMessage("You are about to deploy " + policyCount
                        + " polic" + (policyCount == 1 ? "y" : "ies")
                        + " at a cost of " + costLabel + ".\n\nThis action cannot be undone. Confirm?")
                .setPositiveButton("DEPLOY", (dialog, which) -> viewModel.confirmDeployment())
                .setNegativeButton("CANCEL", (dialog, which) -> viewModel.dismissDeployDialog())
                .setCancelable(false)
                .show();
    }

    private void showTurnResultDialog(GameEngine.TurnResult result) {
        if (!isAdded()) return;

        StringBuilder sb = new StringBuilder();

        sb.append("✅ Policies deployed: ")
          .append(String.join(", ", result.getAppliedPolicies()))
          .append("\n\n");

        if (result.hasRandomEvent()) {
            GameEngine.RandomEvent event = result.getRandomEvent();
            sb.append(event.isPositive() ? "🌟 WORLD EVENT\n" : "⚠ WORLD EVENT\n")
              .append(event.title).append("\n")
              .append(event.description).append("\n\n");

            if (event.healthDelta != 0)
                sb.append("Health: ").append(event.healthDelta > 0 ? "+" : "").append(event.healthDelta).append("%\n");
            if (event.economyDelta != 0)
                sb.append("Economy: ").append(event.economyDelta > 0 ? "+" : "").append(event.economyDelta).append("%\n");
            if (event.stabilityDelta != 0)
                sb.append("Stability: ").append(event.stabilityDelta > 0 ? "+" : "").append(event.stabilityDelta).append("%\n");
        }

        String title = result.isVictory() ? "🌍 GLOBAL STABILITY ACHIEVED"
                     : result.isGameOver() ? "💀 WORLD COLLAPSE"
                     : "Year " + viewModel.getGameState().getCurrentYear() + " Report";

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setMessage(sb.toString().trim())
                .setPositiveButton("CONTINUE", null)
                .show();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Policy findPolicy(int id) {
        for (Policy p : viewModel.getAllPolicies()) {
            if (p.getId() == id) return p;
        }
        return null;
    }

    /** Re-syncs all card border/bg states from the ViewModel's policy list. */
    private void refreshAllCardStates() {
        refreshCard(cardGreen,   findPolicy(1));
        refreshCard(cardVaccine, findPolicy(2));
        refreshCard(cardTrade,   findPolicy(3));
        refreshCard(cardPeace,   findPolicy(4));
    }

    private void refreshCard(MaterialCardView card, Policy policy) {
        if (card == null || policy == null) return;
        updateCardSelectionState(card, policy.isSelected());
    }
}
