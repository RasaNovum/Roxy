package net.rasanovum.roxyhost;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.compat.RoxyPowerGridCompat;
import net.rasanovum.roxy.loader.RoxyCrashReportHeader;
import net.rasanovum.roxy.loader.RoxyFabricRuntime;
import net.rasanovum.roxy.patch.RoxyVoxyLifecycle;
import net.rasanovum.roxy.tfc.TfcCompatConfig;

@Mod("voxy")
public final class RoxyVoxyForge {
    public RoxyVoxyForge() {
        RoxyCrashReportHeader.register();
        MinecraftForge.EVENT_BUS.addListener(this::onEntityLeaveLevel);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientHooks.register();
        }
    }

    private void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        RoxyPowerGridCompat.markServerRemoval(event.getEntity(), event.getLevel());
    }

    private static final class ClientHooks {
        private static void register() {
            IEventBus modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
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
            MinecraftForge.EVENT_BUS.addListener(ClientHooks::onRenderLevelStage);
            MinecraftForge.EVENT_BUS.addListener(ClientHooks::onClientTick);
            MinecraftForge.EVENT_BUS.addListener(RoxyClientWarnings::onScreenOpening);
        }

        private static void onClientSetup(FMLClientSetupEvent event) {
            RoxyFabricRuntime.initializeFabricEntrypoints();
            event.enqueueWork(net.rasanovum.roxy.client.RoxyEmbeddiumOptions::register);
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
            if (TfcCompatConfig.installed()) event.getDispatcher().register(net.minecraft.commands.Commands.literal("roxy")
                    .then(net.minecraft.commands.Commands.literal("tfc")
                            .then(net.minecraft.commands.Commands.literal("status").executes(context -> {
                                context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                        net.rasanovum.roxy.tfc.TfcVoxyBridge.status()), false);
                                return 1;
                            }))
                            .then(net.minecraft.commands.Commands.literal("refresh")
                                    .requires(source -> TfcCompatConfig.enabled()).executes(context -> {
                                net.rasanovum.roxyhost.tfc.RoxyTfcBackfill.retryMissing();
                                net.rasanovum.roxy.tfc.TfcVoxyBridge.forceRefresh();
                                net.rasanovum.roxyhost.tfc.RoxyTfcTerrainRefresh.forceRefresh();
                                context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                        "Requested a background TFC terrain appearance refresh. "
                                                + net.rasanovum.roxy.tfc.TfcVoxyBridge.status()), false);
                                return 1;
                            }))));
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

        private static void onRenderLevelStage(RenderLevelStageEvent event) {
            RoxyPowerGridCompat.render(event);
        }

        private static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            RoxyVoxyLifecycle.tick();
            if (net.minecraft.client.Minecraft.getInstance().level == null)
                net.rasanovum.roxyhost.tfc.RoxyTfcTerrainRefresh.reset();
            RoxyPowerGridCompat.tick();
            net.rasanovum.roxyhost.tfc.RoxyTfcProgress.tick();
        }
    }
}
