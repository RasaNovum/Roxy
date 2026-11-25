package net.rasanovum.roxy.bridge;

import net.minecraft.resources.ResourceLocation;

public final class RoxyResourceLocationBridge {
    private RoxyResourceLocationBridge() {
    }

    public static ResourceLocation parse(String value) {
        return new ResourceLocation(value);
    }

    public static ResourceLocation fromNamespaceAndPath(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }
}
