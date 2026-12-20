package com.reggarf.mods.orevision.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class UiTheme {

    // Neutral black/charcoal translucent glass + classic Sodium mint accent (#94E4D3)
    public static final int BACKDROP_TOP = 0x70000000;
    public static final int BACKDROP_BOTTOM = 0x99000000;
    public static final int BAR_BG = 0xD0000000;
    public static final int SURFACE_BG = 0xB8000000;
    public static final int SURFACE_HOVER = 0xDC1C1C1C;
    public static final int CARD_BG = 0xDC0A0A0A;
    public static final int INPUT_BG = 0xC8080808;
    public static final int MODAL_BG = 0xEC0C0C0C;
    public static final int BACKDROP = 0x90000000;

    public static final int BORDER = 0xFF2F2F2F;
    public static final int BORDER_STRONG = 0xFF4A4A4A;
    public static final int DIVIDER = 0x33FFFFFF;

    public static final int ACCENT = 0xFF94E4D3;       // Classic Sodium pale mint
    public static final int ACCENT_ALT = 0xFF6DD5BE;   // Slightly deeper mint
    public static final int ACCENT_DIM = 0x2694E4D3;
    public static final int SUCCESS = 0xFF6AD89B;      // Sodium Low-impact green
    public static final int WARNING = 0xFFF5B759;      // Sodium Medium-impact amber
    public static final int DANGER = 0xFFFF6B6B;       // Sodium High-impact red

    public static final int TEXT_PRIMARY = 0xFFFFFFFF;
    public static final int TEXT_SECONDARY = 0xFFD0D0D0;
    public static final int TEXT_MUTED = 0xFF9A9A9A;

    private UiTheme() {
    }

    public static void drawBorder(GuiGraphics gfx, int x, int y, int w, int h, int color) {
        gfx.fill(x, y, x + w, y + 1, color);
        gfx.fill(x, y + h - 1, x + w, y + h, color);
        gfx.fill(x, y + 1, x + 1, y + h - 1, color);
        gfx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void drawPanel(GuiGraphics gfx, int x, int y, int w, int h, int bg, int border) {
        gfx.fill(x, y, x + w, y + h, bg);
        if (border != 0) {
            drawBorder(gfx, x, y, w, h, border);
        }
    }

    /** Crisp Sodium-style translucent black row with clean outline highlight on hover. */
    public static void drawOptionRow(
            GuiGraphics gfx, int x, int y, int w, int h,
            boolean hovered, boolean active, int accent
    ) {
        int bg = hovered ? SURFACE_HOVER : SURFACE_BG;
        gfx.fill(x, y, x + w, y + h, bg);
        if (hovered) {
            drawBorder(gfx, x, y, w, h, 0xFFE0E0E0);
            gfx.fill(x, y, x + 2, y + h, accent);
        } else if (active) {
            gfx.fill(x, y, x + 2, y + h, accent);
        }
    }

    /** Sodium-style minimalist square checkbox (white outline when OFF, solid mint fill when ON). */
    public static void drawSquareToggle(GuiGraphics gfx, int x, int y, int size, boolean on, int accent, boolean hovered) {
        int frameColor = on ? accent : (hovered ? 0xFFFFFFFF : 0xFFC0C0C0);
        gfx.fill(x, y, x + size, y + size, 0x80000000);
        drawBorder(gfx, x, y, size, size, frameColor);
        if (on) {
            int pad = 2;
            gfx.fill(x + pad, y + pad, x + size - pad, y + size - pad, accent);
        } else if (hovered) {
            int pad = 3;
            gfx.fill(x + pad, y + pad, x + size - pad, y + size - pad, 0x44FFFFFF);
        }
    }

    /** Thin horizontal track slider matching Sodium's slider control. */
    public static void drawThinSlider(
            GuiGraphics gfx, Font font,
            int trackX, int centerY, int trackW,
            String valueText, int valueX, int valueW,
            double normalized, boolean hovered, boolean dragging, int accent
    ) {
        double t = Math.max(0.0, Math.min(1.0, normalized));
        int trackH = 2;
        int trackY = centerY - trackH / 2;

        gfx.fill(trackX, trackY, trackX + trackW, trackY + trackH, 0xFF4A4A4A);

        int fillW = (int) Math.round(trackW * t);
        if (fillW > 0) {
            gfx.fill(trackX, trackY, trackX + fillW, trackY + trackH, accent);
        }

        int thumbW = (hovered || dragging) ? 4 : 3;
        int thumbH = (hovered || dragging) ? 12 : 10;
        int thumbX = Math.max(trackX, Math.min(trackX + trackW - thumbW, trackX + fillW - thumbW / 2));
        int thumbY = centerY - thumbH / 2;
        gfx.fill(thumbX, thumbY, thumbX + thumbW, thumbY + thumbH, (hovered || dragging) ? 0xFFFFFFFF : accent);

        int vw = font.width(valueText);
        gfx.drawString(font, valueText, valueX + valueW - vw, centerY - 4,
                (hovered || dragging) ? TEXT_PRIMARY : TEXT_SECONDARY, true);
    }

    /** Boxed slim slider used inside the compact StyleEditorScreen modal. */
    public static void drawSlider(
            GuiGraphics gfx, Font font,
            int x, int y, int w, int h,
            String label, String valueText,
            double normalized, boolean hovered, boolean dragging, int accent
    ) {
        double t = Math.max(0.0, Math.min(1.0, normalized));
        drawPanel(gfx, x, y, w, h, INPUT_BG, (hovered || dragging) ? accent : BORDER);

        int fillW = (int) Math.round((w - 2) * t);
        if (fillW > 0) {
            gfx.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, withAlpha(accent, dragging ? 0x55 : 0x33));
        }
        int knobX = Math.max(x + 1, Math.min(x + w - 3, x + fillW));
        gfx.fill(knobX, y + 1, knobX + 2, y + h - 1, accent);

        gfx.drawString(font, label, x + 6, y + (h - 8) / 2, TEXT_PRIMARY, true);
        int vw = font.width(valueText);
        gfx.drawString(font, valueText, x + w - vw - 6, y + (h - 8) / 2, TEXT_PRIMARY, true);
    }

    /** Minimalist `< Value >` cycle readout matching Sodium's cycling controls. */
    public static void drawCycleControl(
            GuiGraphics gfx, Font font,
            int x, int y, int w, int h,
            String value, boolean hovered, int accent
    ) {
        if (hovered) {
            gfx.fill(x, y, x + w, y + h, withAlpha(accent, 0x1E));
            drawBorder(gfx, x, y, w, h, withAlpha(accent, 0x77));
        }
        int textY = y + (h - 8) / 2;
        int arrowColor = hovered ? accent : TEXT_MUTED;
        gfx.drawString(font, "<", x + 5, textY, arrowColor, true);
        gfx.drawString(font, ">", x + w - 10, textY, arrowColor, true);
        int vw = font.width(value);
        gfx.drawString(font, value, x + (w - vw) / 2, textY, hovered ? TEXT_PRIMARY : accent, true);
    }

    /** Flat top-bar tab with Sodium's crisp bottom mint underline. */
    public static void drawUnderlineTab(
            GuiGraphics gfx, Font font,
            int x, int y, int w, int h,
            String label, boolean selected, boolean hovered, int accent, boolean showDot, boolean dotOn
    ) {
        if (hovered && !selected) {
            gfx.fill(x, y, x + w, y + h, 0x1FFFFFFF);
        } else if (selected) {
            gfx.fill(x, y, x + w, y + h, withAlpha(accent, 0x14));
        }

        int tx = x + 6;
        if (showDot) {
            gfx.fill(tx, y + (h - 4) / 2, tx + 4, y + (h - 4) / 2 + 4, dotOn ? accent : 0xFF4A4A4A);
            tx += 7;
        }
        int fg = selected ? TEXT_PRIMARY : (hovered ? TEXT_PRIMARY : TEXT_SECONDARY);
        gfx.drawString(font, label, tx, y + (h - 8) / 2, fg, true);

        if (selected) {
            gfx.fill(x + 2, y + h - 2, x + w - 2, y + h, accent);
        } else if (hovered) {
            gfx.fill(x + 4, y + h - 1, x + w - 4, y + h, 0x88FFFFFF);
        }
    }

    /** Flat neutral translucent button with crisp hover outline. */
    public static void drawButton(
            GuiGraphics gfx, Font font,
            int x, int y, int w, int h,
            String label, boolean hovered, boolean active, int accent
    ) {
        int bg = active ? withAlpha(accent, 0x2F) : (hovered ? 0xE6222222 : 0xB8000000);
        int border = active ? accent : (hovered ? 0xFFE0E0E0 : BORDER);
        int fg = active ? TEXT_PRIMARY : (hovered ? 0xFFFFFFFF : TEXT_SECONDARY);
        drawPanel(gfx, x, y, w, h, bg, border);
        int tw = font.width(label);
        gfx.drawString(font, label, x + (w - tw) / 2, y + (h - 8) / 2, fg, true);
    }

    /** Filled Sodium mint primary button (Done / Save). */
    public static void drawAccentButton(
            GuiGraphics gfx, Font font,
            int x, int y, int w, int h,
            String label, boolean hovered, int color
    ) {
        int bg = hovered ? brighten(color, 18) : color;
        gfx.fill(x, y, x + w, y + h, bg);
        drawBorder(gfx, x, y, w, h, hovered ? 0xFFFFFFFF : brighten(color, 26));
        int tw = font.width(label);
        gfx.drawString(font, label, x + (w - tw) / 2, y + (h - 8) / 2, 0xFF0A1412, false);
    }

    /** Minimalist pill chip for header status toggles and inline controls. */
    public static void drawPill(
            GuiGraphics gfx, Font font,
            int x, int y, int w, int h,
            String label, boolean selected, boolean hovered, int accent
    ) {
        int bg = selected ? withAlpha(accent, 0x2B) : (hovered ? 0xDC222222 : 0xB8000000);
        int border = selected ? accent : (hovered ? 0xFFE0E0E0 : BORDER);
        int fg = selected ? TEXT_PRIMARY : (hovered ? TEXT_PRIMARY : TEXT_SECONDARY);
        drawPanel(gfx, x, y, w, h, bg, border);
        int tw = font.width(label);
        gfx.drawString(font, label, x + (w - tw) / 2, y + (h - 8) / 2, fg, true);
    }

    public static void drawAlphaCheckerboard(GuiGraphics gfx, int x, int y, int w, int h, int cell) {
        for (int yy = y; yy < y + h; yy += cell) {
            int ch = Math.min(cell, y + h - yy);
            for (int xx = x; xx < x + w; xx += cell) {
                int cw = Math.min(cell, x + w - xx);
                boolean light = (((xx - x) / cell) + ((yy - y) / cell)) % 2 == 0;
                gfx.fill(xx, yy, xx + cw, yy + ch, light ? 0xFFBFBFBF : 0xFF666666);
            }
        }
    }

    public static void drawColorSwatch(GuiGraphics gfx, int x, int y, int w, int h, int argb, boolean hovered) {
        drawAlphaCheckerboard(gfx, x + 1, y + 1, w - 2, h - 2, 4);
        gfx.fill(x + 1, y + 1, x + w - 1, y + h - 1, argb);
        drawBorder(gfx, x, y, w, h, hovered ? 0xFFFFFFFF : BORDER_STRONG);
    }

    public static String clip(Font font, String text, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        String dots = "...";
        int available = Math.max(0, maxWidth - font.width(dots));
        return font.plainSubstrByWidth(text, available) + dots;
    }

    public static int withAlpha(int argb, int alpha) {
        return ((alpha & 0xFF) << 24) | (argb & 0xFFFFFF);
    }

    public static int brighten(int argb, int delta) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, Math.max(0, ((argb >> 16) & 0xFF) + delta));
        int g = Math.min(255, Math.max(0, ((argb >> 8) & 0xFF) + delta));
        int b = Math.min(255, Math.max(0, (argb & 0xFF) + delta));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
