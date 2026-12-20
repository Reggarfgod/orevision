package com.reggarf.mods.orevision.client;

import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.keybinds.Keybinds;
import com.reggarf.mods.orevision.util.ClientCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

import java.util.Locale;

/**
 * Smooth hold-to-zoom camera controller with mouse-wheel zoom level adjustment.
 */
public final class ZoomController {

    private static final double DEFAULT_FACTOR = 0.25; // 4.0x zoom
    private static final double MIN_FACTOR = 0.04;     // 25.0x max zoom
    private static final double MAX_FACTOR = 0.85;     // ~1.2x min zoom
    private static final double SCROLL_STEP = 0.84;

    private static double targetFactor = DEFAULT_FACTOR;
    private static double currentFactor = 1.0;
    private static boolean wasZooming = false;
    private static long lastFrameNs = 0L;
    private static boolean joinHintShown = false;
    private static long hintUntilMs = 0L;

    private ZoomController() {
    }

    public static void reset() {
        targetFactor = DEFAULT_FACTOR;
        currentFactor = 1.0;
        wasZooming = false;
        lastFrameNs = 0L;
        hintUntilMs = 0L;
    }

    public static void showJoinHint() {
        if (OreVisionConfig.isKilled() || joinHintShown) return;
        joinHintShown = true;
        hintUntilMs = System.currentTimeMillis() + 6000L;
    }

    public static boolean shouldShowJoinHint() {
        return !OreVisionConfig.isKilled() && !isZooming() && System.currentTimeMillis() < hintUntilMs;
    }

    public static boolean isZooming() {
        if (OreVisionConfig.isKilled()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) return false;
        if (ClientCompat.getScreen(mc) != null) return false;
        return Keybinds.ZOOM != null && Keybinds.ZOOM.isDown();
    }

    public static void tick(Minecraft mc) {
        if (OreVisionConfig.isKilled() || mc.level == null || mc.player == null) {
            reset();
            return;
        }
        boolean active = isZooming();
        if (active) {
            hintUntilMs = 0L;
        }
        if (wasZooming && !active) {
            targetFactor = DEFAULT_FACTOR;
        }
        wasZooming = active;
    }

    /**
     * Adjusts zoom level when scrolling while holding the zoom key.
     * Returns {@code true} if the scroll event was consumed (preventing hotbar switching).
     */
    public static boolean handleScroll(double yOffset) {
        if (!isZooming() || yOffset == 0.0) return false;
        double steps = Math.min(4.0, Math.abs(yOffset));
        double mult = Math.pow(SCROLL_STEP, steps);
        if (yOffset > 0.0) {
            targetFactor = Mth.clamp(targetFactor * mult, MIN_FACTOR, MAX_FACTOR);
        } else {
            targetFactor = Mth.clamp(targetFactor / mult, MIN_FACTOR, MAX_FACTOR);
        }
        return true;
    }

    /**
     * Returns the smoothly interpolated FOV multiplier for the current frame.
     */
    public static double fovFactor() {
        if (OreVisionConfig.isKilled()) {
            reset();
            return 1.0;
        }
        long now = System.nanoTime();
        double dt = lastFrameNs == 0L ? 0.016 : Math.min(0.1, Math.max(0.0, (now - lastFrameNs) / 1_000_000_000.0));
        lastFrameNs = now;

        boolean active = isZooming();
        if (active) {
            hintUntilMs = 0L;
        }
        if (wasZooming && !active) {
            targetFactor = DEFAULT_FACTOR;
        }
        wasZooming = active;

        double goal = active ? targetFactor : 1.0;
        double lerpAlpha = 1.0 - Math.exp(-dt * 14.0);
        currentFactor += (goal - currentFactor) * lerpAlpha;
        if (!active && Math.abs(currentFactor - 1.0) < 0.001) {
            currentFactor = 1.0;
        }
        return Mth.clamp(currentFactor, MIN_FACTOR, 1.0);
    }

    /**
     * Scales mouse turning sensitivity smoothly when zoomed in.
     */
    public static double sensitivityFactor() {
        if (!isZooming() && currentFactor >= 0.99) return 1.0;
        return Mth.clamp(currentFactor, MIN_FACTOR, 1.0);
    }

    public static String zoomLabel() {
        double power = 1.0 / Math.max(MIN_FACTOR, targetFactor);
        return String.format(Locale.ROOT, "%.1fx", power);
    }
}
