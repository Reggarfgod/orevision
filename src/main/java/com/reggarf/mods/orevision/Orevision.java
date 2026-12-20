package com.reggarf.mods.orevision;

//? if fabric {
/*import com.reggarf.mods.orevision.client.ClientBootstrap;
import net.fabricmc.api.ClientModInitializer;

public class Orevision implements ClientModInitializer {
    public static final String MODID = "orevision";

    @Override
    public void onInitializeClient() {
        ClientBootstrap.initFabric();
    }
}
*///?} elif neoforge {
import com.reggarf.mods.orevision.client.ClientBootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = Orevision.MODID, dist = Dist.CLIENT)
public class Orevision {
    public static final String MODID = "orevision";

    public Orevision(IEventBus modEventBus) {
        ClientBootstrap.initNeoForge(modEventBus);
    }
}
//?}
