package net.rasanovum.roxy.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.rasanovum.rosetta.event.ClientHooks;
import net.rasanovum.rosetta.util.RegistryCompat;
import net.rasanovum.roxy.bridge.RoxyModelTintBridge;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.compat.RoxyCopycatsCompat;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxy.patch.RoxyVoxyLifecycle;
import net.rasanovum.roxy.patch.RoxyVoxyRenderPatch;
import net.rasanovum.roxy.util.RoxyCompatLifecycle;
import net.rasanovum.roxyhost.RoxyCopycatsHost;

public final class RoxyFabricClient implements ClientModInitializer {
    private static volatile boolean voxyClientInitialized;

    @Override
    public void onInitializeClient() {
        RoxyClientWarnings.register();
        RoxyCompatLifecycle.registerWorldUnloadHook(RoxyModelTintBridge::clear);
        RoxyCompatLifecycle.registerResourceReloadHook(RoxyModelTintBridge::clear);
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                new SimpleSynchronousResourceReloadListener() {
                    @Override
                    public ResourceLocation getFabricId() {
                        return RegistryCompat.getLocation("roxy", "resource_reload");
                    }

                    @Override
                    public void onResourceManagerReload(ResourceManager resourceManager) {
                        RoxyCompatLifecycle.onResourceReload();
                    }
                }
        );

        if (!RoxyBootstrapState.isVoxyLoaded() || voxyClientInitialized) return;
        voxyClientInitialized = true;

        RoxyCopycatsHost.register();
        RoxyFabricClientHooks.onClientInitialized();

        ClientHooks.register(new ClientHooks.Callbacks() {
            @Override
            public void onEndClientTick() {
                RoxyCopycatsCompat.tick();
                RoxyVoxyLifecycle.tick();
            }

            @Override
            public void onDisconnect() {
                RoxyVoxyRenderPatch.retireWorld();
                RoxyCompatLifecycle.onWorldUnload();
            }
        });

        RoxyFabricMain.invokeEntrypoint("me.cortex.voxy.client.VoxyClient", "onInitializeClient");
        RoxyBootstrapState.markInitialized();
    }
}
