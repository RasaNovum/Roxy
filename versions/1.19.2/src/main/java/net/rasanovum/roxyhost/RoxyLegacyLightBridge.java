package net.rasanovum.roxyhost;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LevelLightEngine;

public final class RoxyLegacyLightBridge {
    private RoxyLegacyLightBridge() {
    }

    public static Object data(LevelLightEngine engine, LightLayer layer, SectionPos section) {
        return engine.getLayerListener(layer).getDataLayerData(section);
    }
}
