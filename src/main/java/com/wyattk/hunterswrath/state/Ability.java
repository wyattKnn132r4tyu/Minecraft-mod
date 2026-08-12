package com.wyattk.hunterswrath.state;

/** The three abilities that share the cooldown system. Bloodlust is gated by Ruin stacks instead. */
public enum Ability {

    RAVAGE("Ravage"),
    FEAR_OF_THE_HUNT("Fear of the Hunt"),
    DEADLY_PURSUIT("Deadly Pursuit");

    private final String displayName;

    Ability(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
