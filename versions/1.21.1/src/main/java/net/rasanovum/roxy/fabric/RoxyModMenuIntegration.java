package net.rasanovum.roxy.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.rasanovum.roxy.client.RoxyWarningScreen;
import net.rasanovum.roxy.core.RoxyBootstrapState;

public final class RoxyModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            if (!RoxyBootstrapState.isVoxyLoaded()) {
                return new RoxyWarningScreen(parent, RoxyBootstrapState.roxyModsDir(), RoxyBootstrapState.status());
            }
            if (FabricLoader.getInstance().isModLoaded("sodium")) {
                return VideoSettingsScreen.createScreen(parent);
            }
            return parent;
        };
    }
}
