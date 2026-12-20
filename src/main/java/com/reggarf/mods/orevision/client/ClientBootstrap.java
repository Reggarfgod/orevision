package com.reggarf.mods.orevision.client;

import com.reggarf.mods.orevision.Orevision;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.keybinds.Keybinds;
import com.reggarf.mods.orevision.scanner.EspRenderer;
import net.minecraft.resources.ResourceLocation;

//? if fabric {
/*import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
//? if >=26.3 {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
//?} else {
/^import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
^///?}
//?} else {
/^import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
^///?}
*///?} elif neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
//?}

public final class ClientBootstrap {

    private ClientBootstrap() {
    }

    //? if fabric {
    /*public static void initFabric() {
        OreVisionConfig.load();
        Keybinds.registerFabric();

        ClientTickEvents.END_CLIENT_TICK.register(Keybinds::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> Keybinds.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Keybinds.onLeave());
        //? if >=26.1 {
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CROSSHAIR,
                ResourceLocation.fromNamespaceAndPath(Orevision.MODID, "hud"),
                HudOverlay::render
        );
        //? if >=26.3 {
        LevelExtractionEvents.END_EXTRACTION.register(EspRenderer::onFabricExtract);
        //?} elif >=26.1 {
        /^LevelRenderEvents.END_EXTRACTION.register(EspRenderer::onFabricExtract);
        ^///?}
        //?} else {
        /^HudRenderCallback.EVENT.register(HudOverlay::render);
        WorldRenderEvents.LAST.register(EspRenderer::onFabricWorldRender);
        ^///?}
    }
    *///?} elif neoforge {
    public static void initNeoForge(IEventBus modEventBus) {
        modEventBus.addListener(ClientBootstrap::onClientSetup);
        modEventBus.addListener(ClientBootstrap::onRegisterGuiLayers);
        modEventBus.addListener(Keybinds::register);

        NeoForge.EVENT_BUS.addListener(Keybinds::onClientTick);
        NeoForge.EVENT_BUS.addListener(Keybinds::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(Keybinds::onLoggingOut);
        //? if >=26.1 {
        /*NeoForge.EVENT_BUS.addListener(EspRenderer::onExtractLevelRenderState);
        *///?} else {
        NeoForge.EVENT_BUS.addListener(EspRenderer::onRenderLevelStage);
        //?}
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(OreVisionConfig::load);
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(
                VanillaGuiLayers.CROSSHAIR,
                ResourceLocation.fromNamespaceAndPath(Orevision.MODID, "hud"),
                HudOverlay::render
        );
    }
    //?}
}
