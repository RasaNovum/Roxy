package net.rasanovum.roxy.fabric;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.rasanovum.roxy.client.RoxySodiumOptions;

public final class RoxyFabricClientHooks {
    private RoxyFabricClientHooks() {
    }

    public static void onClientInitialized() {
        RoxySodiumOptions.tryRegisterEmbeddiumListener();
    }

    public static void renderWarningBackground(Screen screen, GuiGraphics graphics) {
        screen.renderBackground(graphics);
    }

    public static Screen createConfigScreen(Screen parent) {
        return RoxySodiumOptions.createConfigScreen(parent);
    }
}
