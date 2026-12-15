package net.rasanovum.roxy.bridge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

public final class RoxyBlockStateBridge {
    private RoxyBlockStateBridge() {
    }

    public static int getLightBlock(Object state) {
        if (!(state instanceof BlockState blockState)) return 0;
        try {
            if (blockState.hasBlockEntity() && blockState.getBlock().hasDynamicShape()) {
                return 0;
            }
            return blockState.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (Error error) {
            throw error;
        } catch (Throwable ignored) {
            return 0;
        }
    }
}
