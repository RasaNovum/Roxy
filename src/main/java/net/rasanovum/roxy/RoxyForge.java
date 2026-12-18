package net.rasanovum.roxy;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.LoadingModList;
import net.rasanovum.roxy.core.RoxyPlatform;
import net.rasanovum.roxy.loader.RoxyCrashReportHeader;
import net.rasanovum.roxy.loader.RoxyFabricRuntime;

@Mod("roxy")
public final class RoxyForge {
    public RoxyForge() {
        RoxyPlatform.configure(
                FMLPaths.CONFIGDIR.get(),
                id -> {
                    LoadingModList mods = LoadingModList.get();
                    return mods != null && mods.getModFileById(id) != null;
                },
                null,
                false
        );
        RoxyCrashReportHeader.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientHooks.register();
        }
    }

    private static final class ClientHooks {
        private static void register() {
            IEventBus modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
            modBus.addListener(ClientHooks::onClientSetup);
            MinecraftForge.EVENT_BUS.addListener(ClientHooks::onRegisterClientCommands);
        }

        private static void onClientSetup(FMLClientSetupEvent event) {
            RoxyFabricRuntime.initializeFabricEntrypoints();
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
            if (event.getDispatcher().getRoot().getChild("voxy") != null) return;
            try {
                Class<?> commands = Class.forName("me.cortex.voxy.client.VoxyCommands");
                Object command = commands.getMethod("register").invoke(null);
                event.getDispatcher().register((LiteralArgumentBuilder) command);
            } catch (ReflectiveOperationException | LinkageError exception) {
                System.err.println("Roxy: unable to register the Voxy client command: " + exception);
            }
        }
    }
}
