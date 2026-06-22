package com.example.globalcrisismanager.ui;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.globalcrisismanager.engine.GameEngine;
import com.example.globalcrisismanager.model.GameState;
import com.example.globalcrisismanager.model.Policy;
import com.example.globalcrisismanager.R;

import java.util.ArrayList;
import java.util.List;

/**
 * GameViewModel  ──  Shared across all Fragments via MainActivity.
 *
 * Holds the single {@link GameState} instance, the policy catalogue,
 * and exposes LiveData so Fragments can react to state changes
 * without tight coupling.
 */
public class GameViewModel extends ViewModel {

    // ── Engine ────────────────────────────────────────────────────────────────
    private final GameEngine engine = new GameEngine();

    // ── State ─────────────────────────────────────────────────────────────────
    private final GameState gameState = new GameState();

    // ── LiveData Observables ──────────────────────────────────────────────────
    private final MutableLiveData<GameState> stateLiveData = new MutableLiveData<>(gameState);
    private final MutableLiveData<GameEngine.TurnResult> lastTurnResult = new MutableLiveData<>();
    private final MutableLiveData<String> toastMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> showDeployDialog = new MutableLiveData<>(false);

    // ── Policy Catalogue ─────────────────────────────────────────────────────
    private final List<Policy> allPolicies = new ArrayList<>();

    public GameViewModel() {
        buildPolicyCatalogue();
    }

    private void buildPolicyCatalogue() {
        allPolicies.add(new Policy(
                1, "Green Investment",
                "Subsidize renewable infrastructure",
                -30, Policy.Category.ENVIRONMENT, R.drawable.ic_eco,
                /* CO2 */ -10, /* Health */ +2, /* Economy */ -3, /* Stability */ +4
        ));
        allPolicies.add(new Policy(
                2, "Vaccination Drive",
                "Accelerate regional rollout program",
                -15, Policy.Category.HEALTH, R.drawable.ic_vaccines,
                /* CO2 */ 0, /* Health */ +20, /* Economy */ -2, /* Stability */ +5
        ));
        allPolicies.add(new Policy(
                3, "Trade Agreement",
                "Open new supply chain corridors",
                -45, Policy.Category.ECONOMY, R.drawable.ic_handshake,
                /* CO2 */ +5, /* Health */ 0, /* Economy */ +18, /* Stability */ +8
        ));
        allPolicies.add(new Policy(
                4, "Peace Initiative",
                "Mediate regional conflict zones",
                -25, Policy.Category.DIPLOMACY, R.drawable.ic_peace,
                /* CO2 */ 0, /* Health */ +5, /* Economy */ +4, /* Stability */ +20
        ));
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public LiveData<GameState> getStateLiveData()              { return stateLiveData; }
    public LiveData<GameEngine.TurnResult> getLastTurnResult() { return lastTurnResult; }
    public LiveData<String> getToastMessage()                  { return toastMessage; }
    public LiveData<Boolean> getShowDeployDialog()             { return showDeployDialog; }
    public GameState getGameState()                            { return gameState; }
    public List<Policy> getAllPolicies()                        { return allPolicies; }

    /** Toggle selection on a policy card. Shows toast if player can't afford it. */
    public void togglePolicy(Policy policy) {
        if (policy.isSelected()) {
            policy.setSelected(false);
            gameState.removePendingPolicy(policy);
        } else {
            int pendingCost = gameState.getPendingCostMillions() + Math.abs(policy.getCostMillions());
            if (pendingCost > gameState.getFundsMillions()) {
                toastMessage.setValue("Insufficient funds: need $" + pendingCost + "M, have $"
                        + gameState.getFundsMillions() + "M");
                return;
            }
            policy.setSelected(true);
            gameState.addPendingPolicy(policy);
        }
        stateLiveData.setValue(gameState);
    }

    /** Called when player presses "AUTHORIZE DEPLOYMENT". Shows confirm dialog if policies selected. */
    public void onAuthorizeClicked() {
        if (gameState.getPendingPolicies().isEmpty()) {
            toastMessage.setValue("Select at least one policy before deploying.");
            return;
        }
        showDeployDialog.setValue(true);
    }

    /** Actually process the turn after player confirms deploy dialog. */
    public void confirmDeployment() {
        showDeployDialog.setValue(false);
        GameEngine.TurnResult result = engine.processTurn(gameState);
        lastTurnResult.setValue(result);
        stateLiveData.setValue(gameState);
    }

    public void dismissDeployDialog() {
        showDeployDialog.setValue(false);
    }

    /** Convenience: funds label for the UI */
    public String getFundsLabel() {
        return gameState.getFundsLabel();
    }

    /** Returns pending cost label, e.g. "-$45M" */
    public String getPendingCostLabel() {
        int cost = gameState.getPendingCostMillions();
        return cost > 0 ? "-$" + cost + "M" : "FREE";
    }
}
