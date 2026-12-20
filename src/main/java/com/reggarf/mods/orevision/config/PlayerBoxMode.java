package com.reggarf.mods.orevision.config;

public enum PlayerBoxMode {
    BOX_3D("3D Box"),
    BOX_2D("2D Box"),
    OFF("No Box");

    private final String label;

    PlayerBoxMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public PlayerBoxMode next() {
        PlayerBoxMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public PlayerBoxMode prev() {
        PlayerBoxMode[] values = values();
        return values[(ordinal() + values.length - 1) % values.length];
    }
}
