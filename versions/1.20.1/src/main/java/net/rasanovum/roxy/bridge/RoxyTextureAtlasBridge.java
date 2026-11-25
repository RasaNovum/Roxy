package net.rasanovum.roxy.bridge;

import net.minecraft.client.renderer.texture.TextureAtlas;

public final class RoxyTextureAtlasBridge {
    private RoxyTextureAtlasBridge() {
    }

    public static int getMaxSupportedTextureSize(Object textureAtlas) {
        if (!(textureAtlas instanceof TextureAtlas atlas)) {
            throw new IllegalArgumentException("TextureAtlas is invalid: " + textureAtlas);
        }
        return atlas.maxSupportedTextureSize();
    }
}
