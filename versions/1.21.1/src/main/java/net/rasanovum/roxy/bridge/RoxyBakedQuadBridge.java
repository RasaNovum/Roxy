package net.rasanovum.roxy.bridge;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.rasanovum.roxy.util.RoxyReflection;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class RoxyBakedQuadBridge {
    private static final ClassValue<ConsumerAccess> CONSUMERS = new ClassValue<>() {
        @Override
        protected ConsumerAccess computeValue(Class<?> type) {
            return ConsumerAccess.resolve(type);
        }
    };

    private RoxyBakedQuadBridge() {
    }

    public static Object writeQuad(Object consumer, Object quadObject, int metadata) {
        try {
            ConsumerAccess consumerAccess = CONSUMERS.get(consumer.getClass());
            BakedQuad quad = (BakedQuad) quadObject;

            if (quad.isShade()) {
                consumerAccess.setAnyShaded.invokeExact(consumer, true);
            }

            TextureAtlasSprite sprite = quad.getSprite();
            if (sprite != null) {
                SpriteContents contents = sprite.contents();
                if (contents != null && contents.animatedTexture != null) {
                    consumerAccess.setAnyDarkendTex.invokeExact(consumer, true);
                }
            }

            consumerAccess.ensureCanPut.invokeExact(consumer);
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            if (stride < 6 || stride * 4 != vertices.length) {
                throw new IllegalStateException("Unexpected BakedQuad vertex stride: " + vertices.length);
            }

            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * stride;
                consumerAccess.addVertex.invokeExact(
                        consumer,
                        Float.intBitsToFloat(vertices[offset]),
                        Float.intBitsToFloat(vertices[offset + 1]),
                        Float.intBitsToFloat(vertices[offset + 2])
                );
                consumerAccess.setUv.invokeExact(
                        consumer,
                        Float.intBitsToFloat(vertices[offset + 4]),
                        Float.intBitsToFloat(vertices[offset + 5])
                );
                consumerAccess.meta.invokeExact(consumer, metadata);
            }
            return consumer;
        } catch (RuntimeException | Error exception) {
            throw exception;
        } catch (Throwable exception) {
            throw new IllegalStateException("Unable to write a 1.21.1 BakedQuad", exception);
        }
    }

    private record ConsumerAccess(
            MethodHandle setAnyShaded,
            MethodHandle setAnyDarkendTex,
            MethodHandle ensureCanPut,
            MethodHandle addVertex,
            MethodHandle setUv,
            MethodHandle meta
    ) {
        private static ConsumerAccess resolve(Class<?> type) {
            try {
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                return new ConsumerAccess(
                        lookup.unreflectSetter(RoxyReflection.findField(type, "anyShaded"))
                                .asType(MethodType.methodType(void.class, Object.class, boolean.class)),
                        lookup.unreflectSetter(RoxyReflection.findField(type, "anyDarkendTex"))
                                .asType(MethodType.methodType(void.class, Object.class, boolean.class)),
                        lookup.unreflect(RoxyReflection.findMethod(type, "ensureCanPut"))
                                .asType(MethodType.methodType(void.class, Object.class)),
                        lookup.unreflect(RoxyReflection.findMethod(type, "addVertex", float.class, float.class, float.class))
                                .asType(MethodType.methodType(void.class, Object.class, float.class, float.class, float.class)),
                        lookup.unreflect(RoxyReflection.findMethod(type, "setUv", float.class, float.class))
                                .asType(MethodType.methodType(void.class, Object.class, float.class, float.class)),
                        lookup.unreflect(RoxyReflection.findMethod(type, "meta", int.class))
                                .asType(MethodType.methodType(void.class, Object.class, int.class))
                );
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
