package net.rasanovum.roxy.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.rasanovum.roxy.bridge.RoxyModelTintBridge;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.client.RoxySodium05Options;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxy.patch.RoxyVoxyLifecycle;
import net.rasanovum.roxy.patch.RoxyVoxyRenderPatch;
import net.rasanovum.roxy.util.RoxyCompatLifecycle;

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
                        return new ResourceLocation("roxy", "resource_reload");
                    }

                    @Override
                    public void onResourceManagerReload(ResourceManager resourceManager) {
                        RoxyCompatLifecycle.onResourceReload();
                    }
                }
        );

        if (!RoxyBootstrapState.isVoxyLoaded() || voxyClientInitialized) return;
        voxyClientInitialized = true;

        RoxySodium05Options.tryRegisterEmbeddiumListener();

        ClientTickEvents.END_CLIENT_TICK.register(client -> RoxyVoxyLifecycle.tick());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            RoxyVoxyRenderPatch.retireWorld();
            RoxyCompatLifecycle.onWorldUnload();
        });

        RoxyFabricMain.invokeEntrypoint("me.cortex.voxy.client.VoxyClient", "onInitializeClient");
        RoxyBootstrapState.markInitialized();
    }
}
