package net.vulpixass.aerocali;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.vulpixass.aerocali.compat.ExtraFuels;
import net.vulpixass.aerocali.content.network.NetworkDimensionHandler;
import net.vulpixass.aerocali.content.network.NetworkManager;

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

    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!event.hasTime()) return;

        NetworkManager manager = NetworkDimensionHandler.get(level);
        if (manager != null) {
            manager.tick(level);
        }
    }

}
