package com.reggarf.mods.orevision.config;

public enum EspCategory {
    ORES("Ores", 0xFF38E8FF),
    STORAGE("Storage", 0xFFF59E0B),
    BLOCKS("Blocks", 0xFFA78BFA),
    ENTITIES("Entities", 0xFFFB7185),
    PLAYERS("Players", 0xFF4ADE80);

    private final String label;
    private final int accentColor;

    EspCategory(String label, int accentColor) {
        this.label = label;
        this.accentColor = accentColor;
    }

    public String label() {
        return label;
    }

    public int accentColor() {
        return accentColor;
    }
}
