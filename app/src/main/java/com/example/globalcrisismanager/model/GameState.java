package com.example.globalcrisismanager.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Single source of truth for the current game state.
 * Passed between Fragments via the shared ViewModel.
 */
public class GameState {

    // ── Turn counters ────────────────────────────────────────────────────────
    private int currentYear;
    private int totalTurns;

    // ── Resources ────────────────────────────────────────────────────────────
    private int fundsMillions;          // available budget

    // ── Global Indicators (0–100 scale) ─────────────────────────────────────
    private int co2Ppm;                 // raw ppm (start: 400)
    private int healthIndex;            // 0–100 (start: 70)
    private int economyIndex;           // 0–100 (start: 65)
    private int stabilityIndex;         // 0–100 (start: 54)
    private int ecologyIndex;           // 0–100 (start: 32)
    private int resilienceScore;        // computed from above

    // ── Selected policies this turn ──────────────────────────────────────────
    private final List<Policy> pendingPolicies = new ArrayList<>();

    // ── Default starting state ───────────────────────────────────────────────
    public GameState() {
        this.currentYear   = 2024;
        this.totalTurns    = 10;
        this.fundsMillions = 100;
        this.co2Ppm        = 400;
        this.healthIndex   = 70;
        this.economyIndex  = 65;
        this.stabilityIndex= 54;
        this.ecologyIndex  = 32;
        recalculateResilience();
    }

    // ── Resilience = weighted avg of all indicators ───────────────────────────
    public void recalculateResilience() {
        // Health 30%, Economy 25%, Stability 25%, Ecology 20%
        this.resilienceScore = (int)(
                healthIndex   * 0.30 +
                economyIndex  * 0.25 +
                stabilityIndex* 0.25 +
                ecologyIndex  * 0.20
        );
    }

    // ── Policy queue management ───────────────────────────────────────────────
    public void addPendingPolicy(Policy p) {
        if (!pendingPolicies.contains(p)) {
            pendingPolicies.add(p);
        }
    }

    public void removePendingPolicy(Policy p) {
        pendingPolicies.remove(p);
    }

    public void clearPending() {
        for (Policy p : pendingPolicies) p.setSelected(false);
        pendingPolicies.clear();
    }

    /** Total cost of all currently queued policies */
    public int getPendingCostMillions() {
        int total = 0;
        for (Policy p : pendingPolicies) total += Math.abs(p.getCostMillions());
        return total;
    }

    public boolean canAffordPending() {
        return getPendingCostMillions() <= fundsMillions;
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────
    public int getCurrentYear()     { return currentYear; }
    public int getTotalTurns()      { return totalTurns; }
    public int getFundsMillions()   { return fundsMillions; }
    public int getCo2Ppm()          { return co2Ppm; }
    public int getHealthIndex()     { return healthIndex; }
    public int getEconomyIndex()    { return economyIndex; }
    public int getStabilityIndex()  { return stabilityIndex; }
    public int getEcologyIndex()    { return ecologyIndex; }
    public int getResilienceScore() { return resilienceScore; }
    public List<Policy> getPendingPolicies() { return pendingPolicies; }

    public void setCurrentYear(int y)      { this.currentYear = y; }
    public void setFundsMillions(int f)    { this.fundsMillions = f; }
    public void setCo2Ppm(int v)           { this.co2Ppm = v; }
    public void setHealthIndex(int v)      { this.healthIndex    = clamp(v); }
    public void setEconomyIndex(int v)     { this.economyIndex   = clamp(v); }
    public void setStabilityIndex(int v)   { this.stabilityIndex = clamp(v); }
    public void setEcologyIndex(int v)     { this.ecologyIndex   = clamp(v); }

    private int clamp(int v) { return Math.max(0, Math.min(100, v)); }

    /** Formatted funds string for display */
    public String getFundsLabel() {
        return "$" + fundsMillions + "M";
    }
}
