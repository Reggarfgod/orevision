package com.reggarf.mods.orevision.config;

import com.reggarf.mods.orevision.scanner.BoxRenderMode;

public class TargetEntry {
    public boolean enabled = true;
    public int color = 0xFFFFFFFF;
    public boolean tracer = false;
    public boolean label = false;
    /** Null means inherit global render mode from ModSettings. */
    public BoxRenderMode styleOverride = null;

    public TargetEntry() {
    }

    public TargetEntry(boolean enabled, int color) {
        this.enabled = enabled;
        this.color = color;
    }

    public TargetEntry(boolean enabled, int color, boolean tracer, boolean label, BoxRenderMode styleOverride) {
        this.enabled = enabled;
        this.color = color;
        this.tracer = tracer;
        this.label = label;
        this.styleOverride = styleOverride;
    }

    public TargetEntry copy() {
        return new TargetEntry(enabled, color, tracer, label, styleOverride);
    }
}
