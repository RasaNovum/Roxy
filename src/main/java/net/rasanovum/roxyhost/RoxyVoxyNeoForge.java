package net.rasanovum.roxyhost;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.rasanovum.rosetta.event.ClientHooks;
import net.rasanovum.roxy.RoxyNeoForgePlatform;
import net.rasanovum.roxy.compat.RoxyCompatConfig;
import net.rasanovum.roxy.compat.RoxyPowerGridCompat;
import net.rasanovum.roxy.patch.RoxyVoxyLifecycle;
import net.rasanovum.roxy.loader.RoxyFabricRuntime;
import net.rasanovum.roxy.loader.RoxyCrashReportHeader;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.tfc.TfcCompatConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(value = "voxy", dist = Dist.CLIENT)
public final class RoxyVoxyNeoForge {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");

    public RoxyVoxyNeoForge(IEventBus modBus) {
        RoxyNeoForgePlatform.ensureConfigured();
        RoxyCopycatsHost.register();
        RoxyCrashReportHeader.register();
        modBus.addListener(this::onClientSetup);
        NeoForge.EVENT_BUS.addListener(this::onRegisterClientCommands);
        NeoForge.EVENT_BUS.addListener(this::onRenderLevelStage);
        NeoForge.EVENT_BUS.addListener(this::onEntityLeaveLevel);
        NeoForge.EVENT_BUS.addListener(RoxyClientWarnings::onScreenOpening);
        ClientHooks.register(new ClientHooks.Callbacks() {
            @Override
            public void onEndClientTick() {
                net.rasanovum.roxy.compat.RoxyCopycatsCompat.tick();
                RoxyVoxyLifecycle.tick();
                boolean tfcActive = RoxyCompatConfig.tfcEnabled() && TfcCompatConfig.installed();
                if (tfcActive && net.minecraft.client.Minecraft.getInstance().level == null) {
                    net.rasanovum.roxyhost.tfc.RoxyTfcTerrainRefresh.reset();
                }
                RoxyPowerGridCompat.tick();
                if (tfcActive) net.rasanovum.roxyhost.tfc.RoxyTfcProgress.tick();
            }
        });
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        RoxyFabricRuntime.initializeFabricEntrypoints();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        if (RoxyCompatConfig.tfcEnabled() && TfcCompatConfig.installed())
            event.getDispatcher().register(net.minecraft.commands.Commands.literal("roxy")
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
                LOGGER.warn("Unable to register the Voxy client command", exception);
            }
        }
    }

    private void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            RoxyPowerGridCompat.render(event);
        }
    }

    private void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        RoxyPowerGridCompat.markServerRemoval(event.getEntity(), event.getLevel());
    }
}
