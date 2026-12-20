package com.reggarf.mods.orevision.client;

import com.reggarf.mods.orevision.Orevision;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.keybinds.Keybinds;
import com.reggarf.mods.orevision.scanner.EspRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientBootstrap {

    private ClientBootstrap() {
    }

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(ClientBootstrap::onClientSetup);
        modEventBus.addListener(ClientBootstrap::onRegisterGuiLayers);
        modEventBus.addListener(Keybinds::register);

        NeoForge.EVENT_BUS.addListener(Keybinds::onClientTick);
        NeoForge.EVENT_BUS.addListener(Keybinds::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(Keybinds::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(EspRenderer::onRenderLevelStage);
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
}
