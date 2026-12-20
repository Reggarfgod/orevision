package com.reggarf.mods.orevision.config;

public enum HudStyle {
    CARD("Card"),
    CHIPS("Chips"),
    MINIMAL("Minimal");

    private final String label;

    HudStyle(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public HudStyle next() {
        HudStyle[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public HudStyle prev() {
        HudStyle[] values = values();
        return values[(ordinal() + values.length - 1) % values.length];
    }
}
