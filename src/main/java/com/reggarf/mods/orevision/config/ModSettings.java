package com.reggarf.mods.orevision.config;

import com.reggarf.mods.orevision.scanner.BoxRenderMode;

public class ModSettings {
    public boolean masterEnabled = false;

    public boolean oresEnabled = true;
    public boolean storageEnabled = true;
    public boolean blocksEnabled = true;
    public boolean entitiesEnabled = false;
    public boolean playersEnabled = true;

    public BoxRenderMode renderMode = BoxRenderMode.BOTH;
    public DepthMode depthMode = DepthMode.THROUGH_WALLS;

    public int scanRadius = 40;
    public int storageRadius = 64;
    public int entityRange = 128;
    public int minY = -64;
    public int maxY = 320;
    public int maxRenderedBlocks = 6000;
    public int scanIntervalMs = 500;

    public float lineWidth = 2.0f;
    public float fillOpacity = 0.20f;
    public float outlineOpacity = 0.95f;

    public boolean tracersEnabled = false;
    public TracerOrigin tracerOrigin = TracerOrigin.CROSSHAIR;
    public boolean storageTracers = false;
    public boolean entityTracers = false;
    public boolean playerTracers = false;

    public boolean labelsEnabled = true;
    public boolean showDistance = true;
    public float labelScale = 1.0f;
    public boolean storageLabels = false;
    public boolean entityLabels = true;
    public boolean entityShowHealth = true;
    public boolean playerLabels = true;

    public boolean hudEnabled = true;
    public HudStyle hudStyle = HudStyle.CARD;

    public boolean brightnessEnabled = false;
    public float brightnessLevel = 1.0f;

    public boolean playerShowSelf = false;
    public boolean playerShowHealth = true;
    public boolean playerShowArmor = true;
    public boolean playerShowInvisible = true;
    public PlayerBoxMode playerBoxMode = PlayerBoxMode.BOX_3D;
    public boolean playerSkeleton = false;
    public PlayerColorMode playerColorMode = PlayerColorMode.CUSTOM;
    public int playerDefaultColor = 0xFFFF4D6D;
    public int playerFriendColor = 0xFF38BDF8;
    public boolean playerUseSneakColor = true;
    public int playerSneakColor = 0xFFFFC857;

    public boolean spectatorWarningEnabled = true;
    public int spectatorRange = 64;

    public void clampAll() {
        if (renderMode == null) renderMode = BoxRenderMode.BOTH;
        if (depthMode == null) depthMode = DepthMode.THROUGH_WALLS;
        if (tracerOrigin == null) tracerOrigin = TracerOrigin.CROSSHAIR;
        if (playerColorMode == null) playerColorMode = PlayerColorMode.CUSTOM;
        if (playerBoxMode == null) playerBoxMode = PlayerBoxMode.BOX_3D;
        if (hudStyle == null) hudStyle = HudStyle.CARD;

        scanRadius = clamp(scanRadius, 8, 96);
        storageRadius = clamp(storageRadius, 8, 128);
        entityRange = clamp(entityRange, 16, 256);
        minY = clamp(minY, -64, 320);
        maxY = clamp(maxY, -64, 320);
        if (minY > maxY) {
            int t = minY;
            minY = maxY;
            maxY = t;
        }
        maxRenderedBlocks = clamp(maxRenderedBlocks, 500, 20000);
        scanIntervalMs = clamp(scanIntervalMs, 200, 2500);
        lineWidth = clamp(lineWidth, 1.0f, 6.0f);
        fillOpacity = clamp(fillOpacity, 0.0f, 1.0f);
        outlineOpacity = clamp(outlineOpacity, 0.0f, 1.0f);
        labelScale = clamp(labelScale, 0.5f, 2.0f);
        brightnessLevel = clamp(brightnessLevel, 0.0f, 1.0f);
        spectatorRange = clamp(spectatorRange, 8, 256);
    }

    public boolean isCategoryEnabled(EspCategory category) {
        return switch (category) {
            case ORES -> oresEnabled;
            case STORAGE -> storageEnabled;
            case BLOCKS -> blocksEnabled;
            case ENTITIES -> entitiesEnabled;
            case PLAYERS -> playersEnabled;
        };
    }

    public void setCategoryEnabled(EspCategory category, boolean enabled) {
        switch (category) {
            case ORES -> oresEnabled = enabled;
            case STORAGE -> storageEnabled = enabled;
            case BLOCKS -> blocksEnabled = enabled;
            case ENTITIES -> entitiesEnabled = enabled;
            case PLAYERS -> playersEnabled = enabled;
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float clamp(float v, float min, float max) {
        if (Float.isNaN(v)) return min;
        return Math.max(min, Math.min(max, v));
    }
}
