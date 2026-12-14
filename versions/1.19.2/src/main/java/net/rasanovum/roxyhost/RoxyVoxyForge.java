package net.rasanovum.roxyhost;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.loader.RoxyCrashReportHeader;
import net.rasanovum.roxy.loader.RoxyFabricRuntime;
import net.rasanovum.roxy.patch.RoxyVoxyLifecycle;

@Mod("voxy")
public final class RoxyVoxyForge {
    public RoxyVoxyForge() {
        RoxyCrashReportHeader.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientHooks.register();
        }
    }

    private static final class ClientHooks {
        private static void register() {
            var modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
            net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(
                    net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                            (minecraft, parent) -> net.rasanovum.roxy.client.RoxyEmbeddiumOptions.createScreen(parent)));
            net.minecraftforge.fml.ModList.get().getModContainerById("roxy").ifPresent(container ->
                    container.registerExtensionPoint(net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                            () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                                    (minecraft, parent) -> net.rasanovum.roxy.client.RoxyEmbeddiumOptions.createScreen(parent))));
            modBus.addListener(ClientHooks::onClientSetup);
            MinecraftForge.EVENT_BUS.addListener(ClientHooks::onRegisterClientCommands);
            MinecraftForge.EVENT_BUS.addListener(ClientHooks::onClientTick);
            MinecraftForge.EVENT_BUS.addListener(RoxyClientWarnings::onScreenOpening);
        }

        private static void onClientSetup(FMLClientSetupEvent event) {
            RoxyFabricRuntime.initializeFabricEntrypoints();
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
            if (event.getDispatcher().getRoot().getChild("voxy") == null) {
                try {
                    Class<?> commands = Class.forName("me.cortex.voxy.client.VoxyCommands");
                    Object command = commands.getMethod("register").invoke(null);
                    event.getDispatcher().register((LiteralArgumentBuilder) command);
                } catch (ReflectiveOperationException | LinkageError exception) {
                    System.err.println("Roxy: unable to register the Voxy client command: " + exception);
                }
            }
        }

        private static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) RoxyVoxyLifecycle.tick();
        }
    }
}
