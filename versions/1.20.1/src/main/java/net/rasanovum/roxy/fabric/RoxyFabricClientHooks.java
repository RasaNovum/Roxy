package net.rasanovum.roxy.fabric;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.rasanovum.roxy.client.RoxySodium05Options;

public final class RoxyFabricClientHooks {
    private RoxyFabricClientHooks() {
    }

    public static void onClientInitialized() {
        RoxySodium05Options.tryRegisterEmbeddiumListener();
    }

    public static void renderWarningBackground(Screen screen, GuiGraphics graphics) {
        screen.renderBackground(graphics);
    }

    public static Screen createConfigScreen(Screen parent) {
        return RoxySodium05Options.createConfigScreen(parent);
    }
}
