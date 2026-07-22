package net.vulpixass.aerocali;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.vulpixass.aerocali.compat.ExtraFuels;

public class AeronauticsCalibratedForgeEvents {

    public AeronauticsCalibratedForgeEvents() {
        NeoForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onServerAboutToStart(ServerAboutToStartEvent event) {
        ExtraFuels.init(event.getServer().registryAccess());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        System.out.println("Aerocali locked and loaded");
    }
}
