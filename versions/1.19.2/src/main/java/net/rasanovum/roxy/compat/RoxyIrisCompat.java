package net.rasanovum.roxy.compat;

import java.lang.reflect.Method;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class RoxyIrisCompat {
    private static final String SAMPLER_HOLDER = "net.coderbot.iris.gl.sampler.SamplerHolder";
    private static final String TEXTURE_TYPE = "net.coderbot.iris.gl.texture.TextureType";
    private static final String GL_SAMPLER = "net.coderbot.iris.gl.sampler.GlSampler";
    private static Object mippedNearest;
    private static Object nearest;

    private RoxyIrisCompat() {
    }

    public static void addPostprocessSamplers(Object renderer, Object holder) {
        try {
            var pipelineField = renderer.getClass().getDeclaredField("pipeline");
            pipelineField.setAccessible(true);
            addVoxySamplers(pipelineField.get(renderer), holder);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not register Voxy postprocess samplers", exception);
        }
    }

    public static void addVoxySamplers(Object pipeline, Object holder) {
        try {
            ClassLoader loader = holder.getClass().getClassLoader();
            Class<?> pipelineType = Class.forName("net.coderbot.iris.pipeline.newshader.NewWorldRenderingPipeline", false, loader);
            if (!pipelineType.isInstance(pipeline)) return;
            Class<?> holderType = Class.forName(SAMPLER_HOLDER, false, loader);
            Class<?> voxySamplers = Class.forName("me.cortex.voxy.client.iris.VoxySamplers", false, loader);
            voxySamplers.getMethod("addSamplers", pipelineType, holderType).invoke(null, pipeline, holder);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not register Voxy postprocess samplers", exception);
        }
    }

    public static synchronized Object mippedNearest() {
        if (mippedNearest == null) mippedNearest = createSampler(RoxyIrisCompat.class.getClassLoader(), true);
        return mippedNearest;
    }

    public static synchronized Object nearest(ClassLoader loader) {
        if (nearest == null) nearest = createSampler(loader, false);
        return nearest;
    }

    private static Object createSampler(ClassLoader loader, boolean mipmapped) {
        try {
            Class<?> sampler = Class.forName(GL_SAMPLER, true, loader);
            return sampler.getConstructor(boolean.class, boolean.class, boolean.class, boolean.class)
                    .newInstance(false, mipmapped, false, false);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not create the Oculus sampler", exception);
        }
    }

    public static int bufferId(Object holder, int index) {
        try {
            java.lang.reflect.Field field = holder.getClass().getDeclaredField("buffers");
            field.setAccessible(true);
            Object[] buffers = (Object[]) field.get(holder);
            if (index < 0 || index >= buffers.length || buffers[index] == null) {
                throw new IllegalStateException("Oculus shader storage buffer does not exist: " + index);
            }
            return (Integer) buffers[index].getClass().getMethod("getId").invoke(buffers[index]);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not read the Oculus shader storage buffer", exception);
        }
    }

    public static Supplier<?> samplerSupplier(Object sampler) {
        return () -> sampler;
    }

    public static boolean addDynamicSampler(
            Object holder,
            Object textureType,
            IntSupplier textureId,
            Supplier<?> samplerFactory,
            String[] names
    ) {
        ClassLoader loader = holder.getClass().getClassLoader();
        try {
            Class<?> holderType = Class.forName(SAMPLER_HOLDER, false, loader);
            Class<?> textureTypeType = Class.forName(TEXTURE_TYPE, false, loader);
            try {
                Method newer = holderType.getMethod(
                        "addDynamicSampler",
                        textureTypeType,
                        IntSupplier.class,
                        Supplier.class,
                        String[].class
                );
                return (Boolean) newer.invoke(holder, new Object[]{textureType, textureId, samplerFactory, names});
            } catch (NoSuchMethodException ignored) {
                Class<?> samplerType = Class.forName(GL_SAMPLER, false, loader);
                Method older = holderType.getMethod(
                        "addDynamicSampler",
                        textureTypeType,
                        IntSupplier.class,
                        samplerType,
                        String[].class
                );
                return (Boolean) older.invoke(
                        holder,
                        new Object[]{textureType, textureId, samplerFactory.get(), names}
                );
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            throw new IllegalStateException("Roxy could not bridge Iris's dynamic sampler API", exception);
        }
    }
}

