package net.rasanovum.roxy.bridge;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public final class RoxyFluidStateBridge {
    private RoxyFluidStateBridge() {
    }

    public static boolean isFluidBlockState(Object state) {
        if (!(state instanceof BlockState blockState)) return false;
        Block block = blockState.getBlock();
        if (block instanceof LiquidBlock) return true;
        FluidState fluidState = blockState.getFluidState();
        if (fluidState == null || fluidState.isEmpty()) return false;
        BlockState legacy = fluidState.createLegacyBlock();
        return legacy != null && legacy.getBlock() == block;
    }
}
