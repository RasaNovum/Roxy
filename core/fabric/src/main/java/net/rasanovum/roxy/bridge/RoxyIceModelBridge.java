package net.rasanovum.roxy.bridge;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class RoxyIceModelBridge {
    private static final int TRANSLUCENT_FLAG = 4;
    private static final int ICE_BACKFACE_FLAG = 0x10;

    private RoxyIceModelBridge() {
    }

    public static int addIceBackfaceFlag(Object state, int flags) {
        if (!(state instanceof BlockState blockState) || (flags & TRANSLUCENT_FLAG) == 0) return flags;
        Block block = blockState.getBlock();
        if (block == Blocks.ICE || block == Blocks.FROSTED_ICE) {
            return flags | ICE_BACKFACE_FLAG;
        }
        return flags;
    }
}
