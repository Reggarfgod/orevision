package com.reggarf.mods.orevision.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.scanner.BoxRenderMode;
import com.reggarf.mods.orevision.util.ClientCompat;
import com.reggarf.mods.orevision.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?} else {
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL11;
//?}

import org.jetbrains.annotations.Nullable;

public class StyleEditorScreen extends Screen {

    public interface SaveCallback {
        void onSave(int color, boolean enabled, boolean tracer, boolean label, @Nullable BoxRenderMode styleOverride);
    }

    public interface RemoveCallback {
        void onRemove();
    }

    private final Screen parent;
    private final String displayName;
    private final String subtitle;
    @Nullable
    private final ItemStack icon;
    private final int defaultColor;
    private final boolean showEntryOptions;
    private final boolean showStyleOverride;
    private final SaveCallback onSave;
    @Nullable
    private final RemoveCallback onRemove;

    private float hue;
    private float sat;
    private float val;
    private int alpha;

    private boolean entryEnabled;
    private boolean entryTracer;
    private boolean entryLabel;
    @Nullable
    private BoxRenderMode styleOverride;

    private EditBox hexBox;
    private boolean updatingHex = false;

    private int px, py, pw, ph;
    private int svX, svY, svSize;
    private int hueX, hueY, hueW, hueH;
    private int sliderX, sliderW, previewH, rY, gY, bY, aY, hexY, sliderH;
    private int paletteX, paletteY, swSize, swGap;
    private int optY, footY;

    private int dragTarget = 0; // 0 none, 1 SV, 2 hue, 3 R, 4 G, 5 B, 6 A

    public StyleEditorScreen(
            Screen parent,
            String displayName,
            String subtitle,
            @Nullable ItemStack icon,
            int initialColor,
            int defaultColor,
            boolean showEntryOptions,
            boolean showStyleOverride,
            boolean entryEnabled,
            boolean entryTracer,
            boolean entryLabel,
            @Nullable BoxRenderMode styleOverride,
            SaveCallback onSave,
            @Nullable RemoveCallback onRemove
    ) {
        super(Component.literal("Edit Style"));
        this.parent = parent;
        this.displayName = displayName;
        this.subtitle = subtitle;
        this.icon = icon;
        this.defaultColor = defaultColor;
        this.showEntryOptions = showEntryOptions;
        this.showStyleOverride = showStyleOverride;
        this.entryEnabled = entryEnabled;
        this.entryTracer = entryTracer;
        this.entryLabel = entryLabel;
        this.styleOverride = styleOverride;
        this.onSave = onSave;
        this.onRemove = onRemove;
        applyArgb(initialColor);
    }

    private void applyArgb(int argb) {
        int a = (argb >>> 24) & 0xFF;
        this.alpha = a == 0 ? 255 : a;
        float[] hsv = ColorUtil.rgbToHsv(argb);
        this.hue = hsv[0];
        this.sat = hsv[1];
        this.val = hsv[2];
    }

    private int currentArgb() {
        int rgb = ColorUtil.hsvToRgb(hue, sat, val);
        return ((alpha & 0xFF) << 24) | rgb;
    }

    private void syncHexBox() {
        if (hexBox == null) return;
        updatingHex = true;
        hexBox.setValue(ColorUtil.formatHex(currentArgb(), true));
        updatingHex = false;
    }

    @Override
    protected void init() {
        pw = Math.min(396, Math.max(300, width - 20));
        ph = showEntryOptions ? Math.min(276, Math.max(216, height - 16)) : Math.min(246, Math.max(190, height - 16));
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        // Bottom-up layout guarantees zero overlap between footer, options row, palette, and picker.
        footY = py + ph - 28;
        optY = showEntryOptions ? (footY - 29) : footY;

        swGap = 3;
        swSize = Math.max(10, Math.min(18, (pw - 28 - 15 * swGap) / 16));
        int totalSwW = 16 * swSize + 15 * swGap;
        paletteX = px + (pw - totalSwW) / 2;
        paletteY = (showEntryOptions ? optY - 9 : footY - 10) - swSize;

        svX = px + 14;
        svY = py + 44;
        svSize = Math.max(72, Math.min(130, paletteY - 8 - svY));

        hueX = svX + svSize + 8;
        hueY = svY;
        hueW = 16;
        hueH = svSize;

        sliderX = hueX + hueW + 12;
        sliderW = (px + pw - 14) - sliderX;

        int rightAvail = paletteY - 8 - svY;
        int step = rightAvail >= 114 ? 18 : 16;
        sliderH = step - 3;
        previewH = Math.max(14, Math.min(18, rightAvail - step * 4 - 24));
        rY = svY + previewH + 5;
        gY = rY + step;
        bY = gY + step;
        aY = bY + step;
        hexY = aY + step + 3;

        int hexW = Math.max(70, sliderW - 40);
        hexBox = new EditBox(font, sliderX + 45, hexY + 4, Math.max(60, hexW - 10), 12, Component.literal("Hex"));
        hexBox.setBordered(false);
        hexBox.setMaxLength(9);
        hexBox.setValue(ColorUtil.formatHex(currentArgb(), true));
        hexBox.setTextColor(UiTheme.TEXT_PRIMARY);
        hexBox.setResponder(text -> {
            if (updatingHex) return;
            Integer parsed = ColorUtil.parseHex(text, alpha);
            if (parsed != null) {
                applyArgb(parsed);
            }
        });
        addRenderableWidget(hexBox);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    //? if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        // Prevent vanilla blur from blurring the modal color picker over its parent screen.
    }

    @Override
    public void extractRenderState(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        if (parent != null) {
            parent.extractRenderState(gfx, -999, -999, partialTick);
        }
        renderModalContent(gfx, mouseX, mouseY);
        super.extractRenderState(gfx, mouseX, mouseY, partialTick);
    }
    *///?} else {
    @Override
    public void renderBackground(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        // Prevent vanilla 1.21 menu blur from blurring the modal color picker over its parent screen.
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        if (parent != null) {
            parent.render(gfx, -999, -999, partialTick);
            // Flush parent batches (EditBox text, 3D item icons) and clear depth so nothing bleeds over this modal.
            gfx.flush();
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        }
        renderModalContent(gfx, mouseX, mouseY);
        super.render(gfx, mouseX, mouseY, partialTick);
    }
    //?}

    private void renderModalContent(GuiGraphics gfx, int mouseX, int mouseY) {
        gfx.fill(0, 0, width, height, 0x9905080F);

        UiTheme.drawPanel(gfx, px, py, pw, ph, UiTheme.MODAL_BG, UiTheme.BORDER_STRONG);
        gfx.fill(px + 1, py + 1, px + pw - 1, py + 3, currentArgb() | 0xFF000000);

        // Header
        gfx.fill(px + 1, py + 3, px + pw - 1, py + 36, UiTheme.BAR_BG);
        gfx.fill(px + 1, py + 36, px + pw - 1, py + 37, UiTheme.DIVIDER);
        int textX = px + 14;
        if (icon != null && !icon.isEmpty()) {
            gfx.renderItem(icon, px + 12, py + 11);
            textX = px + 34;
        }
        gfx.drawString(font, UiTheme.clip(font, displayName, pw - 90), textX, py + 9, UiTheme.TEXT_PRIMARY, false);
        gfx.drawString(font, UiTheme.clip(font, subtitle, pw - 90), textX, py + 21, UiTheme.TEXT_MUTED, false);

        // Close button
        int closeX = px + pw - 24;
        int closeY = py + 10;
        boolean closeHover = UiTheme.inside(mouseX, mouseY, closeX, closeY, 16, 16);
        UiTheme.drawButton(gfx, font, closeX, closeY, 16, 16, "x", closeHover, false, UiTheme.DANGER);

        // 2D Saturation / Value picker (rendered cleanly as fast strips)
        int step = 3;
        for (int yy = 0; yy < svSize; yy += step) {
            int ch = Math.min(step, svSize - yy);
            float v = 1.0f - (yy / (float) Math.max(1, svSize - 1));
            for (int xx = 0; xx < svSize; xx += step) {
                int cw = Math.min(step, svSize - xx);
                float s = xx / (float) Math.max(1, svSize - 1);
                int c = 0xFF000000 | ColorUtil.hsvToRgb(hue, s, v);
                gfx.fill(svX + xx, svY + yy, svX + xx + cw, svY + yy + ch, c);
            }
        }
        UiTheme.drawBorder(gfx, svX - 1, svY - 1, svSize + 2, svSize + 2, UiTheme.BORDER_STRONG);

        // SV reticle
        int rx = svX + Math.round(sat * (svSize - 1));
        int ry = svY + Math.round((1.0f - val) * (svSize - 1));
        gfx.fill(rx - 4, ry - 4, rx + 5, ry + 5, 0xFF000000);
        gfx.fill(rx - 3, ry - 3, rx + 4, ry + 4, 0xFFFFFFFF);
        gfx.fill(rx - 2, ry - 2, rx + 3, ry + 3, 0xFF000000 | ColorUtil.hsvToRgb(hue, sat, val));

        // Hue rainbow bar
        for (int yy = 0; yy < hueH; yy++) {
            float hh = yy / (float) Math.max(1, hueH - 1);
            gfx.fill(hueX, hueY + yy, hueX + hueW, hueY + yy + 1, 0xFF000000 | ColorUtil.hsvToRgb(hh, 1.0f, 1.0f));
        }
        UiTheme.drawBorder(gfx, hueX - 1, hueY - 1, hueW + 2, hueH + 2, UiTheme.BORDER_STRONG);
        int hy = hueY + Math.round(hue * (hueH - 1));
        gfx.fill(hueX - 2, hy - 1, hueX + hueW + 2, hy + 2, 0xFFFFFFFF);
        gfx.fill(hueX - 1, hy, hueX + hueW + 1, hy + 1, 0xFF000000);

        // Preview swatch (left solid outline color, right translucent fill preview)
        int cur = currentArgb();
        UiTheme.drawAlphaCheckerboard(gfx, sliderX, svY, sliderW, previewH, 4);
        int half = sliderW / 2;
        gfx.fill(sliderX, svY, sliderX + half, svY + previewH, cur | 0xFF000000);
        gfx.fill(sliderX + half, svY, sliderX + sliderW, svY + previewH, cur);
        UiTheme.drawBorder(gfx, sliderX, svY, sliderW, previewH, cur | 0xFF000000);

        // RGB + Alpha sliders
        int r = (cur >> 16) & 0xFF;
        int g = (cur >> 8) & 0xFF;
        int b = cur & 0xFF;
        UiTheme.drawSlider(gfx, font, sliderX, rY, sliderW, sliderH, "R", String.valueOf(r), r / 255.0,
                UiTheme.inside(mouseX, mouseY, sliderX, rY, sliderW, sliderH), dragTarget == 3, 0xFFFB7185);
        UiTheme.drawSlider(gfx, font, sliderX, gY, sliderW, sliderH, "G", String.valueOf(g), g / 255.0,
                UiTheme.inside(mouseX, mouseY, sliderX, gY, sliderW, sliderH), dragTarget == 4, 0xFF4ADE80);
        UiTheme.drawSlider(gfx, font, sliderX, bY, sliderW, sliderH, "B", String.valueOf(b), b / 255.0,
                UiTheme.inside(mouseX, mouseY, sliderX, bY, sliderW, sliderH), dragTarget == 5, 0xFF60A5FA);
        UiTheme.drawSlider(gfx, font, sliderX, aY, sliderW, sliderH, "A", String.valueOf(alpha), alpha / 255.0,
                UiTheme.inside(mouseX, mouseY, sliderX, aY, sliderW, sliderH), dragTarget == 6, 0xFFE2E8F0);

        gfx.drawString(font, "HEX", sliderX, hexY + 4, UiTheme.TEXT_SECONDARY, false);
        int hexW = Math.max(70, sliderW - 40);
        UiTheme.drawPanel(gfx, sliderX + 40, hexY, hexW, 16, UiTheme.INPUT_BG,
                hexBox.isFocused() ? (currentArgb() | 0xFF000000) : UiTheme.BORDER_STRONG);

        // Palette (1 clean row x 16)
        for (int i = 0; i < ColorUtil.PRESET_PALETTE.length; i++) {
            int sx = paletteX + i * (swSize + swGap);
            int sy = paletteY;
            int pc = ColorUtil.PRESET_PALETTE[i];
            boolean hover = UiTheme.inside(mouseX, mouseY, sx, sy, swSize, swSize);
            gfx.fill(sx, sy, sx + swSize, sy + swSize, pc);
            UiTheme.drawBorder(gfx, sx, sy, swSize, swSize, hover ? 0xFFFFFFFF : UiTheme.BORDER);
        }

        // Entry options strip
        if (showEntryOptions) {
            gfx.fill(px + 14, optY - 5, px + pw - 14, optY - 4, UiTheme.BORDER);

            int cx = px + 14;
            UiTheme.drawPill(gfx, font, cx, optY, 60, 18, "Enabled", entryEnabled,
                    UiTheme.inside(mouseX, mouseY, cx, optY, 60, 18), UiTheme.SUCCESS);
            cx += 65;
            UiTheme.drawPill(gfx, font, cx, optY, 56, 18, "Tracer", entryTracer,
                    UiTheme.inside(mouseX, mouseY, cx, optY, 56, 18), UiTheme.ACCENT);
            cx += 61;
            UiTheme.drawPill(gfx, font, cx, optY, 50, 18, "Label", entryLabel,
                    UiTheme.inside(mouseX, mouseY, cx, optY, 50, 18), UiTheme.WARNING);
            if (showStyleOverride) {
                cx += 55;
                int styleW = (px + pw - 14) - cx;
                String styleText = "Style: " + (styleOverride == null ? "Global" : styleOverride.label());
                UiTheme.drawPill(gfx, font, cx, optY, styleW, 18, styleText, styleOverride != null,
                        UiTheme.inside(mouseX, mouseY, cx, optY, styleW, 18), UiTheme.ACCENT);
            }
        }

        // Footer buttons
        gfx.fill(px + 1, footY - 6, px + pw - 1, footY - 5, UiTheme.BORDER);

        int bx = px + 14;
        UiTheme.drawButton(gfx, font, bx, footY, 62, 20, "Reset",
                UiTheme.inside(mouseX, mouseY, bx, footY, 62, 20), false, UiTheme.WARNING);
        if (onRemove != null) {
            bx += 68;
            UiTheme.drawButton(gfx, font, bx, footY, 66, 20, "Remove",
                    UiTheme.inside(mouseX, mouseY, bx, footY, 66, 20), false, UiTheme.DANGER);
        }

        int saveX = px + pw - 74;
        int cancelX = saveX - 66;
        UiTheme.drawButton(gfx, font, cancelX, footY, 60, 20, "Cancel",
                UiTheme.inside(mouseX, mouseY, cancelX, footY, 60, 20), false, UiTheme.TEXT_SECONDARY);
        UiTheme.drawAccentButton(gfx, font, saveX, footY, 60, 20, "Save",
                UiTheme.inside(mouseX, mouseY, saveX, footY, 60, 20), UiTheme.ACCENT);

    }

    //? if >=26.1 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && handleMouseClick(event.x(), event.y(), event.button(), event, doubleClick)) return true;
        return super.mouseClicked(event, doubleClick);
    }

    private boolean handleMouseClick(double mouseX, double mouseY, int button, MouseButtonEvent rawEvent, boolean doubleClick) {
    *///?} else {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && handleMouseClick(mouseX, mouseY, button)) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleMouseClick(double mouseX, double mouseY, int button) {
    //?}

        // Close button
        if (UiTheme.inside(mouseX, mouseY, px + pw - 24, py + 10, 16, 16)) {
            onClose();
            return true;
        }

        // Hex input box outer padding click
        int hexW = Math.max(70, sliderW - 40);
        if (UiTheme.inside(mouseX, mouseY, sliderX + 40, hexY, hexW, 16)) {
            setFocused(hexBox);
            hexBox.setFocused(true);
            //? if >=26.1 {
            /*hexBox.mouseClicked(rawEvent, doubleClick);
            *///?} else {
            hexBox.mouseClicked(mouseX, mouseY, button);
            //?}
            return true;
        }

        if (UiTheme.inside(mouseX, mouseY, svX, svY, svSize, svSize)) {
            dragTarget = 1;
            updateDrag(mouseX, mouseY);
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, hueX, hueY, hueW, hueH)) {
            dragTarget = 2;
            updateDrag(mouseX, mouseY);
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, sliderX, rY, sliderW, sliderH)) {
            dragTarget = 3;
            updateDrag(mouseX, mouseY);
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, sliderX, gY, sliderW, sliderH)) {
            dragTarget = 4;
            updateDrag(mouseX, mouseY);
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, sliderX, bY, sliderW, sliderH)) {
            dragTarget = 5;
            updateDrag(mouseX, mouseY);
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, sliderX, aY, sliderW, sliderH)) {
            dragTarget = 6;
            updateDrag(mouseX, mouseY);
            return true;
        }

        // Palette click
        for (int i = 0; i < ColorUtil.PRESET_PALETTE.length; i++) {
            int sx = paletteX + i * (swSize + swGap);
            int sy = paletteY;
            if (UiTheme.inside(mouseX, mouseY, sx, sy, swSize, swSize)) {
                int oldAlpha = alpha;
                applyArgb(ColorUtil.PRESET_PALETTE[i]);
                alpha = oldAlpha;
                syncHexBox();
                return true;
            }
        }

        // Entry options clicks
        if (showEntryOptions) {
            int cx = px + 14;
            if (UiTheme.inside(mouseX, mouseY, cx, optY, 60, 18)) {
                entryEnabled = !entryEnabled;
                return true;
            }
            cx += 65;
            if (UiTheme.inside(mouseX, mouseY, cx, optY, 56, 18)) {
                entryTracer = !entryTracer;
                return true;
            }
            cx += 61;
            if (UiTheme.inside(mouseX, mouseY, cx, optY, 50, 18)) {
                entryLabel = !entryLabel;
                return true;
            }
            if (showStyleOverride) {
                cx += 55;
                int styleW = (px + pw - 14) - cx;
                if (UiTheme.inside(mouseX, mouseY, cx, optY, styleW, 18)) {
                    if (styleOverride == null) styleOverride = BoxRenderMode.OUTLINE;
                    else if (styleOverride == BoxRenderMode.CORNER) styleOverride = null;
                    else styleOverride = styleOverride.next();
                    return true;
                }
            }
        }

        // Footer buttons
        int bx = px + 14;
        if (UiTheme.inside(mouseX, mouseY, bx, footY, 62, 20)) {
            applyArgb(defaultColor);
            styleOverride = null;
            syncHexBox();
            return true;
        }
        if (onRemove != null) {
            bx += 68;
            if (UiTheme.inside(mouseX, mouseY, bx, footY, 66, 20)) {
                onRemove.onRemove();
                OreVisionConfig.markDirty();
                OreVisionConfig.save();
                onClose();
                return true;
            }
        }

        int saveX = px + pw - 74;
        int cancelX = saveX - 66;
        if (UiTheme.inside(mouseX, mouseY, cancelX, footY, 60, 20)) {
            onClose();
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, saveX, footY, 60, 20)) {
            onSave.onSave(currentArgb(), entryEnabled, entryTracer, entryLabel, styleOverride);
            OreVisionConfig.markDirty();
            OreVisionConfig.save();
            onClose();
            return true;
        }

        return false;
    }

    //? if >=26.1 {
    /*@Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragTarget != 0) {
            updateDrag(event.x(), event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragTarget != 0) {
            dragTarget = 0;
            return true;
        }
        return super.mouseReleased(event);
    }
    *///?} else {
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragTarget != 0) {
            updateDrag(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragTarget != 0) {
            dragTarget = 0;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
    //?}

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = scrollY > 0 ? 1 : (scrollY < 0 ? -1 : 0);
        if (step == 0) return false;

        if (UiTheme.inside(mouseX, mouseY, hueX, hueY, hueW, hueH)) {
            hue = Mth.clamp(hue - step * 0.02f, 0.0f, 0.9999f);
            syncHexBox();
            return true;
        }
        int delta = step * 5;
        if (UiTheme.inside(mouseX, mouseY, sliderX, rY, sliderW, sliderH)) {
            adjustChannel(3, delta);
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, sliderX, gY, sliderW, sliderH)) {
            adjustChannel(4, delta);
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, sliderX, bY, sliderW, sliderH)) {
            adjustChannel(5, delta);
            return true;
        }
        if (UiTheme.inside(mouseX, mouseY, sliderX, aY, sliderW, sliderH)) {
            adjustChannel(6, delta);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void adjustChannel(int target, int delta) {
        if (target == 6) {
            alpha = Mth.clamp(alpha + delta, 0, 255);
        } else {
            int cur = currentArgb();
            int r = (cur >> 16) & 0xFF;
            int g = (cur >> 8) & 0xFF;
            int b = cur & 0xFF;
            if (target == 3) r = Mth.clamp(r + delta, 0, 255);
            else if (target == 4) g = Mth.clamp(g + delta, 0, 255);
            else b = Mth.clamp(b + delta, 0, 255);
            applyArgb(ColorUtil.packArgb(alpha, r, g, b));
        }
        syncHexBox();
    }

    private void updateDrag(double mx, double my) {
        if (dragTarget == 1) {
            sat = Mth.clamp((float) (mx - svX) / Math.max(1, svSize - 1), 0.0f, 1.0f);
            val = Mth.clamp(1.0f - (float) (my - svY) / Math.max(1, svSize - 1), 0.0f, 1.0f);
            syncHexBox();
        } else if (dragTarget == 2) {
            hue = Mth.clamp((float) (my - hueY) / Math.max(1, hueH - 1), 0.0f, 0.9999f);
            syncHexBox();
        } else if (dragTarget >= 3 && dragTarget <= 6) {
            int val255 = Mth.clamp((int) Math.round(((mx - sliderX) / Math.max(1, sliderW)) * 255.0), 0, 255);
            if (dragTarget == 6) {
                alpha = val255;
            } else {
                int cur = currentArgb();
                int r = (cur >> 16) & 0xFF;
                int g = (cur >> 8) & 0xFF;
                int b = cur & 0xFF;
                if (dragTarget == 3) r = val255;
                else if (dragTarget == 4) g = val255;
                else b = val255;
                applyArgb(ColorUtil.packArgb(alpha, r, g, b));
            }
            syncHexBox();
        }
    }

    //? if >=26.1 {
    /*@Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if (keyCode == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
            onSave.onSave(currentArgb(), entryEnabled, entryTracer, entryLabel, styleOverride);
            OreVisionConfig.markDirty();
            OreVisionConfig.save();
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
    *///?} else {
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
            onSave.onSave(currentArgb(), entryEnabled, entryTracer, entryLabel, styleOverride);
            OreVisionConfig.markDirty();
            OreVisionConfig.save();
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    //?}

    //? if >=26.1 {
    /*@Override
    public void resize(int width, int height) {
        if (parent != null) {
            parent.resize(width, height);
        }
        super.resize(width, height);
    }
    *///?} else {
    @Override
    public void resize(net.minecraft.client.Minecraft minecraft, int width, int height) {
        if (parent != null) {
            parent.resize(minecraft, width, height);
        }
        super.resize(minecraft, width, height);
    }
    //?}

    @Override
    public void onClose() {
        if (minecraft != null) {
            ClientCompat.setScreen(minecraft, parent);
        }
    }
}
