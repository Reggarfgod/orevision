package com.reggarf.mods.orevision.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

//? if >=26.3 {
/*import net.minecraft.world.entity.EntityTypes;
*///?}

/**
 * Small version-compatibility helpers keeping core OreVision code clean across MC 1.21.1, 26.1, and 26.3.
 */
public final class ClientCompat {

    private ClientCompat() {
    }

    @Nullable
    public static Screen getScreen(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gui.screen();
        *///?} else {
        return mc.screen;
        //?}
    }

    public static void setScreen(Minecraft mc, @Nullable Screen screen) {
        //? if >=26.3 {
        /*mc.gui.setScreen(screen);
        *///?} else {
        mc.setScreen(screen);
        //?}
    }

    public static boolean isHudHidden(Minecraft mc) {
        //? if >=26.3 {
        /*return mc.gui.hud.isHidden();
        *///?} else {
        return mc.options.hideGui;
        //?}
    }

    public static void sendOverlay(Minecraft mc, Component message) {
        if (mc.player == null) return;
        //? if >=26.1 {
        /*mc.player.sendOverlayMessage(message);
        *///?} else {
        mc.player.displayClientMessage(message, true);
        //?}
    }

    public static boolean isPlayerEntity(EntityType<?> type) {
        //? if >=26.3 {
        /*return type == EntityTypes.PLAYER;
        *///?} else {
        return type == EntityType.PLAYER;
        //?}
    }
}
