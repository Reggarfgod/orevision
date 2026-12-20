package com.reggarf.mods.orevision.config;

public enum DepthMode {
    THROUGH_WALLS("X-Ray"),
    NORMAL("Depth");

    private final String label;

    DepthMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public DepthMode next() {
        return this == THROUGH_WALLS ? NORMAL : THROUGH_WALLS;
    }
}
