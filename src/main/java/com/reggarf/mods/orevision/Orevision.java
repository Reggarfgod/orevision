package com.reggarf.mods.orevision;

import com.reggarf.mods.orevision.client.ClientBootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(Orevision.MODID)
public class Orevision {
    public static final String MODID = "orevision";

    public Orevision(IEventBus modEventBus) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientBootstrap.init(modEventBus);
        }
    }
}
