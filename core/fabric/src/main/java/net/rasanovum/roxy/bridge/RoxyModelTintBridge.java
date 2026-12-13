package net.rasanovum.roxy.bridge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class RoxyModelTintBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final Map<Object, TintPlan> PLANS = new ConcurrentHashMap<>();
    private static volatile boolean tintFailureLogged;

    private RoxyModelTintBridge() {
    }

    public static void clear() {
        PLANS.clear();
    }

    public static void beginBlock(Object state) {
        if (state == null) return;
        PLANS.put(state, new TintPlan());
    }

    public static int metadata(Object stateObject, Object quadObject, int layerMetadata) {
        if (!(stateObject instanceof BlockState state) || !(quadObject instanceof BakedQuad quad)) return layerMetadata;
        int index = quad.getTintIndex();
        if (index < 0) return layerMetadata;
        TintPlan plan = PLANS.computeIfAbsent(state, ignored -> new TintPlan());
        synchronized (plan) {
            Tint tint = plan.tints.get(index);
            if (tint == null) {
                tint = inspectTint(state, index);
                plan.tints.put(index, tint);
            }
            if (tint.biomeDependent) {
                if (plan.biomeIndex < 0) plan.biomeIndex = index;
                if (plan.biomeIndex != index && !plan.warned) {
                    plan.warned = true;
                    LOGGER.warn("Voxy supports one biome tint per model: {} uses indices {} and {}",
                            state, plan.biomeIndex, index);
                }
                return layerMetadata | 4;
            }
            return layerMetadata | 8 | (tint.colour & 0xFFFFFF) << 4;
        }
    }

    public static Object wrapProvider(Object provider) {
        if (!(provider instanceof BlockColor blockColor)) return provider;
        return (BlockColor) (state, level, pos, tintIndex) -> {
            int effectiveIndex = tintIndex;
            if (state != null) {
                TintPlan plan = PLANS.get(state);
                if (plan != null && plan.biomeIndex >= 0) effectiveIndex = plan.biomeIndex;
            }
            try {
                return blockColor.getColor(state, level, pos, effectiveIndex);
            } catch (RuntimeException exception) {
                if (level != null && level.getClass().getName().startsWith("me.cortex.voxy.")) {
                    if (!tintFailureLogged) {
                        tintFailureLogged = true;
                        LOGGER.warn("Unable to evaluate tint color for {} (index {}); falling back to untinted", state, effectiveIndex, exception);
                    }
                    return -1;
                }
                throw exception;
            }
        };
    }

    public static int tintSample(int abgr, int metadata) {
        if ((metadata & 8) == 0) return abgr;
        int rgb = metadata >>> 4;
        int red = (abgr & 255) * ((rgb >>> 16) & 255) / 255;
        int green = ((abgr >>> 8) & 255) * ((rgb >>> 8) & 255) / 255;
        int blue = ((abgr >>> 16) & 255) * (rgb & 255) / 255;
        return (abgr & 0xFF000000) | red | green << 8 | blue << 16;
    }

    private static Tint inspectTint(BlockState state, int index) {
        boolean[] dependent = {false};
        BlockAndTintGetter probe = new BlockAndTintGetter() {
            @Override
            public float getShade(Direction direction, boolean shade) {
                return 1.0F;
            }

            @Override
            public LevelLightEngine getLightEngine() {
                return null;
            }

            @Override
            public int getBlockTint(BlockPos pos, ColorResolver resolver) {
                dependent[0] = true;
                return 0xFFFFFF;
            }

            @Override
            public BlockEntity getBlockEntity(BlockPos pos) {
                return null;
            }

            @Override
            public BlockState getBlockState(BlockPos pos) {
                return state;
            }

            @Override
            public FluidState getFluidState(BlockPos pos) {
                return Fluids.EMPTY.defaultFluidState();
            }

            @Override
            public int getHeight() {
                return 16;
            }

            @Override
            public int getMinBuildHeight() {
                return 0;
            }
        };
        try {
            int colour = Minecraft.getInstance().getBlockColors().getColor(state, probe, BlockPos.ZERO, index);
            return new Tint(colour, dependent[0]);
        } catch (Error error) {
            throw error;
        } catch (Throwable throwable) {
            if (!tintFailureLogged) {
                tintFailureLogged = true;
                LOGGER.warn("Unable to inspect tint color for {} (index {}); falling back to untinted", state, index, throwable);
            }
            return new Tint(-1, dependent[0]);
        }
    }

    private static final class TintPlan {
        private final Map<Integer, Tint> tints = new HashMap<>();
        private volatile int biomeIndex = -1;
        private boolean warned;
    }

    private record Tint(int colour, boolean biomeDependent) {
    }
}
