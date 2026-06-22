package com.example.globalcrisismanager.engine;

import com.example.globalcrisismanager.model.GameState;
import com.example.globalcrisismanager.model.Policy;

import java.util.List;
import java.util.Random;

/**
 * GameEngine  ──  Core turn-processing simulation.
 *
 * Call {@link #processTurn(GameState)} after the player hits
 * "AUTHORIZE DEPLOYMENT". It:
 *   1. Applies each pending policy's effects to indicators.
 *   2. Deducts costs from funds.
 *   3. Generates a random event (with probability weighted by state health).
 *   4. Advances the year counter.
 *   5. Recalculates the resilience score.
 *   6. Returns a {@link TurnResult} describing what happened.
 */
public class GameEngine {

    private static final int BASE_RANDOM_EVENT_CHANCE = 30; // percent
    private final Random rng;

    public GameEngine() {
        this.rng = new Random();
    }

    // ── Turn Processing ───────────────────────────────────────────────────────

    public TurnResult processTurn(GameState state) {
        TurnResult result = new TurnResult();

        // 1. Apply pending policies
        List<Policy> policies = state.getPendingPolicies();
        for (Policy p : policies) {
            applyPolicy(state, p);
            result.addAppliedPolicy(p.getTitle());
        }
        // Deduct total cost
        state.setFundsMillions(state.getFundsMillions() - state.getPendingCostMillions());
        state.clearPending();

        // 2. Passive degradation each year (simulates ongoing crises)
        applyPassiveDegradation(state);

        // 3. Random event
        int eventChance = BASE_RANDOM_EVENT_CHANCE;
        if (state.getHealthIndex() < 40)   eventChance += 15;
        if (state.getStabilityIndex() < 40) eventChance += 10;
        if (state.getEcologyIndex() < 30)   eventChance += 10;

        if (rng.nextInt(100) < eventChance) {
            RandomEvent event = generateRandomEvent(state);
            applyRandomEvent(state, event);
            result.setRandomEvent(event);
        }

        // 4. Replenish baseline funds for next turn
        state.setFundsMillions(state.getFundsMillions() + 50); // +$50M base income

        // 5. Advance year
        state.setCurrentYear(state.getCurrentYear() + 1);

        // 6. Recalculate resilience
        state.recalculateResilience();

        // 7. Determine game-over condition
        result.setGameOver(checkGameOver(state));
        result.setVictory(checkVictory(state));

        return result;
    }

    // ── Policy Application ────────────────────────────────────────────────────

    private void applyPolicy(GameState state, Policy p) {
        state.setCo2Ppm(state.getCo2Ppm()           + p.getEffectCO2());
        state.setHealthIndex(state.getHealthIndex()  + p.getEffectHealth());
        state.setEconomyIndex(state.getEconomyIndex()+ p.getEffectEconomy());
        state.setStabilityIndex(state.getStabilityIndex() + p.getEffectStability());
        // Ecology: inverse of CO2 effect
        state.setEcologyIndex(state.getEcologyIndex() - p.getEffectCO2() / 5);
    }

    // ── Passive Degradation ───────────────────────────────────────────────────

    private void applyPassiveDegradation(GameState state) {
        // CO2 rises ~2 ppm/year without intervention
        state.setCo2Ppm(state.getCo2Ppm() + 2);
        // Ecology slowly falls if CO2 is high
        if (state.getCo2Ppm() > 420) {
            state.setEcologyIndex(state.getEcologyIndex() - 2);
        }
        // Health drifts down slightly each year
        state.setHealthIndex(state.getHealthIndex() - 1);
    }

    // ── Random Events ─────────────────────────────────────────────────────────

    public enum EventType {
        PANDEMIC,
        DROUGHT,
        MARKET_CRASH,
        NATURAL_DISASTER,
        DIPLOMATIC_BREAKTHROUGH,
        TECH_INNOVATION
    }

    public static class RandomEvent {
        public final EventType type;
        public final String title;
        public final String description;
        public final int healthDelta;
        public final int economyDelta;
        public final int stabilityDelta;
        public final int ecologyDelta;

