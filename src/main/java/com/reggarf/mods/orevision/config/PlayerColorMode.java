package com.reggarf.mods.orevision.config;

public enum PlayerColorMode {
    CUSTOM("Custom"),
    HEALTH("Health"),
    TEAM("Team");

    private final String label;

    PlayerColorMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public PlayerColorMode next() {
        PlayerColorMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
