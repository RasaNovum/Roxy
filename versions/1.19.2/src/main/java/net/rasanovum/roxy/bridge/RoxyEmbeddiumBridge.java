package net.rasanovum.roxy.bridge;

import java.lang.reflect.Field;
import java.util.Collection;

public final class RoxyEmbeddiumBridge {
    private RoxyEmbeddiumBridge() {
    }

    public static int threadCount(Object builder) {
        try {
            Field threads = builder.getClass().getDeclaredField("threads");
            threads.setAccessible(true);
            return ((Collection<?>) threads.get(builder)).size();
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return 0;
        }
    }

    public static float srgbToLinear(int value) {
        double channel = (value & 255) / 255.0;
        return (float) (channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4));
    }

    public static int linearToSrgb(float r, float g, float b, int a) {
        return ((a & 255) << 24) | (toSrgb(b) << 16) | (toSrgb(g) << 8) | toSrgb(r);
    }

    private static int toSrgb(float value) {
        double linear = Math.max(0.0, Math.min(1.0, value));
        double srgb = linear <= 0.0031308 ? linear * 12.92 : 1.055 * Math.pow(linear, 1.0 / 2.4) - 0.055;
        return (int) Math.round(srgb * 255.0);
    }
}