        public RandomEvent(EventType type, String title, String description,
                           int healthDelta, int economyDelta,
                           int stabilityDelta, int ecologyDelta) {
            this.type = type;
            this.title = title;
            this.description = description;
            this.healthDelta = healthDelta;
            this.economyDelta = economyDelta;
            this.stabilityDelta = stabilityDelta;
            this.ecologyDelta = ecologyDelta;
        }

        public boolean isPositive() {
            return (healthDelta + economyDelta + stabilityDelta + ecologyDelta) > 0;
        }
    }

    private static final RandomEvent[] NEGATIVE_EVENTS = {
        new RandomEvent(EventType.PANDEMIC,
                "New Pathogen Strain Detected",
                "Anomalous biological indicators in major transit hubs. Risk elevated to critical.",
                -20, -5, -8, 0),
        new RandomEvent(EventType.DROUGHT,
                "Mega-Drought in Sub-Saharan Africa",
                "Extended drought conditions are threatening agricultural output and displacing millions.",
                -5, -10, -12, -15),
        new RandomEvent(EventType.MARKET_CRASH,
                "Global Market Volatility Spike",
                "Indices down 8%. Supply chain disruptions linked to recent climate events.",
                0, -18, -10, 0),
        new RandomEvent(EventType.NATURAL_DISASTER,
                "Category 5 Cyclone — Southeast Asia",
                "Catastrophic storm damage reported. Emergency aid deployment required immediately.",
                -12, -8, -15, -5),
    };

    private static final RandomEvent[] POSITIVE_EVENTS = {
        new RandomEvent(EventType.DIPLOMATIC_BREAKTHROUGH,
                "International Climate Accord Signed",
                "Major emitters commit to binding carbon reduction targets. Global morale boosted.",
                +3, +5, +12, +8),
        new RandomEvent(EventType.TECH_INNOVATION,
                "Breakthrough in Fusion Energy",
                "Research consortium announces viable fusion reactor prototype. CO₂ forecast revised downward.",
                +2, +10, +5, +12),
    };

    private RandomEvent generateRandomEvent(GameState state) {
        // Bias toward negative events when indicators are bad
        boolean preferNegative = state.getHealthIndex() < 50
                || state.getEcologyIndex() < 40
                || state.getStabilityIndex() < 45;

        if (preferNegative || rng.nextInt(100) < 70) {
            return NEGATIVE_EVENTS[rng.nextInt(NEGATIVE_EVENTS.length)];
        } else {
            return POSITIVE_EVENTS[rng.nextInt(POSITIVE_EVENTS.length)];
        }
    }

    private void applyRandomEvent(GameState state, RandomEvent event) {
        state.setHealthIndex(state.getHealthIndex()     + event.healthDelta);
        state.setEconomyIndex(state.getEconomyIndex()   + event.economyDelta);
        state.setStabilityIndex(state.getStabilityIndex()+ event.stabilityDelta);
        state.setEcologyIndex(state.getEcologyIndex()   + event.ecologyDelta);
    }

    // ── Win / Loss Conditions ─────────────────────────────────────────────────

    private boolean checkGameOver(GameState state) {
        return state.getHealthIndex() <= 0
                || state.getStabilityIndex() <= 0
                || state.getEconomyIndex() <= 0
                || state.getCurrentYear() > 2024 + state.getTotalTurns();
    }

    private boolean checkVictory(GameState state) {
        return state.getHealthIndex() >= 80
                && state.getEconomyIndex() >= 75
                && state.getStabilityIndex() >= 70
                && state.getEcologyIndex() >= 60
                && state.getCo2Ppm() <= 380;
    }

    // ── TurnResult ────────────────────────────────────────────────────────────

    public static class TurnResult {
        private final List<String> appliedPolicies = new java.util.ArrayList<>();
        private RandomEvent randomEvent;
        private boolean gameOver;
        private boolean victory;

        void addAppliedPolicy(String name)    { appliedPolicies.add(name); }
        void setRandomEvent(RandomEvent e)    { this.randomEvent = e; }
        void setGameOver(boolean v)           { this.gameOver = v; }
        void setVictory(boolean v)            { this.victory = v; }

        public List<String> getAppliedPolicies() { return appliedPolicies; }
        public RandomEvent getRandomEvent()       { return randomEvent; }
        public boolean isGameOver()               { return gameOver; }
        public boolean isVictory()                { return victory; }
        public boolean hasRandomEvent()           { return randomEvent != null; }
    }
}
