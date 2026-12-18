package net.rasanovum.roxy.fabric;

//? if <=1.20.1 {
/*import net.minecraft.client.gui.GuiGraphics;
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
*///?} else {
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
//?}
