package net.rasanovum.roxy.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.TitleScreen;
import net.rasanovum.roxy.core.RoxyBootstrapState;

public final class RoxyClientWarnings {
    private static volatile boolean registered;
    private static volatile boolean shown;

    private RoxyClientWarnings() {
    }

    public static void register() {
        if (registered) return;
        registered = true;
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (shown || !(screen instanceof TitleScreen)) return;
            RoxyBootstrapState.Status status = RoxyBootstrapState.status();
            if (status != RoxyBootstrapState.Status.MISSING_VOXY
                    && status != RoxyBootstrapState.Status.UNSUPPORTED_MC_26_1_2) {
                return;
            }
            shown = true;
            client.setScreen(new RoxyWarningScreen(screen, RoxyBootstrapState.roxyModsDir(), status));
        });
    }
}
