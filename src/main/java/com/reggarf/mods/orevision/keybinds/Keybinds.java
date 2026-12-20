package com.reggarf.mods.orevision.keybinds;

import com.mojang.blaze3d.platform.InputConstants;
import com.reggarf.mods.orevision.config.EspCategory;
import com.reggarf.mods.orevision.config.ModSettings;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.scanner.BlockScanner;
import com.reggarf.mods.orevision.scanner.EspRenderer;
import com.reggarf.mods.orevision.screen.OreVisionScreen;
import com.reggarf.mods.orevision.util.ColorUtil;
import com.reggarf.mods.orevision.util.QuickAddHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public final class Keybinds {

    private static final String CATEGORY = "key.categories.orevision";

    public static KeyMapping TOGGLE;
    public static KeyMapping OPEN;
    public static KeyMapping TOGGLE_ORES;
    public static KeyMapping TOGGLE_STORAGE;
    public static KeyMapping TOGGLE_BLOCKS;
    public static KeyMapping TOGGLE_ENTITIES;
    public static KeyMapping TOGGLE_PLAYERS;
    public static KeyMapping TOGGLE_BRIGHTNESS;
    public static KeyMapping QUICK_ADD;
    public static KeyMapping KILL_MOD;

    private Keybinds() {
    }

    public static void register(RegisterKeyMappingsEvent e) {
        TOGGLE = new KeyMapping("key.orevision.toggle", GLFW.GLFW_KEY_O, CATEGORY);
        OPEN = new KeyMapping("key.orevision.open", GLFW.GLFW_KEY_I, CATEGORY);
        TOGGLE_ORES = new KeyMapping("key.orevision.toggle_ores", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_STORAGE = new KeyMapping("key.orevision.toggle_storage", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_BLOCKS = new KeyMapping("key.orevision.toggle_blocks", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_ENTITIES = new KeyMapping("key.orevision.toggle_entities", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_PLAYERS = new KeyMapping("key.orevision.toggle_players", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_BRIGHTNESS = new KeyMapping("key.orevision.toggle_brightness", InputConstants.UNKNOWN.getValue(), CATEGORY);
        QUICK_ADD = new KeyMapping("key.orevision.quick_add", InputConstants.UNKNOWN.getValue(), CATEGORY);
        KILL_MOD = new KeyMapping("key.orevision.kill_mod", InputConstants.UNKNOWN.getValue(), CATEGORY);

        e.register(TOGGLE);
        e.register(OPEN);
        e.register(TOGGLE_ORES);
        e.register(TOGGLE_STORAGE);
        e.register(TOGGLE_BLOCKS);
        e.register(TOGGLE_ENTITIES);
        e.register(TOGGLE_PLAYERS);
        e.register(TOGGLE_BRIGHTNESS);
        e.register(QUICK_ADD);
        e.register(KILL_MOD);
    }

    public static void onClientTick(ClientTickEvent.Post e) {
        if (OreVisionConfig.isKilled()) return;
        Minecraft mc = Minecraft.getInstance();
        ModSettings s = OreVisionConfig.settings();

        if (KILL_MOD != null && KILL_MOD.consumeClick()) {
            OreVisionConfig.killModAndDeleteConfig(mc);
            return;
        }

        if (OPEN != null && OPEN.consumeClick()) {
            if (mc.screen instanceof OreVisionScreen) {
                mc.setScreen(null);
            } else {
                mc.setScreen(new OreVisionScreen(mc.screen));
            }
        }

        if (TOGGLE != null && TOGGLE.consumeClick()) {
            s.masterEnabled = !s.masterEnabled;
            OreVisionConfig.markDirty();
            BlockScanner.requestImmediateRescan();
            QuickAddHelper.notify(mc, Component.literal("OreVision: ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(s.masterEnabled ? "ON" : "OFF")
                            .withStyle(s.masterEnabled ? ChatFormatting.GREEN : ChatFormatting.RED)));
        }

        toggleCategory(mc, TOGGLE_ORES, EspCategory.ORES);
        toggleCategory(mc, TOGGLE_STORAGE, EspCategory.STORAGE);
        toggleCategory(mc, TOGGLE_BLOCKS, EspCategory.BLOCKS);
        toggleCategory(mc, TOGGLE_ENTITIES, EspCategory.ENTITIES);
        toggleCategory(mc, TOGGLE_PLAYERS, EspCategory.PLAYERS);

        if (TOGGLE_BRIGHTNESS != null && TOGGLE_BRIGHTNESS.consumeClick()) {
            s.brightnessEnabled = !s.brightnessEnabled;
            OreVisionConfig.markDirty();
            String pct = Math.round(s.brightnessLevel * 100) + "%";
            QuickAddHelper.notify(mc, Component.literal("Brightness: ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(s.brightnessEnabled ? "ON (" + pct + ")" : "OFF")
                            .withStyle(s.brightnessEnabled ? ChatFormatting.GREEN : ChatFormatting.RED)));
        }

        if (QUICK_ADD != null && QUICK_ADD.consumeClick()) {
            QuickAddHelper.addLookingAt(mc);
        }

        BlockScanner.tick(mc);
        OreVisionConfig.flushIfDirty(false);
    }

    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn e) {
        if (OreVisionConfig.isKilled()) return;
        ColorUtil.clearCache();
        OreVisionConfig.ensureDefaultsPopulated();
        BlockScanner.requestImmediateRescan();
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
        if (OreVisionConfig.isKilled()) return;
        BlockScanner.clear();
        EspRenderer.clearScreenBoxes2D();
        OreVisionConfig.flushIfDirty(true);
    }

    private static void toggleCategory(Minecraft mc, KeyMapping mapping, EspCategory category) {
        if (mapping != null && mapping.consumeClick()) {
            ModSettings s = OreVisionConfig.settings();
            boolean next = !s.isCategoryEnabled(category);
            s.setCategoryEnabled(category, next);
            OreVisionConfig.markDirty();
            BlockScanner.requestImmediateRescan();
            QuickAddHelper.notify(mc, Component.literal(category.label() + " ESP: ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(next ? "ON" : "OFF")
                            .withStyle(next ? ChatFormatting.GREEN : ChatFormatting.RED)));
        }
    }
}
