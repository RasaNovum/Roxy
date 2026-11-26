package net.rasanovum.roxy.bridge;

import net.minecraft.resources.ResourceLocation;
import net.rasanovum.rosetta.util.RegistryCompat;

public final class RoxyResourceLocationBridge {
    private RoxyResourceLocationBridge() {
    }

    public static ResourceLocation parse(String value) {
        return RegistryCompat.getLocation(value);
    }

    public static ResourceLocation fromNamespaceAndPath(String namespace, String path) {
        return RegistryCompat.getLocation(namespace, path);
    }
}
