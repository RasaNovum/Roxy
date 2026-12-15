package net.rasanovum.roxy.bridge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;

public final class RoxyLightMapBridge {
    private RoxyLightMapBridge() {
    }

    public static int getLightmapTextureId() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.gameRenderer == null) {
            throw new IllegalStateException("Minecraft GameRenderer is not available");
        }
        LightTexture lightTexture = minecraft.gameRenderer.lightTexture();
        if (lightTexture == null || lightTexture.lightTexture == null) {
            throw new IllegalStateException("Lightmap DynamicTexture is not available");
        }
        return lightTexture.lightTexture.getId();
    }
}
