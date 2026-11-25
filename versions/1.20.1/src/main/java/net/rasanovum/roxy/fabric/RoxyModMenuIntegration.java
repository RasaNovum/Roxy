package net.rasanovum.roxy.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.rasanovum.roxy.client.RoxySodium05Options;
import net.rasanovum.roxy.client.RoxyWarningScreen;
import net.rasanovum.roxy.core.RoxyBootstrapState;

public final class RoxyModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            if (!RoxyBootstrapState.isVoxyLoaded()) {
                return new RoxyWarningScreen(parent, RoxyBootstrapState.roxyModsDir(), RoxyBootstrapState.status());
            }
            return RoxySodium05Options.createConfigScreen(parent);
        };
    }
}
