package com.reggarf.mods.orevision.config;

public enum TracerOrigin {
    CROSSHAIR("Crosshair"),
    BOTTOM("Bottom");

    private final String label;

    TracerOrigin(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public TracerOrigin next() {
        return this == CROSSHAIR ? BOTTOM : CROSSHAIR;
    }
}
