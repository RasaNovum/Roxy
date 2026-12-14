package net.rasanovum.roxy.bridge;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class RoxyBlockStateBridge {
    private static final ClassValue<Access> ACCESS = new ClassValue<>() {
        @Override
        protected Access computeValue(Class<?> stateClass) {
            try {
                ClassLoader loader = stateClass.getClassLoader();
                Class<?> getter = Class.forName("net.minecraft.world.level.BlockGetter", false, loader);
                Class<?> position = Class.forName("net.minecraft.core.BlockPos", false, loader);
                Class<?> block = Class.forName("net.minecraft.world.level.block.Block", false, loader);
                Class<?> empty = Class.forName("net.minecraft.world.level.EmptyBlockGetter", false, loader);
                return new Access(stateClass.getMethod("getLightBlock", getter, position),
                        stateClass.getMethod("hasBlockEntity"), stateClass.getMethod("getBlock"),
                        block.getMethod("hasDynamicShape"), empty.getField("INSTANCE").get(null),
                        position.getField("ZERO").get(null));
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Unable to access block-state lighting", exception);
            }
        }
    };

    private RoxyBlockStateBridge() {}

    public static int getLightBlock(Object state) {
        Access access = ACCESS.get(state.getClass());
        try {
            if ((Boolean) access.hasBlockEntity.invoke(state)
                    && (Boolean) access.hasDynamicShape.invoke(access.getBlock.invoke(state))) return 0;
            return (Integer) access.lightBlock.invoke(state, access.emptyLevel, access.zeroPosition);
        } catch (InvocationTargetException exception) {
            return 0;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to bridge BlockState.getLightBlock", exception);
        }
    }

    private record Access(Method lightBlock, Method hasBlockEntity, Method getBlock, Method hasDynamicShape,
            Object emptyLevel, Object zeroPosition) {}
}
