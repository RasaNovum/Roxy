package net.rasanovum.roxy;

//? if >=1.21.11 {
/*import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.compat.RoxyVertigoCompat;
import net.rasanovum.roxy.loader.RoxyFabricLoaderImpl;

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
*///?} else {
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.loader.RoxyCrashReportHeader;
import net.rasanovum.roxy.loader.RoxyFabricRuntime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(value = "roxy", dist = Dist.CLIENT)
public final class RoxyNeoForge {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");

    public RoxyNeoForge(IEventBus modBus) {
        RoxyNeoForgePlatform.ensureConfigured();
        RoxyCrashReportHeader.register();
        modBus.addListener(this::onClientSetup);
        NeoForge.EVENT_BUS.addListener(this::onRegisterClientCommands);
        NeoForge.EVENT_BUS.addListener(RoxyClientWarnings::onScreenOpening);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        RoxyFabricRuntime.initializeFabricEntrypoints();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        if (event.getDispatcher().getRoot().getChild("voxy") != null) return;
        try {
            Class<?> commands = Class.forName("me.cortex.voxy.client.VoxyCommands");
            Object command = commands.getMethod("register").invoke(null);
            event.getDispatcher().register((LiteralArgumentBuilder) command);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.warn("Unable to register the Voxy client command", exception);
        }
    }
}
//?}
