package com.reggarf.mods.orevision.scanner;

public enum BoxRenderMode {
    OUTLINE("Outline"),
    FILLED("Filled"),
    BOTH("Both"),
    CORNER("Corners");

    private final String label;

    BoxRenderMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public BoxRenderMode next() {
        BoxRenderMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
