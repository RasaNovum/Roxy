package net.rasanovum.roxyhost;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class RoxyCopycatShapeFallback {
    private static final Map<Block, Optional<BlockState>> SLAB_TARGETS = new ConcurrentHashMap<>();

    private RoxyCopycatShapeFallback() {
    }

    public static BlockState approximate(BlockState copycatState, BlockState materialState) {
        if (copycatState == null || materialState == null) return materialState;
        if (copycatState.getBlock() instanceof StairBlock) {
            return materialState;
        }

        if (!copycatState.hasProperty(SlabBlock.TYPE)) return materialState;
        SlabType type = copycatState.getValue(SlabBlock.TYPE);
        if (type == SlabType.DOUBLE) {
            if (materialState.getBlock() instanceof SlabBlock && materialState.hasProperty(SlabBlock.TYPE)) {
                BlockState doubled = materialState.setValue(SlabBlock.TYPE, SlabType.DOUBLE);
                return doubled.hasProperty(SlabBlock.WATERLOGGED) ? doubled.setValue(SlabBlock.WATERLOGGED, false) : doubled;
            }
            return materialState;
        }
        if (copycatState.hasProperty(BlockStateProperties.AXIS)
                && copycatState.getValue(BlockStateProperties.AXIS) != Direction.Axis.Y) {
            return materialState;
        }

        BlockState target = SLAB_TARGETS.computeIfAbsent(materialState.getBlock(), RoxyCopycatShapeFallback::resolveSlab).orElse(null);
        if (target == null) return materialState;
        if (target.hasProperty(SlabBlock.TYPE)) {
            target = target.setValue(SlabBlock.TYPE, type);
        }
        if (target.hasProperty(SlabBlock.WATERLOGGED)) {
            target = target.setValue(SlabBlock.WATERLOGGED, waterlogged(copycatState));
        }
        return target;
    }

    private static boolean waterlogged(BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED);
    }

    private static Optional<BlockState> resolveSlab(Block material) {
        BlockState state = material.defaultBlockState();
        if (usableSlab(state)) return Optional.of(state);
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(material);
        String path = key.getPath();
        BlockState target = familySlab(key, path);
        if (target != null) return Optional.of(target);
        if (path.endsWith("_planks")) {
            target = familySlab(key, path.substring(0, path.length() - "_planks".length()));
            if (target != null) return Optional.of(target);
        }
        if (path.endsWith("_block")) {
            String base = path.substring(0, path.length() - "_block".length());
            if (!BuiltInRegistries.BLOCK.containsKey(key.withPath(base + "_planks"))) {
                target = familySlab(key, base);
                if (target != null) return Optional.of(target);
            }
        }
        if (path.endsWith("s")) {
            target = familySlab(key, path.substring(0, path.length() - 1));
            if (target != null) return Optional.of(target);
        }
        return Optional.empty();
    }

    private static BlockState familySlab(ResourceLocation key, String base) {
        ResourceLocation candidate = key.withPath(base + "_slab");
        if (!BuiltInRegistries.BLOCK.containsKey(candidate)) return null;
        BlockState state = BuiltInRegistries.BLOCK.get(candidate).defaultBlockState();
        return usableSlab(state) ? state : null;
    }

    private static boolean usableSlab(BlockState state) {
        return !state.hasBlockEntity()
                && state.getBlock() instanceof SlabBlock
                && !state.hasProperty(BlockStateProperties.AXIS);
    }
}
