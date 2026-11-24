package net.rasanovum.roxy.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.rasanovum.roxy.client.RoxyClientWarnings;
import net.rasanovum.roxy.core.RoxyBootstrapState;

public final class RoxyFabricClient implements ClientModInitializer {
    private static volatile boolean voxyClientInitialized;

    @Override
    public void onInitializeClient() {
        RoxyClientWarnings.register();
        if (!RoxyBootstrapState.isVoxyLoaded() || voxyClientInitialized) return;
        voxyClientInitialized = true;
        RoxyFabricMain.invokeEntrypoint("me.cortex.voxy.client.VoxyClient", "onInitializeClient");
        RoxyBootstrapState.markInitialized();
    }
}
