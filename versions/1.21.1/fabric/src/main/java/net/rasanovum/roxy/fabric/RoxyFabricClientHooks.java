package net.rasanovum.roxy.fabric;

import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.rasanovum.rosetta.loaders.Platform;

public final class RoxyFabricClientHooks {
    private RoxyFabricClientHooks() {
    }

    public static void onClientInitialized() {
    }

    public static void renderWarningBackground(Screen screen, GuiGraphics graphics) {
    }

    public static Screen createConfigScreen(Screen parent) {
        if (Platform.INSTANCE.isModLoaded("sodium")) {
            return VideoSettingsScreen.createScreen(parent);
        }
        return parent;
    }
}
