package com.example.globalcrisismanager.model;

/**
 * Represents a deployable policy in the Global Crisis Manager game.
 * Matches the policy cards shown in the Policy Command Center screen.
 */
public class Policy {

    public enum Category {
        ENVIRONMENT,
        HEALTH,
        ECONOMY,
        DIPLOMACY
    }

    private final int id;
    private final String title;
    private final String description;
    private final int costMillions;   // negative = spend, positive = gain
    private final Category category;
    private final int iconResId;
    private boolean selected;

    // Effects on world indicators (delta values, e.g. +5 means +5%)
    private final int effectCO2;
    private final int effectHealth;
    private final int effectEconomy;
    private final int effectStability;

    public Policy(int id, String title, String description, int costMillions,
                  Category category, int iconResId,
                  int effectCO2, int effectHealth, int effectEconomy, int effectStability) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.costMillions = costMillions;
        this.category = category;
        this.iconResId = iconResId;
        this.effectCO2 = effectCO2;
        this.effectHealth = effectHealth;
        this.effectEconomy = effectEconomy;
        this.effectStability = effectStability;
        this.selected = false;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public int getId()             { return id; }
    public String getTitle()       { return title; }
    public String getDescription() { return description; }
    public int getCostMillions()   { return costMillions; }
    public Category getCategory()  { return category; }
    public int getIconResId()      { return iconResId; }
    public boolean isSelected()    { return selected; }
    public int getEffectCO2()      { return effectCO2; }
    public int getEffectHealth()   { return effectHealth; }
    public int getEffectEconomy()  { return effectEconomy; }
    public int getEffectStability(){ return effectStability; }

    public void setSelected(boolean selected) { this.selected = selected; }

    /** Human-readable cost string, e.g. "-$30M" */
    public String getCostLabel() {
        if (costMillions < 0) {
            return "-$" + Math.abs(costMillions) + "M";
        } else if (costMillions > 0) {
            return "+$" + costMillions + "M";
        }
        return "FREE";
    }
}
