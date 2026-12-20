package com.reggarf.mods.orevision.config;

public class PlayerEntry {
    public boolean enabled = true;
    public boolean friend = false;
    /** Zero means use default player/friend color. */
    public int color = 0;
    public boolean tracer = false;
    public boolean label = true;

    public PlayerEntry() {
    }

    public PlayerEntry(boolean enabled, boolean friend, int color, boolean tracer, boolean label) {
        this.enabled = enabled;
        this.friend = friend;
        this.color = color;
        this.tracer = tracer;
        this.label = label;
    }

    public PlayerEntry copy() {
        return new PlayerEntry(enabled, friend, color, tracer, label);
    }
}
