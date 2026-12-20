package com.reggarf.mods.orevision.keybinds;

import com.mojang.blaze3d.platform.InputConstants;
import com.reggarf.mods.orevision.Orevision;
import com.reggarf.mods.orevision.client.ZoomController;
import com.reggarf.mods.orevision.config.EspCategory;
import com.reggarf.mods.orevision.config.ModSettings;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.scanner.BlockScanner;
import com.reggarf.mods.orevision.scanner.EspRenderer;
import com.reggarf.mods.orevision.scanner.StorageItemCache;
import com.reggarf.mods.orevision.screen.OreVisionScreen;
import com.reggarf.mods.orevision.util.ClientCompat;
import com.reggarf.mods.orevision.util.ColorUtil;
import com.reggarf.mods.orevision.util.QuickAddHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

//? if fabric {
/*//? if >=26.1 {
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//?} else {
/^import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
^///?}
*///?} elif neoforge {
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//?}

import java.util.function.Consumer;

public final class Keybinds {

    //? if >=26.1 {
    /*private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            ResourceLocation.fromNamespaceAndPath(Orevision.MODID, "main")
    );
    *///?} else {
    private static final String CATEGORY = "key.categories.orevision";
    //?}

    public static KeyMapping TOGGLE;
    public static KeyMapping OPEN;
    public static KeyMapping TOGGLE_ORES;
    public static KeyMapping TOGGLE_STORAGE;
    public static KeyMapping TOGGLE_BLOCKS;
    public static KeyMapping TOGGLE_ENTITIES;
    public static KeyMapping TOGGLE_PLAYERS;
    public static KeyMapping TOGGLE_BRIGHTNESS;
    public static KeyMapping ZOOM;
    public static KeyMapping QUICK_ADD;
    public static KeyMapping KILL_MOD;

    private Keybinds() {
    }

    private static void registerAll(Consumer<KeyMapping> registrar) {
        TOGGLE = new KeyMapping("key.orevision.toggle", InputConstants.KEY_O, CATEGORY);
        OPEN = new KeyMapping("key.orevision.open", InputConstants.KEY_I, CATEGORY);
        TOGGLE_ORES = new KeyMapping("key.orevision.toggle_ores", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_STORAGE = new KeyMapping("key.orevision.toggle_storage", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_BLOCKS = new KeyMapping("key.orevision.toggle_blocks", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_ENTITIES = new KeyMapping("key.orevision.toggle_entities", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_PLAYERS = new KeyMapping("key.orevision.toggle_players", InputConstants.UNKNOWN.getValue(), CATEGORY);
        TOGGLE_BRIGHTNESS = new KeyMapping("key.orevision.toggle_brightness", InputConstants.UNKNOWN.getValue(), CATEGORY);
        ZOOM = new KeyMapping("key.orevision.zoom", InputConstants.KEY_C, CATEGORY);
        QUICK_ADD = new KeyMapping("key.orevision.quick_add", InputConstants.UNKNOWN.getValue(), CATEGORY);
        KILL_MOD = new KeyMapping("key.orevision.kill_mod", InputConstants.UNKNOWN.getValue(), CATEGORY);

        registrar.accept(TOGGLE);
        registrar.accept(OPEN);
        registrar.accept(TOGGLE_ORES);
        registrar.accept(TOGGLE_STORAGE);
        registrar.accept(TOGGLE_BLOCKS);
        registrar.accept(TOGGLE_ENTITIES);
        registrar.accept(TOGGLE_PLAYERS);
        registrar.accept(TOGGLE_BRIGHTNESS);
        registrar.accept(ZOOM);
        registrar.accept(QUICK_ADD);
        registrar.accept(KILL_MOD);
    }

    //? if fabric {
    /*public static void registerFabric() {
        //? if >=26.1 {
        registerAll(KeyMappingHelper::registerKeyMapping);
        //?} else {
        /^registerAll(KeyBindingHelper::registerKeyBinding);
        ^///?}
    }
    *///?} elif neoforge {
    public static void register(RegisterKeyMappingsEvent e) {
        registerAll(e::register);
    }

    public static void onClientTick(ClientTickEvent.Post e) {
        tick(Minecraft.getInstance());
    }

    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn e) {
        onJoin();
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
        onLeave();
    }
    //?}

    public static void tick(Minecraft mc) {
        if (OreVisionConfig.isKilled()) return;
        ModSettings s = OreVisionConfig.settings();

        if (KILL_MOD != null && KILL_MOD.consumeClick()) {
            OreVisionConfig.killModAndDeleteConfig(mc);
            return;
        }

        if (OPEN != null && OPEN.consumeClick()) {
            if (ClientCompat.getScreen(mc) instanceof OreVisionScreen) {
                ClientCompat.setScreen(mc, null);
            } else {
                ClientCompat.setScreen(mc, new OreVisionScreen(ClientCompat.getScreen(mc)));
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
        StorageItemCache.tick(mc);
        ZoomController.tick(mc);
        OreVisionConfig.flushIfDirty(false);
    }

    public static void onJoin() {
        if (OreVisionConfig.isKilled()) return;
        ColorUtil.clearCache();
        StorageItemCache.clear();
        OreVisionConfig.ensureDefaultsPopulated();
        BlockScanner.requestImmediateRescan();
        ZoomController.showJoinHint();
    }

    public static void onLeave() {
        if (OreVisionConfig.isKilled()) return;
        BlockScanner.clear();
        StorageItemCache.clear();
        ZoomController.reset();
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
