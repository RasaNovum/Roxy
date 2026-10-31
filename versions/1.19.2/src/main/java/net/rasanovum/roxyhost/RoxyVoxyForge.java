package net.rasanovum.roxyhost;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.loader.RoxyCrashReportHeader;
import net.rasanovum.roxy.loader.RoxyFabricRuntime;
import net.rasanovum.roxy.patch.RoxyVoxyLifecycle;

@Mod("voxy")
public final class RoxyVoxyForge {
    public RoxyVoxyForge() {
        var modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(
                net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> net.rasanovum.roxy.client.RoxyEmbeddiumOptions.createScreen(parent)));
        net.minecraftforge.fml.ModList.get().getModContainerById("roxy").ifPresent(container ->
                container.registerExtensionPoint(net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                        () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory(
                                (minecraft, parent) -> net.rasanovum.roxy.client.RoxyEmbeddiumOptions.createScreen(parent))));
        RoxyCrashReportHeader.register();
        modBus.addListener(this::onClientSetup);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterClientCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(RoxyClientWarnings::onScreenOpening);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        RoxyFabricRuntime.initializeFabricEntrypoints();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void onRegisterClientCommands(RegisterClientCommandsEvent event) {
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

    private void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) RoxyVoxyLifecycle.tick();
    }
}
