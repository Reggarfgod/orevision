package com.reggarf.mods.orevision.client;

import com.reggarf.mods.orevision.config.HudStyle;
import com.reggarf.mods.orevision.config.ModSettings;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.config.PlayerBoxMode;
import com.reggarf.mods.orevision.keybinds.Keybinds;
import com.reggarf.mods.orevision.scanner.BlockScanner;
import com.reggarf.mods.orevision.scanner.EspRenderer;
import com.reggarf.mods.orevision.util.ClientCompat;
import com.reggarf.mods.orevision.util.ColorUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class HudOverlay {

    private HudOverlay() {
    }

    public static void render(GuiGraphics gfx, DeltaTracker deltaTracker) {
        if (OreVisionConfig.isKilled()) return;
        Minecraft mc = Minecraft.getInstance();
        if (ClientCompat.isHudHidden(mc) || mc.level == null || mc.player == null) return;

        ModSettings s = OreVisionConfig.settings();
        // Draw screen-projected 2D player boxes underneath the corner status HUD.
        if (s.masterEnabled && s.playersEnabled && s.playerBoxMode == PlayerBoxMode.BOX_2D) {
            renderPlayerBoxes2D(gfx, s);
        }

        // Spectator nearby warning works independently of X-Ray / corner HUD toggles.
        if (s.spectatorWarningEnabled) {
            renderSpectatorWarning(gfx, mc, s);
        }

        boolean zooming = ZoomController.isZooming();
        // Always show live zoom controls pill while zooming, and a brief one-time tip on first world join.
        if (zooming || ZoomController.shouldShowJoinHint()) {
            renderZoomHint(gfx, mc, zooming);
        }

        if (!s.hudEnabled || (!s.masterEnabled && !s.brightnessEnabled && !zooming)) return;

        Font font = mc.font;
        List<HudEntry> entries = collectHudEntries(s);
        HudStyle style = s.hudStyle != null ? s.hudStyle : HudStyle.CARD;

        switch (style) {
            case CARD -> renderHudCard(gfx, font, s, entries);
            case CHIPS -> renderHudChips(gfx, font, s, entries);
            case MINIMAL -> renderHudMinimal(gfx, font, s, entries);
        }
    }

    private static List<HudEntry> collectHudEntries(ModSettings s) {
        List<HudEntry> entries = new ArrayList<>();
        if (s.masterEnabled) {
            if (s.oresEnabled) {
                int c = BlockScanner.getOreCount();
                entries.add(new HudEntry("Ores", String.valueOf(c), c > 0));
            }
            if (s.storageEnabled) {
                int c = BlockScanner.getStorageCount();
                entries.add(new HudEntry("Storage", String.valueOf(c), c > 0));
            }
            if (s.blocksEnabled && (!OreVisionConfig.blocks().isEmpty() || BlockScanner.getBlockCount() > 0)) {
                int c = BlockScanner.getBlockCount();
                entries.add(new HudEntry("Blocks", String.valueOf(c), c > 0));
            }
            if (s.entitiesEnabled) {
                int c = BlockScanner.getEntityCount();
                entries.add(new HudEntry("Entities", String.valueOf(c), c > 0));
            }
            if (s.playersEnabled) {
                int c = BlockScanner.getPlayerCount();
                entries.add(new HudEntry("Players", String.valueOf(c), c > 0));
            }
        }
        if (s.brightnessEnabled) {
            entries.add(new HudEntry("Bright", Math.round(s.brightnessLevel * 100) + "%", true, 0xFFF5B759));
        }
        if (ZoomController.isZooming()) {
            entries.add(new HudEntry("Zoom", ZoomController.zoomLabel(), true, 0xFF94E4D3));
        }
        return entries;
    }

    /** Sleek vertical compact status card matching Sodium's neutral black-glass + mint aesthetic. */
    private static void renderHudCard(GuiGraphics gfx, Font font, ModSettings s, List<HudEntry> entries) {
        int x = 8;
        int y = 8;
        int padX = 7;
        int headerH = 16;
        int rowH = 11;

        String title = "OreVision";
        String meta = s.masterEnabled ? s.scanRadius + "m" : "OFF";

        int cardW = font.width(title) + 14 + font.width(meta) + padX * 2;
        for (HudEntry e : entries) {
            int rowW = 7 + font.width(e.label) + 12 + font.width(e.value) + padX * 2;
            if (rowW > cardW) cardW = rowW;
        }
        cardW = Math.max(98, cardW);

        int bodyH = entries.isEmpty() ? 14 : entries.size() * rowH + 6;
        int cardH = headerH + bodyH;

        // Card container
        gfx.fill(x, y, x + cardW, y + cardH, 0xC4080808);
        gfx.fill(x, y, x + cardW, y + headerH, 0xE20F0F0F);
        // Hairline neutral border + mint header underline
        drawRectOutline(gfx, x, y, x + cardW, y + cardH, 0x44FFFFFF);
        gfx.fill(x + 1, y + headerH - 1, x + cardW - 1, y + headerH, s.masterEnabled ? 0xFF94E4D3 : 0xFFF5B759);

        // Header status dot + title + right-aligned scan radius / OFF
        gfx.fill(x + padX, y + 6, x + padX + 4, y + 10, s.masterEnabled ? 0xFF94E4D3 : 0xFFF5B759);
        gfx.drawString(font, title, x + padX + 8, y + 4, 0xFFFFFFFF, true);
        int mw = font.width(meta);
        gfx.drawString(font, meta, x + cardW - padX - mw, y + 4, s.masterEnabled ? 0xFF94E4D3 : 0xFFF5B759, true);

        int ry = y + headerH + 3;
        if (entries.isEmpty()) {
            gfx.drawString(font, "No modules", x + padX, ry + 1, 0xFF9A9A9A, true);
            return;
        }

        for (HudEntry e : entries) {
            int barColor = e.active ? e.accent : 0xFF4A4A4A;
            gfx.fill(x + padX, ry + 1, x + padX + 2, ry + 8, barColor);
            gfx.drawString(font, e.label, x + padX + 6, ry + 1, e.active ? 0xFFD8D8D8 : 0xFF8C8C8C, true);
            int vw = font.width(e.value);
            gfx.drawString(font, e.value, x + cardW - padX - vw, ry + 1, e.active ? 0xFFFFFFFF : 0xFF7A7A7A, true);
            ry += rowH;
        }
    }

    /** Separated floating pill chips arranged horizontally in the top-left corner. */
    private static void renderHudChips(GuiGraphics gfx, Font font, ModSettings s, List<HudEntry> entries) {
        int x = 8;
        int y = 8;
        int h = 15;
        int gap = 3;

        String title = "OreVision";
        int bw = font.width(title) + 18;
        int brandAccent = s.masterEnabled ? 0xFF94E4D3 : 0xFFF5B759;
        gfx.fill(x, y, x + bw, y + h, 0xD80A0A0A);
        gfx.fill(x, y, x + bw, y + 1, brandAccent);
        drawRectOutline(gfx, x, y, x + bw, y + h, 0x33FFFFFF);
        gfx.fill(x + 5, y + 5, x + 9, y + 9, brandAccent);
        gfx.drawString(font, title, x + 13, y + 4, 0xFFFFFFFF, true);
        x += bw + gap;

        for (HudEntry e : entries) {
            int lw = font.width(e.label);
            int vw = font.width(e.value);
            int cw = lw + vw + 15;
            gfx.fill(x, y, x + cw, y + h, 0xC4080808);
            drawRectOutline(gfx, x, y, x + cw, y + h, e.active ? 0x44FFFFFF : 0x26FFFFFF);
            if (e.active) {
                gfx.fill(x + 1, y + h - 2, x + cw - 1, y + h - 1, e.accent);
            }
            gfx.drawString(font, e.label, x + 5, y + 4, e.active ? 0xFFBDBDBD : 0xFF7A7A7A, true);
            gfx.drawString(font, e.value, x + 5 + lw + 5, y + 4, e.active ? 0xFFFFFFFF : 0xFF8C8C8C, true);
            x += cw + gap;
        }
    }

    /** Ultra-clean background-free corner readout with crisp drop shadows. */
    private static void renderHudMinimal(GuiGraphics gfx, Font font, ModSettings s, List<HudEntry> entries) {
        int x = 9;
        int y = 8;
        int headerColor = s.masterEnabled ? 0xFF94E4D3 : 0xFFF5B759;
        gfx.drawString(font, s.masterEnabled ? "OreVision  " + s.scanRadius + "m" : "OreVision  OFF", x, y, headerColor, true);
        y += 10;
        for (HudEntry e : entries) {
            String line = e.label + " " + e.value;
            gfx.drawString(font, line, x, y, e.active ? 0xFFFFFFFF : 0xFF9A9A9A, true);
            y += 9;
        }
    }

    private record HudEntry(String label, String value, boolean active, int accent) {
        HudEntry(String label, String value, boolean active) {
            this(label, value, active, 0xFF94E4D3);
        }
    }

    private static void renderPlayerBoxes2D(GuiGraphics gfx, ModSettings s) {
        List<EspRenderer.ScreenBox2D> boxes = EspRenderer.getScreenBoxes2D();
        if (boxes.isEmpty()) return;

        for (EspRenderer.ScreenBox2D b : boxes) {
            int x1 = Math.round(b.x1());
            int y1 = Math.round(b.y1());
            int x2 = Math.round(b.x2());
            int y2 = Math.round(b.y2());
            if (x2 <= x1 + 1 || y2 <= y1 + 1) continue;

            if (s.fillOpacity > 0.02f) {
                gfx.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, ColorUtil.withAlpha(b.color(), s.fillOpacity * 0.65f));
            }

            int mainColor = ColorUtil.withAlpha(b.color(), Math.max(0.25f, s.outlineOpacity));
            // Crisp dark backing frame + colored 2D outline
            drawRectOutline(gfx, x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xCC000000);
            drawRectOutline(gfx, x1, y1, x2, y2, mainColor);
            if (x2 - x1 > 4 && y2 - y1 > 4) {
                drawRectOutline(gfx, x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0xAA000000);
            }

            if (b.showHpBar() && y2 - y1 >= 8) {
                int barX = x1 - 5;
                int barH = y2 - y1;
                int fillH = Math.max(1, Math.round(barH * b.hpRatio()));
                gfx.fill(barX - 1, y1 - 1, barX + 3, y2 + 1, 0xCC000000);
                gfx.fill(barX, y1, barX + 2, y2, 0x881A1A1A);
                gfx.fill(barX, y2 - fillH, barX + 2, y2, ColorUtil.healthColor(b.hpRatio()));
            }
        }
    }

    private static void drawRectOutline(GuiGraphics gfx, int x1, int y1, int x2, int y2, int color) {
        gfx.fill(x1, y1, x2, y1 + 1, color);
        gfx.fill(x1, y2 - 1, x2, y2, color);
        gfx.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
        gfx.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
    }

    private static void renderSpectatorWarning(GuiGraphics gfx, Minecraft mc, ModSettings s) {
        double maxDistSq = (double) s.spectatorRange * s.spectatorRange;
        List<SpectatorAlert> alerts = new ArrayList<>();

        for (AbstractClientPlayer p : mc.level.players()) {
            if (p == mc.player) continue;
            if (!p.isSpectator()) continue;
            double distSq = p.distanceToSqr(mc.player);
            if (distSq > maxDistSq) continue;
            alerts.add(new SpectatorAlert(p.getGameProfile().getName(), Math.sqrt(distSq)));
        }
        if (alerts.isEmpty()) return;

        alerts.sort(Comparator.comparingDouble(SpectatorAlert::distance));

        StringBuilder msg = new StringBuilder();
        if (alerts.size() == 1) {
            SpectatorAlert a = alerts.get(0);
            msg.append("SPECTATOR NEARBY: ").append(a.name).append(" (").append(Math.round(a.distance)).append("m)");
        } else {
            msg.append(alerts.size()).append(" SPECTATORS NEARBY: ");
            int shown = Math.min(2, alerts.size());
            for (int i = 0; i < shown; i++) {
                if (i > 0) msg.append(", ");
                SpectatorAlert a = alerts.get(i);
                msg.append(a.name).append(" (").append(Math.round(a.distance)).append("m)");
            }
            if (alerts.size() > shown) {
                msg.append(" +").append(alerts.size() - shown).append(" more");
            }
        }

        Font font = mc.font;
        String text = msg.toString();
        int screenW = mc.getWindow().getGuiScaledWidth();
        int maxW = Math.max(120, screenW - 24);
        if (font.width(text) > maxW - 22) {
            text = font.plainSubstrByWidth(text, Math.max(20, maxW - 30)) + "...";
        }

        int w = font.width(text) + 24;
        int h = 18;
        int x = (screenW - w) / 2;
        int y = 26;

        // Subtle pulse on border/indicator using wall time
        boolean pulse = (System.currentTimeMillis() / 350L) % 2L == 0L;
        int accent = pulse ? 0xFFFF6B6B : 0xFFF5B759;

        gfx.fill(x, y, x + w, y + h, 0xE60A0A0A);
        gfx.fill(x, y, x + 3, y + h, accent);
        gfx.fill(x + w - 1, y, x + w, y + h, accent);
        gfx.fill(x, y, x + w, y + 1, accent);
        gfx.fill(x, y + h - 1, x + w, y + h, accent);

        gfx.drawString(font, "!", x + 9, y + 5, accent, true);
        gfx.drawString(font, text, x + 17, y + 5, 0xFFFFFFFF, true);
    }

    private static void renderZoomHint(GuiGraphics gfx, Minecraft mc, boolean zooming) {
        Font font = mc.font;
        String key = Keybinds.ZOOM != null ? Keybinds.ZOOM.getTranslatedKeyMessage().getString() : "C";
        String text = zooming
                ? "Zoom " + ZoomController.zoomLabel() + "  ·  Scroll: Farther / Closer  ·  Release [" + key + "]"
                : "Tip: Hold [" + key + "] to Zoom  ·  Scroll Up/Down: Farther / Closer";

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int maxW = Math.max(120, screenW - 24);
        if (font.width(text) > maxW - 18) {
            text = font.plainSubstrByWidth(text, Math.max(20, maxW - 26)) + "...";
        }

        int w = font.width(text) + 18;
        int h = 16;
        int x = (screenW - w) / 2;
        int y = Math.max(48, screenH - 58);
        int accent = 0xFF94E4D3;

        gfx.fill(x, y, x + w, y + h, 0xCC0A0A0A);
        gfx.fill(x, y, x + 2, y + h, accent);
        gfx.fill(x + w - 1, y, x + w, y + h, 0x6694E4D3);
        gfx.fill(x, y, x + w, y + 1, 0x6694E4D3);
        gfx.fill(x, y + h - 1, x + w, y + h, 0x6694E4D3);

        gfx.drawString(font, text, x + 9, y + 4, zooming ? 0xFFFFFFFF : 0xFFE2E8F0, true);
    }

    private record SpectatorAlert(String name, double distance) {
    }
}
