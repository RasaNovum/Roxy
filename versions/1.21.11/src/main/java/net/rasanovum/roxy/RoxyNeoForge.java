package net.rasanovum.roxy;

import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.compat.RoxyVertigoCompat;
import net.rasanovum.roxy.loader.RoxyFabricLoaderImpl;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "roxy", dist = Dist.CLIENT)
public final class RoxyNeoForge {
    public RoxyNeoForge(IEventBus modBus) {
        modBus.addListener(this::onClientSetup);
        NeoForge.EVENT_BUS.addListener(this::onRegisterClientCommands);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(RoxyClientWarnings::onScreenOpening);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        RoxyFabricLoaderImpl.initializeFabricEntrypoints();
    }

    private void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        ClientCommandRegistrationCallback.fire(event.getDispatcher(), event.getBuildContext());
    }

    private void onClientTick(ClientTickEvent.Post event) {
        RoxyVertigoCompat.tick();
    }

    private void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RoxyVertigoCompat.reset();
    }
}
