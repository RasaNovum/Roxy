package net.rasanovum.roxy.fabric;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxyhost.RoxySodiumOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

public final class RoxySodiumConfigEntrypoint implements ConfigEntryPoint {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String VOXY_CONFIG_MENU = "me.cortex.voxy.client.config.VoxyConfigMenu";

    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        if (RoxyBootstrapState.isVoxyLoaded()) {
            try {
                Class<?> menuClass = Class.forName(VOXY_CONFIG_MENU, true, RoxySodiumConfigEntrypoint.class.getClassLoader());
                Object menu = menuClass.getDeclaredConstructor().newInstance();
                Method register = menuClass.getMethod("registerConfigLate", ConfigBuilder.class);
                register.invoke(menu, builder);
            } catch (Throwable throwable) {
                LOGGER.warn("Roxy could not register Voxy's Sodium configuration menu", throwable);
            }
        }
        RoxySodiumOptions.register(builder);
    }
}
