package net.rasanovum.roxy.client;

import net.minecraft.client.gui.screens.Screen;

public final class RoxyConfigScreen {
    private RoxyConfigScreen() {}

    public static Screen create(Screen parent) {
        return RoxyEmbeddiumOptions.createScreen(parent);
    }
}
