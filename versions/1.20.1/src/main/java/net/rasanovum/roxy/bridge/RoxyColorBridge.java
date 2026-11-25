package net.rasanovum.roxy.bridge;

import net.minecraft.client.color.block.BlockColors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

public final class RoxyColorBridge {
    private RoxyColorBridge() {
    }

    public static int mix(int first, int second, int weight) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = (first >>> shift) & 255;
            int b = (second >>> shift) & 255;
            result |= ((a * weight + b * (255 - weight) + 255) >>> 8) << shift;
        }
        return result;
    }

    public static Object getBlockColor(Object colors, Object block) {
        if (!(colors instanceof BlockColors blockColors) || !(block instanceof Block mcBlock)) return null;
        int id = BuiltInRegistries.BLOCK.getId(mcBlock);
        return id >= 0 ? blockColors.blockColors.byId(id) : null;
    }

    public static Object getColorMapper(Object colors) {
        if (!(colors instanceof BlockColors blockColors)) return null;
        return blockColors.blockColors;
    }

    public static int linearToSrgbChannel(float linear) {
        if (Float.isNaN(linear)) return 0;
        float clamped = Math.max(0.0F, Math.min(1.0F, linear));
        float srgb = clamped <= 0.0031308F
                ? clamped * 12.92F
                : 1.055F * (float) Math.pow(clamped, 1.0 / 2.4) - 0.055F;
        return Math.max(0, Math.min(255, Math.round(srgb * 255.0F)));
    }
}
