package net.rasanovum.roxyhost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;

public final class RoxyLegacyLightBridge {
    private RoxyLegacyLightBridge() {}

    public static Object data(LevelLightEngine engine, LightLayer layer, SectionPos section) {
        return "0".equals(engine.getDebugData(layer, section)) ? Boolean.TRUE : null;
    }

    public static DataLayer snapshot(LayerLightEventListener listener, SectionPos section) {
        DataLayer existing = listener.getDataLayerData(section);
        if (existing != null || !(listener instanceof SkyLightEngine)) return existing;
        byte[] row = new byte[128];
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        boolean nonzero = false;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                position.set(section.minBlockX() + x, section.minBlockY(), section.minBlockZ() + z);
                int value = Math.max(0, Math.min(15, listener.getLightValue(position)));
                nonzero |= value != 0;
                int index = (z * 16 + x) >> 1;
                row[index] |= (byte) (value << ((x & 1) * 4));
            }
        }
        if (!nonzero) return null;
        byte[] data = new byte[2048];
        for (int y = 0; y < 16; y++) System.arraycopy(row, 0, data, y * row.length, row.length);
        return new DataLayer(data);
    }
}
