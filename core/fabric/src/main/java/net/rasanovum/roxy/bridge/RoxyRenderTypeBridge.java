package net.rasanovum.roxy.bridge;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.state.BlockState;

public final class RoxyRenderTypeBridge {
    private RoxyRenderTypeBridge() {
    }

    public static Object getChunkRenderType(Object state, Object fallback) {
        if (fallback != null) return fallback;
        if (!(state instanceof BlockState blockState)) return RenderType.solid();
        return ItemBlockRenderTypes.getChunkRenderType(blockState);
    }
}
