package net.rasanovum.roxy.loader;

import net.rasanovum.roxy.core.RoxyInstanceLockPatch;
import net.rasanovum.roxy.core.RoxyIrisSamplerPatch;
import net.rasanovum.roxy.core.RoxyPaletteCompatPatch;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.AnnotationRemapper;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.FieldRemapper;
import org.objectweb.asm.commons.MethodRemapper;
import org.objectweb.asm.commons.Remapper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class RoxyBytecodeRemapper {
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";
    private static final String OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;";
    private static final String ACCESSOR = "Lorg/spongepowered/asm/mixin/gen/Accessor;";
    private static final String INVOKER = "Lorg/spongepowered/asm/mixin/gen/Invoker;";
    private static final String AT = "Lorg/spongepowered/asm/mixin/injection/At;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    private static final String MODIFY_ARG = "Lorg/spongepowered/asm/mixin/injection/ModifyArg;";
    private static final String MODIFY_ARGS = "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;";
    private static final String MODIFY_VARIABLE = "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;";
    private static final String MODIFY_CONSTANT = "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;";
    private static final String BLOCK_COLORS = "net/minecraft/client/color/block/BlockColors";
    private static final String COLOR_COMPAT = "net/rasanovum/roxy/bridge/RoxyColorBridge";
    private static final String COLOR_HELPER_NEW = "net/minecraft/class_9848";
    private static final String FABRIC_METADATA = "net/fabricmc/loader/api/metadata/ModMetadata";
    private static final String FABRIC_CUSTOM_VALUE = "net/fabricmc/loader/api/metadata/CustomValue";
    private static final String LOADER_COMPAT = "net/rasanovum/roxyhost/RoxyFabricMetadataCompat";
    private static final String MINECRAFT = "net/minecraft/client/Minecraft";
    private static final String MINECRAFT_LEVEL_RENDERER = "net/minecraft/client/renderer/LevelRenderer";
    private static final String GAME_RENDERER = "net/minecraft/client/renderer/GameRenderer";
    private static final String MINECRAFT_SCREEN = "Lnet/minecraft/client/gui/screens/Screen;";
    private static final String IDENTIFIER = "net/minecraft/resources/Identifier";
    private static final String RESOURCE_LOCATION = "net/minecraft/resources/ResourceLocation";
    private static final String NEWER_DISCONNECT = "disconnect(" + MINECRAFT_SCREEN + "ZZ)V";
    private static final String MC_1_21_1_DISCONNECT = "disconnect(" + MINECRAFT_SCREEN + "Z)V";
    private static final String VOXY_WORLD_MIXIN = "me/cortex/voxy/commonImpl/mixin/minecraft/MixinWorld";
    private static final String VOXY_RENDER_DATA_FACTORY =
            "me/cortex/voxy/client/core/rendering/building/RenderDataFactory";
    private static final String VOXY_RENDER_GENERATION_SERVICE =
            "me/cortex/voxy/client/core/rendering/building/RenderGenerationService";
    private static final String VOXY_RENDER_COMPAT = "net/rasanovum/roxy/patch/RoxyVoxyRenderPatch";
    private static final String VOXY_REQUEST_COMPAT = "net/rasanovum/roxy/patch/RoxyVoxyRequestPatch";
    private static final String VOXY_IMPORT_COMPAT = "net/rasanovum/roxy/compat/RoxyVoxyImportCompat";
    private static final String ROXY_VOXY_RENDER_RELOAD_COMPAT =
            "net/rasanovum/roxy/compat/RoxyVoxyRendererReloadCompat";
    private static final String VOXY_COMMANDS = "me/cortex/voxy/client/VoxyCommands";
    private static final String VOXY_RENDER_SYSTEM_BRIDGE =
            "me/cortex/voxy/client/core/IGetVoxyRenderSystem";
    private static final String VOXY_ASYNC_NODE_MANAGER =
            "me/cortex/voxy/client/core/rendering/hierachical/AsyncNodeManager";
    private static final String VOXY_HIERARCHICAL_OCCLUSION_TRAVERSER =
            "me/cortex/voxy/client/core/rendering/hierachical/HierarchicalOcclusionTraverser";
    private static final String VOXY_CHUNK_BOUND_RENDERER =
            "me/cortex/voxy/client/core/rendering/ChunkBoundRenderer";
    private static final String VOXY_LEVEL_RENDERER_MIXIN =
            "me/cortex/voxy/client/mixin/minecraft/MixinLevelRenderer";
    private static final String VOXY_NODE_MANAGER =
            "me/cortex/voxy/client/core/rendering/hierachical/NodeManager";
    private static final String VOXY_NODE_STORE =
            "me/cortex/voxy/client/core/rendering/hierachical/NodeStore";
    private static final String VOXY_SINGLE_NODE_REQUEST =
            "me/cortex/voxy/client/core/rendering/hierachical/SingleNodeRequest";
    private static final String VOXY_NODE_CHILD_REQUEST =
            "me/cortex/voxy/client/core/rendering/hierachical/NodeChildRequest";
    private static final String VOXY_ALLOCATION_LIST =
            "me/cortex/voxy/client/core/util/ExpandingObjectAllocationList";
    private static final String VOXY_SECTION_WATCHER =
            "me/cortex/voxy/client/core/rendering/ISectionWatcher";
    private static final String VOXY_HIERARCHICAL_BIT_SET =
            "me/cortex/voxy/common/util/HierarchicalBitSet";
    private static final String FASTUTIL_LONG_INT_MAP =
            "it/unimi/dsi/fastutil/longs/Long2IntOpenHashMap";
    private static final String VOXY_WORLD_CALLBACK = "voxy$injectIdentifier";
    private static final String VOXY_WORLD_CALLBACK_ORIGINAL = "roxy$voxyInjectIdentifier";
    private static final String VOXY_WORLD_IMPORTER =
            "me/cortex/voxy/commonImpl/importers/WorldImporter";
    private static final String VOXY_DEFAULT_BIOME_PROVIDER = VOXY_WORLD_IMPORTER + "$1";
    private static final String VOXY_PALETTED_CONTAINER_FACTORY = "net/minecraft/class_11897";
    private static final String VOXY_PALETTED_CONTAINER_FACTORY_COMPAT =
            "net/rasanovum/roxyhost/RoxyPalettedContainerFactory";
    private static final String VOXY_WORLD_CALLBACK_1_21_1 =
            "(Lnet/minecraft/world/level/storage/WritableLevelData;"
                    + "Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/core/Holder;"
                    + "Ljava/util/function/Supplier;ZZJILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String VOXY_WORLD_CALLBACK_1_21_11 =
            "(Lnet/minecraft/world/level/storage/WritableLevelData;"
                    + "Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/core/RegistryAccess;"
                    + "Lnet/minecraft/core/Holder;"
                    + "ZZJILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String VOXY_CLIENT_LEVEL_MIXIN = "me/cortex/voxy/client/mixin/minecraft/MixinClientLevel";
    private static final String VOXY_CLIENT_LEVEL_CALLBACK = "voxy$getBottom";
    private static final String VOXY_CLIENT_LEVEL_CALLBACK_ORIGINAL = "roxy$voxyGetBottom";
    private static final String VOXY_CLIENT_LEVEL_CALLBACK_1_21_11 =
            "(Lnet/minecraft/client/multiplayer/ClientPacketListener;"
                    + "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;"
                    + "Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/core/Holder;IILnet/minecraft/client/renderer/LevelRenderer;ZJIL"
                    + "org/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String VOXY_CLIENT_LEVEL_CALLBACK_1_21_1 =
            "(Lnet/minecraft/client/multiplayer/ClientPacketListener;"
                    + "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;"
                    + "Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/core/Holder;IILjava/util/function/Supplier;"
                    + "Lnet/minecraft/client/renderer/LevelRenderer;ZJL"
                    + "org/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String VOXY_RENDER_SYSTEM_MIXIN = "me/cortex/voxy/client/mixin/minecraft/MixinRenderSystem";
    private static final String VOXY_RENDER_SYSTEM_CALLBACK = "voxy$injectInit";
    private static final String VOXY_RENDER_SYSTEM_CALLBACK_NEW =
            "(IZLorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String BLOCK_STATE = "net/minecraft/world/level/block/state/BlockState";
    private static final String BLOCK = "net/minecraft/world/level/block/Block";
    private static final String LIQUID_BLOCK = "net/minecraft/world/level/block/LiquidBlock";
    private static final String BLOCK_STATE_COMPAT = "net/rasanovum/roxy/bridge/RoxyBlockStateBridge";
    private static final String FLUID_STATE_COMPAT = "net/rasanovum/roxy/bridge/RoxyFluidStateBridge";
    private static final String COMPOUND_TAG = "net/minecraft/nbt/CompoundTag";
    private static final String COMPOUND_TAG_COMPAT = "net/rasanovum/roxy/bridge/RoxyCompoundTagBridge";
    private static final String TEXTURE_ATLAS = "net/minecraft/client/renderer/texture/TextureAtlas";
    private static final String TEXTURE_ATLAS_COMPAT = "net/rasanovum/roxy/bridge/RoxyTextureAtlasBridge";
    private static final String VOXY_TEXTURE_BAKERY = "me/cortex/voxy/client/core/model/bakery/SoftwareModelTextureBakery";
    private static final String VOXY_MODEL_FACTORY = "me/cortex/voxy/client/core/model/ModelFactory";
    private static final String TEXTURE_COMPAT = "net/rasanovum/roxy/bridge/RoxyTextureBridge";
    private static final String VOXY_RASTERIZER = "Lme/cortex/voxy/client/core/model/bakery/SoftwareRasterizer;";
    private static final String VOXY_LIGHT_MAP_HELPER = "me/cortex/voxy/client/core/rendering/util/LightMapHelper";
    private static final String LIGHT_MAP_COMPAT = "net/rasanovum/roxy/bridge/RoxyLightMapBridge";
    private static final String VOXY_IRIS_PIPELINE_MIXIN =
            "me/cortex/voxy/client/mixin/iris/MixinIrisRenderingPipeline";
    private static final String VOXY_IRIS_SHADER_PATCH =
            "me/cortex/voxy/client/iris/IrisShaderPatch";
    private static final String VOXY_IRIS_SAMPLERS =
            "me/cortex/voxy/client/iris/VoxySamplers";
    private static final String VOXY_IRIS_SAMPLER_HOLDER =
            "me/cortex/voxy/client/iris/IrisVoxyRenderPipelineData$2";
    private static final String VOXY_IRIS_PIPELINE_DATA =
            "me/cortex/voxy/client/iris/IrisVoxyRenderPipelineData";
    private static final String IRIS_SAMPLER_HOLDER =
            "net/irisshaders/iris/gl/sampler/SamplerHolder";
    private static final String IRIS_GL_SAMPLER =
            "net/irisshaders/iris/gl/sampler/GlSampler";
    private static final String IRIS_SAMPLER_COMPAT =
            "net/rasanovum/roxy/compat/RoxyIrisCompat";
    private static final String GSON_BUILDER = "com/google/gson/GsonBuilder";
    private static final String GSON_STRICTNESS = "com/google/gson/Strictness";
    private static final String VOXY_VERTEX_CONSUMER = "me/cortex/voxy/client/core/model/bakery/ReuseVertexConsumer";
    private static final String VOXY_VERTEX_CONSUMER_COMPAT = "net/rasanovum/roxy/bridge/RoxyBakedQuadBridge";
    private static final String VOXY_ICE_MODEL_COMPAT = "net/rasanovum/roxy/bridge/RoxyIceModelBridge";
    private static final String BAKED_MODEL = "net/minecraft/client/resources/model/BakedModel";
    private static final String BAKED_QUAD = "net/minecraft/client/renderer/block/model/BakedQuad";
    private static final String TEXTURE_ATLAS_SPRITE = "net/minecraft/client/renderer/texture/TextureAtlasSprite";
    private static final String DIRECTION = "net/minecraft/core/Direction";
    private static final String RANDOM_SOURCE = "net/minecraft/util/RandomSource";
    private static final String RENDER_SHAPE = "net/minecraft/world/level/block/RenderShape";
    private static final String POSE_STACK = "com/mojang/blaze3d/vertex/PoseStack";
    private static final String QUATERNION_FC = "Lorg/joml/Quaternionfc;";
    private static final String QUATERNION_F = "Lorg/joml/Quaternionf;";
    private static final String MATRIX4FC = "Lorg/joml/Matrix4fc;";
    private static final String MATRIX4F = "Lorg/joml/Matrix4f;";
    private static final String GL_STATE_MANAGER_NEW = "com/mojang/blaze3d/opengl/GlStateManager";
    private static final String GL_STATE_MANAGER_1_21_1 = "com/mojang/blaze3d/platform/GlStateManager";
    private static final String VOXY_RENDER_SYSTEM = "me/cortex/voxy/client/core/VoxyRenderSystem";
    private static final String VOXY_MODEL_BAKERY = "me/cortex/voxy/client/core/model/ModelBakerySubsystem";
    private static final String VOXY_MODEL_STORE = "me/cortex/voxy/client/core/model/ModelStore";
    private static final String VOXY_CLIENT_INSTANCE = "me/cortex/voxy/client/VoxyClientInstance";
    private static final String VOXY_CONFIG = "me/cortex/voxy/client/config/VoxyConfig";
    private static final String VOXY_VIEWPORT = "me/cortex/voxy/client/core/rendering/Viewport";
    private static final String VOXY_MDIC_SECTION_RENDERER = "me/cortex/voxy/client/core/rendering/section/backend/mdic/MDICSectionRenderer";
    private static final String VOXY_RENDER_PROPERTIES = "me/cortex/voxy/client/core/RenderProperties";
    private static final String VOXY_IRIS_RENDER_PIPELINE = "me/cortex/voxy/client/core/IrisVoxyRenderPipeline";
    private static final String VOXY_DEFAULT_CHUNK_RENDERER = "me/cortex/voxy/client/mixin/sodium/MixinDefaultChunkRenderer";
    private static final String SODIUM_CHUNK_RENDER_MATRICES = "net/caffeinemc/mods/sodium/client/render/chunk/ChunkRenderMatrices";
    private static final String SODIUM_TERRAIN_RENDER_PASS = "net/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass";
    private static final String SODIUM_CAMERA_TRANSFORM = "net/caffeinemc/mods/sodium/client/render/viewport/CameraTransform";
    private static final String SODIUM_FOG_PARAMETERS_NEW = "net/caffeinemc/mods/sodium/client/util/FogParameters";
    private static final String SODIUM_FOG_PARAMETERS = "net/rasanovum/roxy/fog/RoxyFogParameters";
    private static final String CHUNK_SECTION_LAYER_NEW = "net/minecraft/class_11515";
    private static final String RENDER_TYPE = "net/minecraft/client/renderer/RenderType";
    private static final String ITEM_BLOCK_RENDER_TYPES = "net/minecraft/client/renderer/ItemBlockRenderTypes";
    private static final String RENDER_TYPE_COMPAT = "net/rasanovum/roxy/bridge/RoxyRenderTypeBridge";
    private static final String DYNAMIC_TREES_COMPAT = "net/rasanovum/roxy/bridge/RoxyDynamicTreesBridge";
    private static final String VOXY_SETUP_VIEWPORT_1_21_1 =
            "(L" + SODIUM_CHUNK_RENDER_MATRICES + ";DDD)L" + VOXY_VIEWPORT + ";";

    private static final class RoxyClassWriter extends ClassWriter {
        private final ClassLoader contextClassLoader;

        private RoxyClassWriter(ClassReader reader, int flags) {
            super(reader, flags);
            this.contextClassLoader = Thread.currentThread().getContextClassLoader();
        }

        @Override
        protected String getCommonSuperClass(String type1, String type2) {
            if (type1.equals(type2)) return type1;

            try {
                Class<?> first = loadClass(type1);
                Class<?> second = loadClass(type2);
                if (first == null || second == null) return "java/lang/Object";
                if (first.isAssignableFrom(second)) return toInternalName(first);
                if (second.isAssignableFrom(first)) return toInternalName(second);
                if (first.isInterface() || second.isInterface()) return "java/lang/Object";

                do {
                    first = first.getSuperclass();
                } while (first != null && !first.isAssignableFrom(second));
                return first == null ? "java/lang/Object" : toInternalName(first);
            } catch (LinkageError | SecurityException ignored) {
                return "java/lang/Object";
            }
        }

        private Class<?> loadClass(String internalName) {
            String binaryName = internalName.replace('/', '.');
            ClassLoader ownClassLoader = RoxyBytecodeRemapper.class.getClassLoader();
            ClassLoader systemClassLoader = ClassLoader.getSystemClassLoader();
            Class<?> loaded = tryLoad(binaryName, contextClassLoader);
            if (loaded != null) return loaded;
            loaded = tryLoad(binaryName, ownClassLoader);
            if (loaded != null) return loaded;
            loaded = tryLoad(binaryName, systemClassLoader);
            if (loaded != null) return loaded;
            return tryLoad(binaryName, null);
        }

        private static Class<?> tryLoad(String binaryName, ClassLoader classLoader) {
            try {
                return Class.forName(binaryName, false, classLoader);
            } catch (ClassNotFoundException | LinkageError | SecurityException ignored) {
                return null;
            }
        }

        private static String toInternalName(Class<?> type) {
            return type.getName().replace('.', '/');
        }
    }

    private RoxyBytecodeRemapper() {
    }

    public static byte[] remap(byte[] input, RoxyMappings mappings) {
        return remap(input, mappings, true);
    }

    public static byte[] remap(byte[] input, RoxyMappings mappings, boolean patchFabricMetadata) {
        ClassReader reader = new ClassReader(input);
        MixinMetadata metadata = MixinMetadata.read(reader);
        String sourceClass = reader.getClassName();
        RoxyRemapper remapper = new RoxyRemapper(mappings, sourceClass, metadata);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new RoxyClassRemapper(writer, remapper, metadata), 0);
        byte[] output = patchJavaVersion(patchNeoForgeColorMapAccess(patchClasspathDirectoryScan(writer.toByteArray())));
        output = patchVoxyFogParameters(output);
        output = patchVoxyMissingStates(output);
        output = patchVoxyTextureTintUpload(output);
        output = patchVoxyNormalFog(output);
        output = patchVoxyTerrainFogUpload(output);
        output = patchVoxySsaoFogUpload(output);
        output = patchVoxyNormalFogSetup(output);
        output = patchVoxyChunkSectionLayer(output);
        output = patchVoxyWorldCallback(output);
        output = patchVoxyNodeStore(output);
        output = patchVoxyAllocationList(output);
        output = patchVoxyAsyncNodeManager(output);
        output = patchLegacySharedWorkerWake(output);
        output = patchVoxyTraversalRequestSubmission(output);
        output = patchVoxyNodeManagerRequests(output);
        output = patchVoxyClientLevelCallback(output);
        output = patchChunkUnloadCallback(output);
        output = patchClientSessionStart(output);
        output = patchVoxyRenderGenerationService(output);
        output = patchVoxyRenderSystemCallback(output);
        output = patchVoxyRenderSystemShutdown(output);
        output = patchVoxyRenderSystemWorkDrain(output);
        output = patchVoxyChunkBoundReset(output);
        output = patchVoxyVisibleChunkBounds(output);
        output = patchVoxyDepthClearState(output);
        output = patchVoxyLevelRendererLifecycle(output);
        output = patchVoxyCommandsReload(output);
        output = patchVoxyRenderSystemViewport(output);
        output = patchVoxyDefaultChunkRenderer(output);
        output = patchVoxyTextureSetup(output);
        output = patchVoxyBakedModel(output);
        output = patchVoxyModelTinting(output);
        output = patchVoxyModelFactory(output);
        output = patchVoxyModelColorGetter(output);
        output = patchVoxyIceModelFlags(output);

        output = patchVoxyModelBakeryConstructorCleanup(output);
        output = patchVoxyRenderSystemConstructorCleanup(output);
        output = patchVoxyFluidClassification(output);
        output = patchVoxyMetaFromLayer(output);
        output = patchVoxyVertexConsumer(output);
        output = patchVoxyLightMapHelper(output);
        output = patchVoxyIrisPipeline(output);
        output = patchLegacyIrisConstructorCallbacks(output);
        output = patchLegacyIrisPipeline(output);
        output = patchVoxyIrisDepthOutput(output);
        output = patchVoxyIrisSamplers(output);
        output = patchLegacyIrisSamplerInjection(output);
        output = patchVoxyIrisSamplerHolder(output);
        output = patchUnsupportedOculusUniforms(output);
        output = patchVoxyGsonCompatibility(output);
        output = patchVoxyIntegratedServerWorldPath(output);
        output = patchVoxyPalettedContainerFactory(output);
        output = patchVoxyWorldImporterDefaultBiomeProvider(output);
        output = patchVoxyStoredStateDataFix(output);
        output = patchVoxyConfigDefaults(output);

        output = patchMinecraftVersionBridges(output);
        output = RoxyFramebufferResizePatch.patchNormalRenderPipeline(output);
        output = RoxyIntelPrefixSumPatch.patch(output);
        output = patchMacOSGraphicsGuard(output);
        output = patchVoxyJomlMemoryAccess(output);
        output = patchFabricMetadata ? patchFabricMetadataAccess(output) : output;
        output = RoxyInstanceLockPatch.patch(output);
        output = RoxyIrisSamplerPatch.patch(output);
        output = RoxyPaletteCompatPatch.patch(output);
        output = patchThirdPartyCompat(output);
        return relocateFabricLoaderApi(patchJava17Api(relocateEmbeddium(patchLegacyEmbeddium(patchStairModelAccess(patchEmbeddiumColorMixer(output))))));
    }

    private static byte[] patchLegacySharedWorkerWake(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String manager = "me/cortex/voxy/common/thread/MultiThreadPrioritySemaphore";
        String block = manager + "$Block";
        if (!reader.getClassName().equals(manager)) return input;
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private boolean poolFound;
            private boolean wakeFound;

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                if (name.equals("pooledSemaphore") && descriptor.equals("Ljava/util/concurrent/Semaphore;")) poolFound = true;
                return super.visitField(access, name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if (name.equals("roxy$wakePending") && descriptor.equals("(L" + block + ";)V")) wakeFound = true;
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (!poolFound) throw new IllegalStateException("Roxy: unsupported Voxy shared worker semaphore layout");
                if (wakeFound) {
                    super.visitEnd();
                    return;
                }
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "roxy$wakePending", "(L" + block + ";)V", null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitFieldInsn(Opcodes.GETFIELD, block, "blockSemaphore", "Ljava/util/concurrent/Semaphore;");
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, manager, "pooledSemaphore", "Ljava/util/concurrent/Semaphore;");
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/concurrent/Semaphore", "availablePermits", "()I", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/concurrent/Semaphore", "release", "(I)V", false);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(2, 2);
                method.visitEnd();
                super.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchLegacyIrisPipeline(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_IRIS_PIPELINE_MIXIN)) return input;
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, 0);
        for (var method : node.methods) {
            if (!method.name.equals("voxy$injectViewportSetup") || method.visibleAnnotations == null) continue;
            for (var annotation : method.visibleAnnotations) {
                if (!annotation.desc.equals(INJECT) || annotation.values == null) continue;
                for (int i = 0; i < annotation.values.size(); i += 2) {
                    if (!annotation.values.get(i).equals("at")) continue;
                    Object value = annotation.values.get(i + 1);
                    if (value instanceof java.util.List<?> list) {
                        for (Object element : list) if (element instanceof org.objectweb.asm.tree.AnnotationNode at)
                            at.values = new java.util.ArrayList<>(java.util.List.of("value", "HEAD"));
                    } else if (value instanceof org.objectweb.asm.tree.AnnotationNode at) {
                        at.values = new java.util.ArrayList<>(java.util.List.of("value", "HEAD"));
                    }
                }
            }
        }
        ClassWriter writer = new ClassWriter(reader, 0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchUnsupportedOculusUniforms(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String name = reader.getClassName();
        if (!name.equals(VOXY_IRIS_PIPELINE_DATA) && !name.equals(VOXY_IRIS_PIPELINE_DATA + "$1")
                && !name.equals(VOXY_IRIS_PIPELINE_DATA + "$4")) return input;
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, 0);
        String missing = "net/irisshaders/iris/uniforms/custom/cached/Int3VectorCachedUniform";
        node.methods.removeIf(method -> method.desc.contains(missing));
        for (var method : node.methods) {
            if (method.name.startsWith("lambda$createWriter$") || method.name.equals("lambda$uniform3f$4")) {
                for (var instruction = method.instructions.getFirst(); instruction != null;) {
                    var next = instruction.getNext();
                    if (instruction instanceof org.objectweb.asm.tree.TypeInsnNode cast
                            && cast.getOpcode() == Opcodes.CHECKCAST && cast.desc.startsWith("org/joml/")) {
                        var call = cast.getNext();
                        while (call != null && !(call instanceof org.objectweb.asm.tree.MethodInsnNode)) call = call.getNext();
                        if (call instanceof org.objectweb.asm.tree.MethodInsnNode target && target.name.equals("getToAddress")) {
                            String bridge = switch (cast.desc) {
                                case "org/joml/Vector2f" -> "writeFloat2";
                                case "org/joml/Vector3f" -> "writeFloat3";
                                case "org/joml/Vector4f" -> "writeFloat4";
                                case "org/joml/Vector2i" -> "writeInt2";
                                case "org/joml/Matrix4f" -> "writeMatrix";
                                default -> throw new IllegalStateException("Roxy: unsupported Oculus uniform matrix type " + cast.desc);
                            };
                            target.setOpcode(Opcodes.INVOKESTATIC);
                            target.owner = "net/rasanovum/roxy/bridge/RoxyOculusBridge";
                            target.name = bridge;
                            target.desc = "(Ljava/lang/Object;J)V";
                            target.itf = false;
                            var pop = target.getNext();
                            while (pop != null && pop.getOpcode() < 0) pop = pop.getNext();
                            if (pop == null || pop.getOpcode() != Opcodes.POP)
                                throw new IllegalStateException("Roxy: unsupported Oculus uniform write layout");
                            method.instructions.remove(pop);
                            method.instructions.remove(cast);
                        }
                    }
                    instruction = next;
                }
            }
            for (var instruction = method.instructions.getFirst(); instruction != null;) {
                var next = instruction.getNext();
                if (instruction instanceof org.objectweb.asm.tree.TypeInsnNode type
                        && type.getOpcode() == Opcodes.INSTANCEOF && type.desc.equals(missing)) {
                    var previous = type.getPrevious();
                    var branch = type.getNext();
                    while (branch != null && branch.getOpcode() < 0) branch = branch.getNext();
                    if (!(branch instanceof org.objectweb.asm.tree.JumpInsnNode jump) || jump.getOpcode() != Opcodes.IFEQ)
                        throw new IllegalStateException("Roxy: unsupported Oculus uniform branch layout");
                    var stop = jump.label;
                    for (var cursor = previous; cursor != stop;) {
                        var following = cursor.getNext();
                        method.instructions.remove(cursor);
                        cursor = following;
                    }
                    next = stop;
                } else if (instruction instanceof org.objectweb.asm.tree.FieldInsnNode field
                        && field.owner.equals("net/irisshaders/iris/gl/uniform/UniformType") && field.name.equals("VEC3I")) {
                    org.objectweb.asm.tree.TryCatchBlockNode match = null;
                    for (var block : method.tryCatchBlocks) {
                        for (org.objectweb.asm.tree.AbstractInsnNode cursor = block.start; cursor != null && cursor != block.end; cursor = cursor.getNext()) {
                            if (cursor == field) match = block;
                        }
                    }
                    if (match == null) throw new IllegalStateException("Roxy: unsupported Oculus uniform switch layout");
                    var stop = match.end;
                    for (var cursor = match.start.getNext(); cursor != stop;) {
                        var following = cursor.getNext();
                        method.instructions.remove(cursor);
                        cursor = following;
                    }
                    method.tryCatchBlocks.remove(match);
                    next = stop;
                }
                instruction = next;
            }
        }
        if (name.equals(VOXY_IRIS_PIPELINE_DATA)) {
            boolean foundUniformLayout = false;
            boolean foundUniformUpdater = false;
            for (var method : node.methods) {
                if (method.name.equals("createUniformLayoutStructAndUpdater")) {
                    foundUniformLayout = true;
                    int orderingSites = 0;
                    int sizeSites = 0;
                    int glslSites = 0;
                    for (var instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                        if (!(instruction instanceof org.objectweb.asm.tree.MethodInsnNode call)
                                || call.getOpcode() != Opcodes.INVOKESTATIC
                                || !call.owner.equals(VOXY_IRIS_PIPELINE_DATA)) continue;
                        if (call.name.equals("getUniformOrdering") && call.desc.equals("(Lnet/irisshaders/iris/gl/uniform/UniformType;)I")) {
                            var adjustment = new org.objectweb.asm.tree.InsnList();
                            adjustment.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 3));
                            adjustment.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD,
                                    VOXY_IRIS_PIPELINE_DATA + "$UniformWritingHolder", "name", "Ljava/lang/String;"));
                            adjustment.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 3));
                            adjustment.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD,
                                    VOXY_IRIS_PIPELINE_DATA + "$UniformWritingHolder", "type", "Lnet/irisshaders/iris/gl/uniform/UniformType;"));
                            adjustment.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxyhost/RoxyLegacyUniformBridge", "adjustCameraUniformOrdering",
                                    "(ILjava/lang/String;Ljava/lang/Object;)I", false));
                            method.instructions.insert(call, adjustment);
                            orderingSites++;
                        } else if (call.name.equals("getSizeAndAlignment")
                                && call.desc.equals("(Lnet/irisshaders/iris/gl/uniform/UniformType;)I")) {
                            var shift = call.getNext();
                            while (shift != null && shift.getOpcode() < 0) shift = shift.getNext();
                            if (shift == null || shift.getOpcode() != Opcodes.ICONST_5)
                                throw new IllegalStateException("Roxy: unsupported Voxy uniform size/alignment layout");
                            shift = shift.getNext();
                            while (shift != null && shift.getOpcode() < 0) shift = shift.getNext();
                            if (shift == null || shift.getOpcode() != Opcodes.ISHR)
                                throw new IllegalStateException("Roxy: unsupported Voxy uniform size/alignment shift");
                            var adjustment = new org.objectweb.asm.tree.InsnList();
                            adjustment.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 5));
                            adjustment.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD,
                                    VOXY_IRIS_PIPELINE_DATA + "$UniformWritingHolder", "name", "Ljava/lang/String;"));
                            adjustment.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 5));
                            adjustment.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD,
                                    VOXY_IRIS_PIPELINE_DATA + "$UniformWritingHolder", "type", "Lnet/irisshaders/iris/gl/uniform/UniformType;"));
                            adjustment.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxyhost/RoxyLegacyUniformBridge", "adjustCameraUniformWordCount",
                                    "(ILjava/lang/String;Ljava/lang/Object;)I", false));
                            method.instructions.insert(shift, adjustment);
                            sizeSites++;
                        } else if (call.name.equals("convertToGlslType")
                                && call.desc.equals("(Lnet/irisshaders/iris/gl/uniform/UniformType;)Ljava/lang/String;")) {
                            var adjustment = new org.objectweb.asm.tree.InsnList();
                            adjustment.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 7));
                            adjustment.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEINTERFACE,
                                    "it/unimi/dsi/fastutil/ints/Int2ObjectMap$Entry", "getValue", "()Ljava/lang/Object;", true));
                            adjustment.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST,
                                    VOXY_IRIS_PIPELINE_DATA + "$UniformWritingHolder"));
                            adjustment.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD,
                                    VOXY_IRIS_PIPELINE_DATA + "$UniformWritingHolder", "name", "Ljava/lang/String;"));
                            adjustment.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 7));
                            adjustment.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEINTERFACE,
                                    "it/unimi/dsi/fastutil/ints/Int2ObjectMap$Entry", "getValue", "()Ljava/lang/Object;", true));
                            adjustment.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST,
                                    VOXY_IRIS_PIPELINE_DATA + "$UniformWritingHolder"));
                            adjustment.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD,
                                    VOXY_IRIS_PIPELINE_DATA + "$UniformWritingHolder", "type", "Lnet/irisshaders/iris/gl/uniform/UniformType;"));
                            adjustment.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxyhost/RoxyLegacyUniformBridge", "adjustCameraUniformGlslType",
                                    "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/String;", false));
                            method.instructions.insert(call, adjustment);
                            glslSites++;
                        }
                    }
                    if (orderingSites != 1 || sizeSites < 1 || glslSites != 1)
                        throw new IllegalStateException("Roxy: unsupported Voxy camera uniform layout call sites");
                } else if (method.name.equals("lambda$createUniformLayoutStructAndUpdater$0")
                        && method.desc.equals("([Ljava/util/function/LongConsumer;J)V")) {
                    foundUniformUpdater = true;
                    var firstOpcode = method.instructions.getFirst();
                    while (firstOpcode != null && firstOpcode.getOpcode() < 0) firstOpcode = firstOpcode.getNext();
                    if (firstOpcode == null) throw new IllegalStateException("Roxy: empty Voxy uniform updater");
                    method.instructions.insertBefore(firstOpcode, new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC,
                            "net/rasanovum/roxyhost/RoxyLegacyUniformBridge", "beginCameraUniformUpdate", "()V", false));
                }
            }
            if (!foundUniformLayout || !foundUniformUpdater)
                throw new IllegalStateException("Roxy: unsupported Voxy camera uniform updater ABI");
        }
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchLegacyEmbeddium(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visitEnd() {
                if (reader.getClassName().equals(VOXY_IRIS_PIPELINE_DATA)) {
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC,
                            "roxy$flippedAfterPrepare",
                            "(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;)Lcom/google/common/collect/ImmutableSet;",
                            null, null);
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyOculusBridge",
                            "flippedAfterPrepare", "(Ljava/lang/Object;)Lcom/google/common/collect/ImmutableSet;", false);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(1, 1);
                    method.visitEnd();
                }
                super.visitEnd();
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String field, String desc) {
                        if (opcode == Opcodes.GETSTATIC && owner.equals("net/minecraft/class_7924")) {
                            String mapped = switch (field) {
                                case "field_41223" -> "DIMENSION_REGISTRY";
                                case "field_41236" -> "BIOME_REGISTRY";
                                case "field_41241" -> "DIMENSION_TYPE_REGISTRY";
                                case "field_41254" -> "BLOCK_REGISTRY";
                                default -> null;
                            };
                            if (mapped != null) {
                                super.visitFieldInsn(opcode, "net/minecraft/core/Registry", mapped, "Lnet/minecraft/resources/ResourceKey;");
                                return;
                            }
                        }
                        if (opcode == Opcodes.GETSTATIC && owner.equals("net/minecraft/class_7923") && field.equals("field_41175")) {
                            super.visitFieldInsn(opcode, "net/minecraft/core/Registry", "BLOCK", "Lnet/minecraft/core/DefaultedRegistry;");
                            return;
                        }
                        if (opcode == Opcodes.GETSTATIC && owner.equals("net/minecraft/class_3560$class_8530") && field.equals("field_44726")) {
                            super.visitFieldInsn(Opcodes.GETSTATIC, "java/lang/Boolean", "TRUE", "Ljava/lang/Boolean;");
                            return;
                        }
                        super.visitFieldInsn(opcode, owner, field, desc);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean isInterface) {
                        if (reader.getClassName().equals(VOXY_IRIS_PIPELINE_DATA) && name.equals("createUniformSet")
                                && opcode == Opcodes.INVOKESTATIC
                                && owner.equals("net/irisshaders/iris/uniforms/CommonUniforms")
                                && method.equals("addDynamicUniforms")) {
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            super.visitVarInsn(Opcodes.ALOAD, 4);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyUniformBridge",
                                    "registerRelativeEyePosition", "(Ljava/lang/Object;)V", false);
                            super.visitVarInsn(Opcodes.ALOAD, 4);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyUniformBridge",
                                    "registerCameraPositionUniforms", "(Ljava/lang/Object;)V", false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKEINTERFACE && owner.equals("net/irisshaders/iris/gl/uniform/UniformHolder")
                                && method.equals("uniformMatrix")
                                && desc.equals("(Lnet/irisshaders/iris/gl/uniform/UniformUpdateFrequency;Ljava/lang/String;Ljava/util/function/Supplier;)Lnet/irisshaders/iris/gl/uniform/UniformHolder;")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyUniformBridge",
                                    "matrixSupplier", "(Ljava/util/function/Supplier;)Ljava/util/function/Supplier;", false);
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            return;
                        }
                        if (owner.equals("com/mojang/blaze3d/vertex/PoseStack") && method.equals("method_46416") && desc.equals("(FFF)V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyMatrixBridge", "translate",
                                    "(Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V", false);
                            return;
                        }
                        if (owner.equals("com/mojang/blaze3d/vertex/PoseStack") && method.equals("mulPose")
                                && desc.equals("(Lorg/joml/Quaternionf;)V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyMatrixBridge", "rotate",
                                    "(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Quaternionf;)V", false);
                            return;
                        }
                        if (owner.equals("com/mojang/blaze3d/vertex/PoseStack$Pose") && method.equals("pose")
                                && desc.equals("()Lorg/joml/Matrix4f;")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyMatrixBridge", "pose",
                                    "(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;)Lorg/joml/Matrix4f;", false);
                            return;
                        }
                        if (owner.equals("net/minecraft/core/Registry") && method.equals("method_46747")
                                && desc.equals("(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/core/Holder$Reference;")) {
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "getHolderOrThrow",
                                    "(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/core/Holder;", false);
                            super.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/core/Holder$Reference");
                            return;
                        }
                        if (owner.equals(MINECRAFT) && method.equals("method_47599") && desc.equals("()I")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyClientBridge",
                                    "fps", "(Lnet/minecraft/client/Minecraft;)I", false);
                            return;
                        }
                        if (owner.equals("net/minecraft/class_7922") && method.equals("getId") && desc.equals("(Ljava/lang/Object;)I")) {
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/core/DefaultedRegistry", method, desc, false);
                            return;
                        }
                        if (owner.equals("net/minecraft/client/multiplayer/ClientPacketListener") && method.equals("method_45734")
                                && desc.equals("()Lnet/minecraft/client/multiplayer/ServerData;")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";", false);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MINECRAFT, "getCurrentServer", desc, false);
                            return;
                        }
                        if (reader.getClassName().equals("me/cortex/voxy/common/world/service/VoxelIngestService")
                                && owner.equals("net/minecraft/world/level/lighting/LayerLightEventListener")
                                && method.equals("getDataLayerData")
                                && desc.equals("(Lnet/minecraft/core/SectionPos;)Lnet/minecraft/world/level/chunk/DataLayer;")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyLightBridge", "snapshot",
                                    "(Lnet/minecraft/world/level/lighting/LayerLightEventListener;Lnet/minecraft/core/SectionPos;)Lnet/minecraft/world/level/chunk/DataLayer;", false);
                            return;
                        }
                        if (owner.equals("net/minecraft/world/level/lighting/LevelLightEngine") && method.equals("method_51560")
                                && desc.endsWith(")Lnet/minecraft/class_3560$class_8530;")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyLegacyLightBridge", "data",
                                    "(Lnet/minecraft/world/level/lighting/LevelLightEngine;Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/SectionPos;)Ljava/lang/Object;", false);
                            return;
                        }
                        if (owner.equals("net/irisshaders/iris/pipeline/IrisRenderingPipeline")
                                && method.equals("getFlippedAfterPrepare")
                                && desc.equals("()Lcom/google/common/collect/ImmutableSet;")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyOculusBridge",
                                    "flippedAfterPrepare", "(Ljava/lang/Object;)Lcom/google/common/collect/ImmutableSet;", false);
                            return;
                        }
                        if (owner.equals("net/irisshaders/iris/pipeline/IrisRenderingPipeline")
                                && method.equals("addGbufferOrShadowSamplers")
                                && desc.equals("(Lnet/irisshaders/iris/gl/sampler/SamplerHolder;Lnet/irisshaders/iris/gl/image/ImageHolder;Ljava/util/function/Supplier;ZZZZ)V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyOculusBridge",
                                    "addGbufferOrShadowSamplers", "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/util/function/Supplier;ZZZZ)V", false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKEINTERFACE && owner.equals("net/minecraft/core/Registry")) {
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, method, desc, false);
                            return;
                        }
                        if (owner.equals("net/irisshaders/iris/gl/buffer/ShaderStorageBufferHolder")
                                && method.equals("getBufferIndex") && desc.equals("(I)I")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/compat/RoxyIrisCompat",
                                    "bufferId", "(Ljava/lang/Object;I)I", false);
                            return;
                        }
                        if (owner.equals("net/caffeinemc/mods/sodium/client/render/chunk/ChunkRenderMatrices")
                                && (method.equals("projection") || method.equals("modelView"))
                                && desc.equals("()Lorg/joml/Matrix4fc;")) {
                            super.visitMethodInsn(opcode, owner, method, "()Lrepack/joml/Matrix4f;", isInterface);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyMatrixBridge",
                                    "convert", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                            super.visitTypeInsn(Opcodes.CHECKCAST, "org/joml/Matrix4f");
                            return;
                        }
                        if (owner.equals("net/caffeinemc/mods/sodium/client/render/chunk/compile/executor/ChunkBuilder")
                                && method.equals("getTotalThreadCount") && desc.equals("()I")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyEmbeddiumBridge",
                                    "threadCount", "(Ljava/lang/Object;)I", false);
                            return;
                        }
                        if (owner.equals("net/caffeinemc/mods/sodium/client/util/color/ColorSRGB")) {
                            super.visitMethodInsn(opcode, "net/rasanovum/roxy/bridge/RoxyEmbeddiumBridge", method, desc, false);
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchClientSessionStart(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/mixin/minecraft/MixinClientPacketListener")) return input;
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, 0);
        for (var method : node.methods) {
            if (!method.name.equals("voxy$init") || method.visibleAnnotations == null) continue;
            for (var annotation : method.visibleAnnotations) {
                if (!annotation.desc.equals(INJECT) || annotation.values == null) continue;
                for (int i = 0; i < annotation.values.size(); i += 2) {
                    if (!annotation.values.get(i).equals("at")) continue;
                    Object value = annotation.values.get(i + 1);
                    if (value instanceof java.util.List<?> list) {
                        for (Object element : list) {
                            if (element instanceof org.objectweb.asm.tree.AnnotationNode at) {
                                at.values = new java.util.ArrayList<>(java.util.List.of("value", "HEAD"));
                            }
                        }
                    } else if (value instanceof org.objectweb.asm.tree.AnnotationNode at) {
                        at.values = new java.util.ArrayList<>(java.util.List.of("value", "HEAD"));
                    }
                }
            }
        }
        ClassWriter writer = new ClassWriter(reader, 0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchStairModelAccess(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String field, String desc) {
                        if (opcode == Opcodes.GETFIELD && owner.equals("net/minecraft/world/level/block/StairBlock")
                                && field.equals("baseState") && desc.equals("Lnet/minecraft/world/level/block/state/BlockState;")) {
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "getModelState", "()" + desc, false);
                            return;
                        }
                        super.visitFieldInsn(opcode, owner, field, desc);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchEmbeddiumColorMixer(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean isInterface) {
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("net/caffeinemc/mods/sodium/api/util/ColorMixer")
                                && method.equals("mix") && desc.equals("(III)I")) {
                            super.visitMethodInsn(opcode, COLOR_COMPAT, method, desc, false);
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchChunkUnloadCallback(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/mixin/minecraft/MixinClientChunkCache")) return input;
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, ClassReader.SKIP_FRAMES);
        boolean found = false;
        for (var method : node.methods) {
            if (!method.name.equals("voxy$captureChunkBeforeUnload")) continue;
            if (!method.desc.equals("(Lnet/minecraft/world/level/ChunkPos;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V"))
                throw new IllegalStateException("Roxy: unsupported Voxy chunk unload callback descriptor " + method.desc);
            found = true;
            method.desc = "(IILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
            method.localVariables = null;
            method.parameters = null;
            method.visibleParameterAnnotations = null;
            method.invisibleParameterAnnotations = null;
            for (var instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                if (instruction instanceof org.objectweb.asm.tree.VarInsnNode variable && variable.var >= 2) variable.var++;
            }
            int converted = 0;
            for (var instruction = method.instructions.getFirst(); instruction != null;) {
                var next = instruction.getNext();
                if (instruction instanceof org.objectweb.asm.tree.VarInsnNode variable
                        && variable.getOpcode() == Opcodes.ALOAD && variable.var == 1) {
                    var after = nextReal(variable.getNext());
                    if (!(after instanceof org.objectweb.asm.tree.FieldInsnNode field)
                            || field.getOpcode() != Opcodes.GETFIELD
                            || !field.owner.equals("net/minecraft/world/level/ChunkPos")
                            || !field.desc.equals("I") || !(field.name.equals("x") || field.name.equals("z")))
                        throw new IllegalStateException("Roxy: unsupported Voxy chunk unload coordinate access");
                    method.instructions.set(variable, new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD,
                            field.name.equals("x") ? 1 : 2));
                    next = field.getNext();
                    method.instructions.remove(field);
                    converted++;
                }
                instruction = next;
            }
            if (converted != 2) throw new IllegalStateException("Roxy: unsupported Voxy chunk unload coordinate count " + converted);
        }
        if (!found) throw new IllegalStateException("Roxy: Voxy chunk unload callback is missing");
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchLegacyIrisConstructorCallbacks(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String programMixin = "me/cortex/voxy/client/mixin/iris/MixinProgramSet";
        if (!reader.getClassName().equals(programMixin) && !reader.getClassName().equals(VOXY_IRIS_PIPELINE_MIXIN)) return input;
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, 0);
        String program = "net/irisshaders/iris/shaderpack/programs/ProgramSet";
        String pipeline = "net/irisshaders/iris/pipeline/IrisRenderingPipeline";
        String printer = "net/irisshaders/iris/pipeline/transform/ShaderPrinter";
        String source = "net/irisshaders/iris/shaderpack/programs/ComputeSource";
        String stage = "net/irisshaders/iris/shaderpack/texture/TextureStage";
        String compute = "net/irisshaders/iris/gl/program/ComputeProgram";
        String callback = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
        for (var method : node.methods) {
            if (!method.name.equals("voxy$injectPatchMaker") && !method.name.equals("voxy$injectPatchDataStore")
                    && !method.name.equals("voxy$injectPipeline")) continue;
            if (method.visibleAnnotations == null || !method.visibleAnnotations.removeIf(a -> a.desc.equals(INJECT)))
                throw new IllegalStateException("Roxy: missing Voxy Iris constructor callback " + method.name);
            method.visibleAnnotations.add(new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/Unique;"));
        }
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visitEnd() {
                if (node.name.equals(programMixin)) {
                    String args = "Lnet/irisshaders/iris/shaderpack/include/AbsolutePackPath;Ljava/util/function/Function;"
                            + "Lnet/irisshaders/iris/shaderpack/properties/ShaderProperties;Lnet/irisshaders/iris/shaderpack/ShaderPack;";
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PRIVATE, "roxy$redirectLocateDirectives",
                            "(L" + program + ";" + args + ")V", null, null);
                    addIrisConstructorRedirect(method, "L" + program + ";locateDirectives()V");
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    for (int i = 2; i <= 5; i++) method.visitVarInsn(Opcodes.ALOAD, i);
                    method.visitInsn(Opcodes.ACONST_NULL);
                    method.visitMethodInsn(Opcodes.INVOKESPECIAL, node.name, "voxy$injectPatchMaker", "(" + args + callback + ")V", false);
                    method.visitVarInsn(Opcodes.ALOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, program, "locateDirectives", "()V", false);
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                } else {
                    String programArg = "L" + program + ";";
                    MethodVisitor reset = super.visitMethod(Opcodes.ACC_PRIVATE, "roxy$redirectShaderPrinterReset", "(" + programArg + ")V", null, null);
                    addIrisConstructorRedirect(reset, "L" + printer + ";resetPrintState()V");
                    reset.visitCode();
                    reset.visitMethodInsn(Opcodes.INVOKESTATIC, printer, "resetPrintState", "()V", false);
                    reset.visitVarInsn(Opcodes.ALOAD, 0);
                    reset.visitVarInsn(Opcodes.ALOAD, 1);
                    reset.visitInsn(Opcodes.ACONST_NULL);
                    reset.visitMethodInsn(Opcodes.INVOKESPECIAL, node.name, "voxy$injectPatchDataStore", "(" + programArg + callback + ")V", false);
                    reset.visitInsn(Opcodes.RETURN);
                    reset.visitMaxs(0, 0);
                    reset.visitEnd();
                    String targetDesc = "([L" + source + ";" + programArg + "L" + stage + ";)[L" + compute + ";";
                    MethodVisitor setup = super.visitMethod(Opcodes.ACC_PRIVATE, "roxy$redirectCreateSetupComputes",
                            "(L" + pipeline + ";[L" + source + ";" + programArg + "L" + stage + ";" + programArg + ")[L" + compute + ";", null, null);
                    addIrisConstructorRedirect(setup, "L" + pipeline + ";createSetupComputes" + targetDesc);
                    setup.visitCode();
                    setup.visitVarInsn(Opcodes.ALOAD, 0);
                    setup.visitVarInsn(Opcodes.ALOAD, 5);
                    setup.visitInsn(Opcodes.ACONST_NULL);
                    setup.visitMethodInsn(Opcodes.INVOKESPECIAL, node.name, "voxy$injectPipeline", "(" + programArg + callback + ")V", false);
                    for (int i = 1; i <= 4; i++) setup.visitVarInsn(Opcodes.ALOAD, i);
                    setup.visitMethodInsn(Opcodes.INVOKEVIRTUAL, pipeline, "createSetupComputes", targetDesc, false);
                    setup.visitInsn(Opcodes.ARETURN);
                    setup.visitMaxs(0, 0);
                    setup.visitEnd();
                }
                super.visitEnd();
            }
        });
        return writer.toByteArray();
    }

    private static void addIrisConstructorRedirect(MethodVisitor method, String target) {
        AnnotationVisitor redirect = method.visitAnnotation(REDIRECT, true);
        AnnotationVisitor methods = redirect.visitArray("method");
        methods.visit(null, "<init>");
        methods.visitEnd();
        AnnotationVisitor at = redirect.visitAnnotation("at", AT);
        at.visit("value", "INVOKE");
        at.visit("target", target);
        at.visitEnd();
        redirect.visitEnd();
    }

    private static byte[] patchThirdPartyCompat(byte[] input) {
        ClassReader reader = new ClassReader(input);
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, 0);
        if (node.name.equals(VOXY_WORLD_IMPORTER)) {
            for (var method : node.methods) {
                for (var instruction = method.instructions.getFirst(); instruction != null;) {
                    var next = instruction.getNext();
                    if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode builder
                            && builder.owner.equals("org/apache/commons/compress/archivers/zip/ZipFile")
                            && builder.name.equals("builder")) {
                        var file = nextReal(builder.getNext());
                        var setFile = nextReal(file == null ? null : file.getNext());
                        var cast = nextReal(setFile == null ? null : setFile.getNext());
                        var get = nextReal(cast == null ? null : cast.getNext());
                        if (!(file instanceof org.objectweb.asm.tree.VarInsnNode)
                                || !(setFile instanceof org.objectweb.asm.tree.MethodInsnNode setter) || !setter.name.equals("setFile")
                                || !(cast instanceof org.objectweb.asm.tree.TypeInsnNode type) || type.getOpcode() != Opcodes.CHECKCAST
                                || !(get instanceof org.objectweb.asm.tree.MethodInsnNode getter) || !getter.name.equals("get")) {
                            throw new IllegalStateException("Roxy: unsupported Voxy archive builder layout");
                        }
                        method.instructions.remove(builder);
                        method.instructions.remove(setFile);
                        method.instructions.remove(cast);
                        getter.setOpcode(Opcodes.INVOKESTATIC);
                        getter.owner = "net/rasanovum/roxyhost/RoxyArchiveBridge";
                        getter.name = "open";
                        getter.desc = "(Ljava/io/File;)Lorg/apache/commons/compress/archivers/zip/ZipFile;";
                        getter.itf = false;
                        next = file;
                    }
                    instruction = next;
                }
            }
        }
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        Remapper remapper = new Remapper() {
            @Override
            public String map(String name) {
                return name.equals("com/mojang/serialization/DataResult$Error")
                        ? "com/mojang/serialization/DataResult$PartialResult" : name;
            }
        };
        node.accept(new ClassVisitor(Opcodes.ASM9, new ClassRemapper(writer, remapper)) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals("com/google/gson/JsonObject")
                                && name.equals("asMap") && descriptor.equals("()Ljava/util/Map;")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyGsonBridge", "asMap",
                                    "(Lcom/google/gson/JsonObject;)Ljava/util/Map;", false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals("com/google/gson/JsonArray")
                                && name.equals("asList") && descriptor.equals("()Ljava/util/List;")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyGsonBridge", "asList",
                                    "(Lcom/google/gson/JsonArray;)Ljava/util/List;", false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKEINTERFACE && owner.equals("com/mojang/serialization/DataResult")) {
                            if ((name.equals("isError") || name.equals("hasResultOrPartial")) && descriptor.equals("()Z")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyDataResultBridge", name,
                                        "(Lcom/mojang/serialization/DataResult;)Z", false);
                                return;
                            }
                            if ((name.equals("getOrThrow") || name.equals("getPartialOrThrow"))
                                    && descriptor.equals("()Ljava/lang/Object;")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyDataResultBridge", name,
                                        "(Lcom/mojang/serialization/DataResult;)Ljava/lang/Object;", false);
                                return;
                            }
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, name, descriptor, false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/apache/commons/lang3/stream/Streams")
                                && name.equals("of") && descriptor.equals("([Ljava/lang/Object;)Ljava/util/stream/Stream;")) {
                            super.visitMethodInsn(opcode, "java/util/Arrays", "stream", descriptor, false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/lwjgl/system/windows/Kernel32")) {
                            if (name.equals("getLibrary") && descriptor.equals("()Lorg/lwjgl/system/SharedLibrary;")) {
                                super.visitMethodInsn(opcode, "net/rasanovum/roxyhost/RoxyLegacyNativeBridge", "kernel32", descriptor, false);
                                return;
                            }
                            if (name.equals("GetCurrentThread") && descriptor.equals("()J")) {
                                super.visitMethodInsn(opcode, "net/rasanovum/roxyhost/RoxyLegacyNativeBridge", "currentThread", descriptor, false);
                                return;
                            }
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/lwjgl/system/APIUtil")
                                && name.equals("apiGetFunctionAddressOptional")
                                && descriptor.equals("(Lorg/lwjgl/system/SharedLibrary;Ljava/lang/String;)J")) {
                            super.visitMethodInsn(opcode, "net/rasanovum/roxyhost/RoxyLegacyNativeBridge", "optionalAddress", descriptor, false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/lwjgl/system/JNI")
                                && name.equals("invokePPCI") && descriptor.equals("(JJSJ)I")) {
                            super.visitMethodInsn(opcode, owner, "invokePPI", descriptor, false);
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    }
                };
            }
        });
        return writer.toByteArray();
    }

    private static org.objectweb.asm.tree.AbstractInsnNode nextReal(org.objectweb.asm.tree.AbstractInsnNode node) {
        while (node != null && node.getOpcode() < 0) node = node.getNext();
        return node;
    }

    private static byte[] patchJava17Api(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        Remapper remapper = new Remapper() {
            @Override
            public String map(String name) {
                return name.equals("java/lang/MatchException") ? "java/lang/IllegalStateException" : name;
            }

            @Override
            public Object mapValue(Object value) {
                if (value instanceof org.objectweb.asm.Handle handle && handle.getTag() == Opcodes.H_INVOKESTATIC
                        && isJava17Shim(handle.getOwner(), handle.getName(), handle.getDesc())) {
                    return new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyJava17Bridge",
                            handle.getName(), handle.getDesc(), false);
                }
                return super.mapValue(value);
            }
        };
        reader.accept(new ClassVisitor(Opcodes.ASM9, new ClassRemapper(writer, remapper)) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean isInterface) {
                        if (opcode == Opcodes.INVOKESTATIC && isJava17Shim(owner, method, desc)) {
                            super.visitMethodInsn(opcode, "net/rasanovum/roxy/bridge/RoxyJava17Bridge", method, desc, false);
                            return;
                        }
                        if ((owner.equals("java/util/ArrayList") || owner.equals("java/util/List"))
                                && desc.equals("()Ljava/lang/Object;")
                                && (method.equals("getFirst") || method.equals("removeFirst")
                                || method.equals("getLast") || method.equals("removeLast"))) {
                            if (method.endsWith("First")) {
                                super.visitInsn(Opcodes.ICONST_0);
                            } else {
                                super.visitInsn(Opcodes.DUP);
                                super.visitMethodInsn(opcode, owner, "size", "()I", isInterface);
                                super.visitInsn(Opcodes.ICONST_1);
                                super.visitInsn(Opcodes.ISUB);
                            }
                            super.visitMethodInsn(opcode, owner, method.startsWith("get") ? "get" : "remove",
                                    "(I)Ljava/lang/Object;", isInterface);
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static boolean isJava17Shim(String owner, String method, String desc) {
        return owner.equals("java/lang/Integer") && (method.equals("compress") || method.equals("expand")) && desc.equals("(II)I")
                || owner.equals("java/lang/Long") && method.equals("expand") && desc.equals("(JJ)J")
                || owner.equals("java/lang/Math") && method.equals("clamp") && (desc.equals("(FFF)F") || desc.equals("(JII)I"));
    }
    private static byte[] relocateEmbeddium(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        Remapper remapper = new Remapper() {
            @Override
            public String map(String name) {
                if (name.startsWith("net/irisshaders/iris/") && !name.startsWith("net/irisshaders/iris/api/")) {
                    return switch (name) {
                        case "net/irisshaders/iris/pipeline/IrisRenderingPipeline" -> "net/coderbot/iris/pipeline/newshader/NewWorldRenderingPipeline";
                        case "net/irisshaders/iris/gl/state/FogMode" -> "net/coderbot/iris/pipeline/newshader/FogMode";
                        case "net/irisshaders/iris/shaderpack/materialmap/WorldRenderingSettings" -> "net/coderbot/iris/block_rendering/BlockRenderingSettings";
                        case "net/irisshaders/iris/helpers/StringPair" -> "net/coderbot/iris/shaderpack/StringPair";
                        case "net/irisshaders/iris/pipeline/transform/ShaderPrinter" -> "net/coderbot/iris/pipeline/ShaderPrinter";
                        case "net/irisshaders/iris/shaderpack/programs/ProgramSet" -> "net/coderbot/iris/shaderpack/ProgramSet";
                        case "net/irisshaders/iris/shaderpack/programs/ComputeSource" -> "net/coderbot/iris/shaderpack/ComputeSource";
                        case "net/irisshaders/iris/shaderpack/properties/PackDirectives" -> "net/coderbot/iris/shaderpack/PackDirectives";
                        case "net/irisshaders/iris/shaderpack/properties/ShaderProperties" -> "net/coderbot/iris/shaderpack/ShaderProperties";
                        case "net/irisshaders/iris/shadows/ShadowRenderer" -> "net/coderbot/iris/pipeline/ShadowRenderer";
                        default -> name.replace("net/irisshaders/iris/targets/", "net/coderbot/iris/rendertarget/")
                                .replace("net/irisshaders/iris/", "net/coderbot/iris/");
                    };
                }
                return switch (name) {
                    case "net/caffeinemc/mods/sodium/client/render/chunk/DefaultChunkRenderer" -> "me/jellysquid/mods/sodium/client/render/chunk/RegionChunkRenderer";
                    case "net/caffeinemc/mods/sodium/client/render/chunk/compile/executor/ChunkBuilder" -> "me/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuilder";
                    case "net/caffeinemc/mods/sodium/client/render/chunk/vertex/format/ChunkVertexType" -> "me/jellysquid/mods/sodium/client/model/vertex/type/ChunkVertexType";
                    case "net/caffeinemc/mods/sodium/client/render/chunk/lists/ChunkRenderListIterable" -> "me/jellysquid/mods/sodium/client/render/chunk/ChunkRenderList";
                    case "net/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass", "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses" -> "me/jellysquid/mods/sodium/client/render/chunk/passes/BlockRenderPass";
                    case "net/caffeinemc/mods/sodium/client/render/viewport/CameraTransform" -> "me/jellysquid/mods/sodium/client/render/chunk/ChunkCameraContext";
                    default -> name.replace("net/caffeinemc/mods/sodium/client/", "me/jellysquid/mods/sodium/client/");
                };
            }

            @Override
            public Object mapValue(Object value) {
                if (value instanceof org.objectweb.asm.Handle handle
                        && handle.getTag() == Opcodes.H_INVOKEVIRTUAL
                        && handle.getOwner().equals("net/irisshaders/iris/pipeline/IrisRenderingPipeline")
                        && handle.getName().equals("getFlippedAfterPrepare")
                        && handle.getDesc().equals("()Lcom/google/common/collect/ImmutableSet;")) {
                    return new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC,
                            VOXY_IRIS_PIPELINE_DATA, "roxy$flippedAfterPrepare",
                            mapMethodDesc("(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;)Lcom/google/common/collect/ImmutableSet;"), false);
                }
                if (value instanceof String text) {
                    return text.replace("net/irisshaders/iris/pipeline/IrisRenderingPipeline", "net/coderbot/iris/pipeline/newshader/NewWorldRenderingPipeline")
                            .replace("net/irisshaders/iris/pipeline/transform/ShaderPrinter", "net/coderbot/iris/pipeline/ShaderPrinter")
                            .replace("net/irisshaders/iris/shaderpack/programs/ProgramSet", "net/coderbot/iris/shaderpack/ProgramSet")
                            .replace("net/irisshaders/iris/shaderpack/programs/ComputeSource", "net/coderbot/iris/shaderpack/ComputeSource")
                            .replace("net/irisshaders/iris/shaderpack/", "net/coderbot/iris/shaderpack/")
                            .replace("net/irisshaders/iris/targets/", "net/coderbot/iris/rendertarget/")
                            .replace("net/irisshaders/iris/gl/", "net/coderbot/iris/gl/")
                            .replace("net/irisshaders/iris/pipeline/", "net/coderbot/iris/pipeline/")
                            .replace("net.irisshaders.iris.pipeline.IrisRenderingPipeline", "net.coderbot.iris.pipeline.newshader.NewWorldRenderingPipeline")
                            .replace("net/caffeinemc/mods/sodium/client/render/chunk/DefaultChunkRenderer", "me/jellysquid/mods/sodium/client/render/chunk/RegionChunkRenderer")
                            .replace("net/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass", "me/jellysquid/mods/sodium/client/render/chunk/passes/BlockRenderPass")
                            .replace("net/caffeinemc/mods/sodium/client/", "me/jellysquid/mods/sodium/client/")
                            .replace("net.caffeinemc.mods.sodium.client.", "me.jellysquid.mods.sodium.client.");
                }
                return super.mapValue(value);
            }
        };
        reader.accept(new ClassRemapper(writer, remapper), 0);
        return writer.toByteArray();
    }

    private static byte[] relocateFabricLoaderApi(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassRemapper(writer, new Remapper() {
            @Override public String map(String name) {
                String prefix = "net/fabricmc/loader/api/";
                return name.startsWith(prefix) ? "net/rasanovum/roxyfabric/loader/api/" + name.substring(prefix.length()) : name;
            }
        }), 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyJomlMemoryAccess(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String className = reader.getClassName();
        if (!className.startsWith("me/cortex/voxy/")) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        boolean[] changed = {false};
        reader.accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String descriptor,
                                                                 String signature, String[] exceptions) {
                org.objectweb.asm.MethodVisitor delegate = super.visitMethod(access, name, descriptor,
                        signature, exceptions);
                return new org.objectweb.asm.MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName,
                                                String methodDescriptor, boolean isInterface) {
                        String resultType = switch (owner) {
                            case "org/joml/Matrix4f" -> "org/joml/Matrix4fc";
                            case "org/joml/Vector4f" -> "org/joml/Vector4fc";
                            case "org/joml/Vector3f" -> "org/joml/Vector3fc";
                            case "org/joml/Vector3i" -> "org/joml/Vector3ic";
                            case "org/joml/Vector2f" -> "org/joml/Vector2fc";
                            case "org/joml/Vector2i" -> "org/joml/Vector2ic";
                            default -> null;
                        };
                        boolean write = methodName.equals("getToAddress");
                        boolean read = methodName.equals("setFromAddress")
                                && (owner.equals("org/joml/Vector4f") || owner.equals("org/joml/Vector3f"));
                        if ((!write && !read) || resultType == null) {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            return;
                        }
                        String expectedReturn = read ? owner : resultType;
                        if (opcode != Opcodes.INVOKEVIRTUAL || isInterface
                                || !methodDescriptor.equals("(J)L" + expectedReturn + ";")) {
                            throw new IllegalStateException("Unsupported Voxy JOML memory call in " + className
                                    + ": " + opcode + " " + owner + "." + methodName + methodDescriptor);
                        }
                        changed[0] = true;
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "net/rasanovum/roxy/loader/RoxyJomlMemory",
                                write ? "writeToAddress" : "readFromAddress",
                                "(L" + owner + ";J)L" + expectedReturn + ";", false);
                    }
                };
            }
        }, 0);
        return changed[0] ? writer.toByteArray() : input;
    }

    private static byte[] patchMacOSGraphicsGuard(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/VoxyClient")) return input;
        var node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        var method = node.methods.stream()
                .filter(m -> m.name.equals("initVoxyClient") && m.desc.equals("()V"))
                .findFirst().orElseThrow(() -> new IllegalStateException("Unsupported Voxy client initialization"));
        for (var instruction : method.instructions.toArray()) {
            if (instruction.getOpcode() == Opcodes.RETURN) {
                method.instructions.insertBefore(instruction, new org.objectweb.asm.tree.MethodInsnNode(
                        Opcodes.INVOKESTATIC, "net/rasanovum/roxy/loader/RoxyMacOSGraphics",
                        "onVoxyInitialized", "()V", false));
            }
        }
        var continuation = new org.objectweb.asm.tree.LabelNode();
        var guard = new org.objectweb.asm.tree.InsnList();
        guard.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC,
                "net/rasanovum/roxy/loader/RoxyMacOSGraphics", "canInitializeVoxy", "()Z", false));
        guard.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFNE, continuation));
        guard.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        guard.add(continuation);
        guard.add(new org.objectweb.asm.tree.FrameNode(Opcodes.F_NEW, 0, null, 0, null));
        method.instructions.insert(guard);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyIrisDepthOutput(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_IRIS_RENDER_PIPELINE)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("finish") || !descriptor.equals("(L" + VOXY_VIEWPORT + ";III)V")) return delegate;

                delegate.visitCode();
                Label disableStencil = new Label();
                Label dimensionsMatch = new Label();
                Label renderDepth = new Label();
                Label depthRendered = new Label();
                Label done = new Label();

                delegate.visitVarInsn(Opcodes.ALOAD, 0);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_IRIS_RENDER_PIPELINE, "data", "L" + VOXY_IRIS_PIPELINE_DATA + ";");
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_IRIS_PIPELINE_DATA, "renderToVanillaDepth", "Z");
                delegate.visitJumpInsn(Opcodes.IFEQ, disableStencil);

                delegate.visitVarInsn(Opcodes.ILOAD, 3);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "width", "I");
                delegate.visitJumpInsn(Opcodes.IF_ICMPNE, dimensionsMatch);
                delegate.visitVarInsn(Opcodes.ILOAD, 4);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "height", "I");
                delegate.visitJumpInsn(Opcodes.IF_ICMPEQ, renderDepth);

                delegate.visitLabel(dimensionsMatch);
                delegate.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                delegate.visitVarInsn(Opcodes.ALOAD, 0);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_IRIS_RENDER_PIPELINE, "data", "L" + VOXY_IRIS_PIPELINE_DATA + ";");
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_IRIS_PIPELINE_DATA, "useViewportDims", "Z");
                delegate.visitJumpInsn(Opcodes.IFEQ, disableStencil);
                delegate.visitInsn(Opcodes.ICONST_0);
                delegate.visitInsn(Opcodes.ICONST_0);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "width", "I");
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "height", "I");
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL45C", "glViewport", "(IIII)V", false);

                delegate.visitLabel(renderDepth);
                delegate.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                delegate.visitInsn(Opcodes.ICONST_0);
                delegate.visitInsn(Opcodes.ICONST_0);
                delegate.visitInsn(Opcodes.ICONST_0);
                delegate.visitInsn(Opcodes.ICONST_0);
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL45C", "glColorMask", "(ZZZZ)V", false);
                delegate.visitVarInsn(Opcodes.ALOAD, 0);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_IRIS_RENDER_PIPELINE, "depthBlit", "Lme/cortex/voxy/client/core/rendering/post/FullscreenBlit;");
                delegate.visitVarInsn(Opcodes.ALOAD, 0);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_IRIS_RENDER_PIPELINE, "fbTranslucent", "Lme/cortex/voxy/client/core/rendering/util/DepthFramebuffer;");
                delegate.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "me/cortex/voxy/client/core/rendering/util/DepthFramebuffer", "getDepthTex", "()Lme/cortex/voxy/client/core/gl/GlTexture;", false);
                delegate.visitFieldInsn(Opcodes.GETFIELD, "me/cortex/voxy/client/core/gl/GlTexture", "id", "I");
                delegate.visitVarInsn(Opcodes.ILOAD, 2);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitTypeInsn(Opcodes.NEW, "org/joml/Matrix4f");
                delegate.visitInsn(Opcodes.DUP);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "vanillaProjection", "Lorg/joml/Matrix4f;");
                delegate.visitMethodInsn(Opcodes.INVOKESPECIAL, "org/joml/Matrix4f", "<init>", "(Lorg/joml/Matrix4fc;)V", false);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "modelView", "Lorg/joml/Matrix4f;");
                delegate.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "org/joml/Matrix4f", "mul", "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", false);
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/core/AbstractRenderPipeline", "transformBlitDepth", "(Lme/cortex/voxy/client/core/rendering/post/FullscreenBlit;IIL" + VOXY_VIEWPORT + ";Lorg/joml/Matrix4f;)V", false);

                delegate.visitVarInsn(Opcodes.ILOAD, 3);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "width", "I");
                delegate.visitJumpInsn(Opcodes.IF_ICMPNE, depthRendered);
                delegate.visitVarInsn(Opcodes.ILOAD, 4);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "height", "I");
                delegate.visitJumpInsn(Opcodes.IF_ICMPEQ, done);
                delegate.visitLabel(depthRendered);
                delegate.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                delegate.visitInsn(Opcodes.ICONST_0);
                delegate.visitInsn(Opcodes.ICONST_0);
                delegate.visitVarInsn(Opcodes.ILOAD, 3);
                delegate.visitVarInsn(Opcodes.ILOAD, 4);
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL45C", "glViewport", "(IIII)V", false);
                delegate.visitJumpInsn(Opcodes.GOTO, done);

                delegate.visitLabel(disableStencil);
                delegate.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                delegate.visitIntInsn(Opcodes.SIPUSH, 2960);
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL45C", "glDisable", "(I)V", false);
                delegate.visitIntInsn(Opcodes.SIPUSH, 2929);
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL45C", "glDisable", "(I)V", false);

                delegate.visitLabel(done);
                delegate.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                delegate.visitVarInsn(Opcodes.ALOAD, 0);
                delegate.visitVarInsn(Opcodes.ALOAD, 1);
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/compat/RoxyLodEntityOcclusion", "capture",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V", false);
                delegate.visitInsn(Opcodes.ICONST_1);
                delegate.visitInsn(Opcodes.ICONST_1);
                delegate.visitInsn(Opcodes.ICONST_1);
                delegate.visitInsn(Opcodes.ICONST_1);
                delegate.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL45C", "glColorMask", "(ZZZZ)V", false);
                delegate.visitInsn(Opcodes.RETURN);
                delegate.visitMaxs(7, 5);
                delegate.visitEnd();
                return null;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyMissingStates(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/common/world/other/Mapper")) return input;
        var node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        var method = node.methods.stream().filter(m -> m.name.equals("loadFromStorage") && m.desc.equals("()V"))
                .findFirst().orElseThrow(() -> new IllegalStateException("Unsupported Voxy mapping loader"));
        org.objectweb.asm.tree.AbstractInsnNode start = null;
        for (var instruction : method.instructions) {
            if (instruction instanceof org.objectweb.asm.tree.TypeInsnNode type && type.getOpcode() == Opcodes.NEW && type.desc.equals("java/util/Random")) {
                if (start != null) throw new IllegalStateException("Ambiguous Voxy missing-state recovery");
                start = instruction;
            }
        }
        if (start == null) throw new IllegalStateException("Unsupported Voxy missing-state recovery");
        org.objectweb.asm.tree.LabelNode end = null;
        int missingLocal = -1;
        for (var instruction = start.getPrevious(); instruction != null; instruction = instruction.getPrevious()) {
            if (instruction instanceof org.objectweb.asm.tree.JumpInsnNode jump) {
                if (jump.getOpcode() != Opcodes.IFNE || !(jump.getPrevious() instanceof org.objectweb.asm.tree.MethodInsnNode call)
                        || !call.owner.equals("java/util/List") || !call.name.equals("isEmpty"))
                    throw new IllegalStateException("Unsupported Voxy missing-state branch");
                end = jump.label;
                if (!(call.getPrevious() instanceof org.objectweb.asm.tree.VarInsnNode local) || local.getOpcode() != Opcodes.ALOAD)
                    throw new IllegalStateException("Unsupported Voxy missing-state list");
                missingLocal = local.var;
                break;
            }
        }
        if (end == null || method.instructions.indexOf(end) <= method.instructions.indexOf(start))
            throw new IllegalStateException("Unsupported Voxy missing-state branch target");
        var continuation = end.getNext();
        while (continuation != null && continuation.getOpcode() < 0) continuation = continuation.getNext();
        if (!(continuation instanceof org.objectweb.asm.tree.VarInsnNode entries) || entries.getOpcode() != Opcodes.ALOAD
                || !(entries.getNext() instanceof org.objectweb.asm.tree.MethodInsnNode stream)
                || !stream.owner.equals("java/util/List") || !stream.name.equals("stream"))
            throw new IllegalStateException("Unsupported Voxy indexed-state list");
        var replacement = new org.objectweb.asm.tree.InsnList();
        replacement.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, missingLocal));
        replacement.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, entries.var));
        replacement.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC,
                "net/rasanovum/roxy/bridge/RoxyMissingStateBridge", "retainMissingIds", "(Ljava/util/List;Ljava/util/List;)V", false));
        method.instructions.insertBefore(start, replacement);
        while (start != end) {
            var next = start.getNext();
            method.instructions.remove(start);
            start = next;
        }
        method.localVariables = null;
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyTextureTintUpload(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_MODEL_FACTORY)) return input;
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] matches = {0};
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("processTextureBakeResult")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("me/cortex/voxy/client/core/model/MipGen") && called.equals("putTextures")) {
                            super.visitVarInsn(Opcodes.ALOAD, 6);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyTextureTintBridge", "putTextures",
                                    "(Z[Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V", false);
                            matches[0]++;
                        } else super.visitMethodInsn(opcode, owner, called, desc, itf);
                    }
                };
            }
        }, 0);
        if (matches[0] != 1) throw new IllegalStateException("Unsupported Voxy texture upload");
        return writer.toByteArray();
    }

    private static byte[] patchVoxyNormalFog(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/core/NormalRenderPipeline")) return input;
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] matches = new int[4];
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("<init>")) return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override public void visitFieldInsn(int opcode, String owner, String field, String desc) {
                        super.visitFieldInsn(opcode, owner, field, desc);
                        if (opcode == Opcodes.GETFIELD && owner.equals(VOXY_CONFIG) && field.equals("useEnvironmentalFog") && desc.equals("Z")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitInsn(Opcodes.ICONST_1);
                            matches[0]++;
                        }
                    }
                };
                if (!name.equals("finish")
                        || !descriptor.equals("(Lme/cortex/voxy/client/core/rendering/Viewport;III)V")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
                        if (owner.equals(SODIUM_FOG_PARAMETERS) && called.equals("environmentalEnd") && matches[1] == 0) {
                            called = "cullingEnd";
                            matches[1]++;
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/lwjgl/opengl/GL33C") && called.equals("glUniform4f")
                                && desc.equals("(IFFFF)V")) {
                            if (matches[2] == 0) {
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "opacityLimit", "(F)F", false);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "shaderMode", "(F)F", false);
                            }
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "glUniform4f", "(IFFFF)V", false);
                            matches[2]++;
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, called, desc, itf);
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("me/cortex/voxy/client/core/rendering/post/FullscreenBlit")
                                && called.equals("bind") && desc.equals("()V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "uploadTerrainFogBlit", "()V", false);
                            matches[3]++;
                        }
                    }
                };
            }
        }, 0);
        if (matches[0] != 1 || matches[1] != 1 || matches[2] != 4 || matches[3] != 1)
            throw new IllegalStateException("Unsupported Voxy normal fog pipeline");
        return writer.toByteArray();
    }

    private static byte[] patchVoxyTerrainFogUpload(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_MDIC_SECTION_RENDERER)) return input;
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] matches = new int[1];
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    private boolean translucentShader;

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String field, String desc) {
                        translucentShader = opcode == Opcodes.GETFIELD && owner.equals(VOXY_MDIC_SECTION_RENDERER)
                                && field.equals("translucentTerrainShader");
                        super.visitFieldInsn(opcode, owner, field, desc);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
                        super.visitMethodInsn(opcode, owner, called, desc, itf);
                        if (translucentShader && called.equals("bind") && desc.equals("()V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "uploadTerrainFog", "()V", false);
                            matches[0]++;
                        }
                        translucentShader = false;
                    }
                };
            }
        }, 0);
        if (matches[0] != 1) throw new IllegalStateException("Unsupported Voxy translucent terrain shader binding");
        return writer.toByteArray();
    }

    private static byte[] patchVoxySsaoFogUpload(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/core/SSAO")) return input;
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] matches = new int[1];
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("computeSSAO")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    private boolean ssaoShader;

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String field, String desc) {
                        ssaoShader = opcode == Opcodes.GETFIELD && field.equals("ssaoCompute");
                        super.visitFieldInsn(opcode, owner, field, desc);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
                        super.visitMethodInsn(opcode, owner, called, desc, itf);
                        if (ssaoShader && called.equals("bind") && desc.equals("()V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "uploadTerrainFog", "()V", false);
                            matches[0]++;
                        }
                        ssaoShader = false;
                    }
                };
            }
        }, 0);
        if (matches[0] != 1) throw new IllegalStateException("Unsupported Voxy SSAO fog binding");
        return writer.toByteArray();
    }

    private static byte[] patchVoxyNormalFogSetup(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/core/NormalRenderPipeline")) return input;
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] matches = new int[1];
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("setup") || !descriptor.equals("(L" + VOXY_VIEWPORT + ";III)I")) return method;
                matches[0]++;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "prepareTerrainFog", "(Ljava/lang/Object;)V", false);
                    }
                };
            }
        }, 0);
        if (matches[0] != 1) throw new IllegalStateException("Unsupported Voxy normal fog setup");
        return writer.toByteArray();
    }

    private static byte[] patchVoxyConfigDefaults(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_CONFIG)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("<init>") || !descriptor.equals("()V")) return delegate;
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                        if (opcode == Opcodes.PUTFIELD
                                && owner.equals(VOXY_CONFIG)
                                && name.equals("useEnvironmentalFog")
                                && descriptor.equals("Z")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitInsn(Opcodes.ICONST_0);
                        }
                        super.visitFieldInsn(opcode, owner, name, descriptor);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyIntegratedServerWorldPath(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_CLIENT_INSTANCE)
                && !reader.getClassName().equals(VOXY_COMMANDS)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("net/minecraft/client/server/IntegratedServer")
                                && name.equals("a")
                                && descriptor.equals("(Lnet/minecraft/world/level/storage/LevelResource;)Ljava/nio/file/Path;")) {
                            name = "getWorldPath";
                        }
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyGsonCompatibility(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_IRIS_SHADER_PATCH)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    private boolean skippedLenientStrictness;

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                        if (opcode == Opcodes.GETSTATIC
                                && owner.equals(GSON_STRICTNESS)
                                && name.equals("LENIENT")
                                && descriptor.equals("L" + GSON_STRICTNESS + ";")) {
                            skippedLenientStrictness = true;
                            return;
                        }
                        super.visitFieldInsn(opcode, owner, name, descriptor);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (skippedLenientStrictness
                                && opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(GSON_BUILDER)
                                && name.equals("setStrictness")
                                && descriptor.equals(
                                "(L" + GSON_STRICTNESS + ";)L" + GSON_BUILDER + ";")) {
                            skippedLenientStrictness = false;
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    GSON_BUILDER,
                                    "setLenient",
                                    "()L" + GSON_BUILDER + ";",
                                    false
                            );
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyFogParameters(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassRemapper(writer, new Remapper() {
            @Override
            public String map(String internalName) {
                if (internalName.equals(SODIUM_FOG_PARAMETERS_NEW)) {
                    return SODIUM_FOG_PARAMETERS;
                }
                return internalName;
            }
        }), 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyChunkSectionLayer(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassRemapper(writer, new Remapper() {
            @Override
            public String map(String internalName) {
                if (internalName.equals(CHUNK_SECTION_LAYER_NEW)) {
                    return RENDER_TYPE;
                }
                return internalName;
            }
        }), 0);
        return writer.toByteArray();
    }

    private static byte[] patchMinecraftVersionBridges(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                        if (opcode == Opcodes.GETFIELD
                                && owner.equals(TEXTURE_ATLAS)
                                && descriptor.equals("I")
                                && (name.equals("field_64244") || name.equals("maxSupportedTextureSize"))) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    TEXTURE_ATLAS_COMPAT,
                                    "getMaxSupportedTextureSize",
                                    "(Ljava/lang/Object;)I",
                                    false
                            );
                        } else if (opcode == Opcodes.GETSTATIC
                                && owner.equals(RENDER_TYPE)
                                && descriptor.equals("L" + RENDER_TYPE + ";")) {
                            String method = switch (name) {
                                case "field_60923", "SOLID" -> "solid";
                                case "field_60925", "CUTOUT" -> "cutout";
                                case "field_60926", "TRANSLUCENT" -> "translucent";
                                case "field_60927", "TRIPWIRE" -> "tripwire";
                                case "CUTOUT_MIPPED" -> "cutoutMipped";
                                default -> null;
                            };
                            if (method == null) super.visitFieldInsn(opcode, owner, name, descriptor);
                            else super.visitMethodInsn(Opcodes.INVOKESTATIC, owner, method, "()" + descriptor, false);
                        } else {
                            super.visitFieldInsn(opcode, owner, name, descriptor);
                        }
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (owner.equals("me/cortex/voxy/client/DebugEntries") && name.equals("init")
                                && descriptor.equals("()V") && opcode == Opcodes.INVOKESTATIC) {
                            return;
                        } else if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals(MINECRAFT)
                                && name.equals("method_61966")
                                && descriptor.equals("()Lnet/minecraft/class_9779;")) {
                            super.visitMethodInsn(opcode, owner, "getFrameTime", "()F", false);
                        } else if (opcode == Opcodes.INVOKEINTERFACE && owner.equals("net/minecraft/class_9779")
                                && name.equals("method_60637") && descriptor.equals("(Z)F")) {
                            super.visitInsn(Opcodes.POP);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals("net/minecraft/client/multiplayer/ServerData")
                                && name.equals("method_52811") && descriptor.equals("()Z")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";", false);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MINECRAFT, "isConnectedToRealms", "()Z", false);
                        } else if (opcode == Opcodes.INVOKESTATIC && owner.equals(RESOURCE_LOCATION)
                                && name.equals("method_60654") && descriptor.equals("(Ljava/lang/String;)L" + RESOURCE_LOCATION + ";")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyResourceBridge",
                                    "parse", "(Ljava/lang/String;)Ljava/lang/Object;", false);
                            super.visitTypeInsn(Opcodes.CHECKCAST, RESOURCE_LOCATION);
                        } else if (opcode == Opcodes.INVOKESTATIC && owner.equals(RESOURCE_LOCATION)
                                && name.equals("method_60655") && descriptor.equals("(Ljava/lang/String;Ljava/lang/String;)L" + RESOURCE_LOCATION + ";")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyResourceBridge",
                                    "create", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;", false);
                            super.visitTypeInsn(Opcodes.CHECKCAST, RESOURCE_LOCATION);
                        } else if (opcode == Opcodes.INVOKESTATIC && owner.equals("net/minecraft/nbt/NbtAccounter")
                                && name.equals("method_53898") && descriptor.equals("()Lnet/minecraft/nbt/NbtAccounter;")) {
                            super.visitFieldInsn(Opcodes.GETSTATIC, owner, "UNLIMITED", "Lnet/minecraft/nbt/NbtAccounter;");
                        } else if (opcode == Opcodes.INVOKESTATIC && owner.equals("net/minecraft/nbt/NbtIo")
                                && name.equals("readCompressed")
                                && descriptor.equals("(Ljava/io/InputStream;Lnet/minecraft/nbt/NbtAccounter;)Lnet/minecraft/nbt/CompoundTag;")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitMethodInsn(opcode, owner, name, "(Ljava/io/InputStream;)Lnet/minecraft/nbt/CompoundTag;", false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals("com/mojang/blaze3d/vertex/PoseStack")
                                && name.equals("mulPoseMatrix") && descriptor.equals("(Lorg/joml/Matrix4fc;)V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyMatrixBridge",
                                    "toMinecraft", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                            super.visitTypeInsn(Opcodes.CHECKCAST, "com/mojang/math/Matrix4f");
                            super.visitMethodInsn(opcode, owner, name, "(Lcom/mojang/math/Matrix4f;)V", false);
                        } else if (owner.equals(GL_STATE_MANAGER_NEW)) {
                            super.visitMethodInsn(opcode, GL_STATE_MANAGER_1_21_1, name, descriptor, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(MINECRAFT)
                                && name.equals("method_61966")
                                && descriptor.equals("()Lnet/minecraft/client/DeltaTracker;")) {
                            super.visitMethodInsn(opcode, owner, "getTimer", descriptor, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(GAME_RENDERER)
                                && name.equals("getFov")
                                && descriptor.equals("(Lnet/minecraft/client/Camera;FZ)F")) {
                            super.visitMethodInsn(opcode, owner, "roxy$getFov", descriptor, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(GAME_RENDERER)
                                && name.equals("getProjectionMatrix")
                                && descriptor.equals("(F)Lorg/joml/Matrix4f;")) {
                            super.visitMethodInsn(opcode, owner, "roxy$getProjectionMatrix", descriptor, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(DIRECTION)
                                && name.equals("method_62675")
                                && descriptor.equals("()Lnet/minecraft/core/Vec3i;")) {
                            super.visitMethodInsn(opcode, owner, "getNormal", descriptor, false);
                        } else if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals(COLOR_HELPER_NEW)
                                && name.equals("method_75599")
                                && descriptor.equals("(F)I")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COLOR_COMPAT,
                                    "linearToSrgbChannel",
                                    "(F)I",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals(ITEM_BLOCK_RENDER_TYPES)
                                && descriptor.equals(
                                "(Lnet/minecraft/world/level/material/FluidState;)L" + RENDER_TYPE + ";")) {
                            super.visitMethodInsn(opcode, owner, "getRenderLayer", descriptor, false);
                        } else if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals(ITEM_BLOCK_RENDER_TYPES)
                                && descriptor.equals("(L" + BLOCK_STATE + ";)L" + RENDER_TYPE + ";")) {
                            super.visitInsn(Opcodes.DUP);
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    RENDER_TYPE_COMPAT,
                                    "getChunkRenderType",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                                    false
                            );
                            super.visitTypeInsn(Opcodes.CHECKCAST, RENDER_TYPE);
                        } else if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals("net/minecraft/core/Registry")
                                && name.equals("get")
                                && descriptor.equals(
                                "(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;")) {
                            super.visitInsn(Opcodes.DUP2);
                            super.visitInsn(Opcodes.POP);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, owner, "key", "()Lnet/minecraft/resources/ResourceKey;", true);
                            super.visitInsn(Opcodes.SWAP);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/resources/ResourceKey", "create", "(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceKey;", false);
                            super.visitMethodInsn(opcode, owner, "getHolder", "(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;", true);
                        } else if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals("net/minecraft/core/Registry")
                                && name.equals("getOrThrow")
                                && descriptor.equals(
                                "(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/core/Holder$Reference;")) {
                            super.visitMethodInsn(opcode, owner, "getHolderOrThrow", descriptor, true);
                        } else if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals("net/minecraft/WorldVersion")
                                && (name.equals("comp_4026") || name.equals("dataVersion"))
                                && descriptor.equals("()Lnet/minecraft/world/level/storage/DataVersion;")) {
                            super.visitMethodInsn(opcode, owner, "getDataVersion", descriptor, true);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("net/minecraft/world/level/storage/DataVersion")
                                && (name.equals("comp_4038") || name.equals("version"))
                                && descriptor.equals("()I")) {
                            super.visitMethodInsn(opcode, owner, "getVersion", descriptor, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(BAKED_QUAD)
                                && name.equals("comp_3725")
                                && descriptor.equals("()Z")) {
                            super.visitMethodInsn(opcode, owner, "isShade", descriptor, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(BAKED_QUAD)
                                && name.equals("comp_3724")
                                && descriptor.equals("()L" + TEXTURE_ATLAS_SPRITE + ";")) {
                            super.visitMethodInsn(opcode, owner, "getSprite", descriptor, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(BLOCK_STATE)
                                && name.equals("getLightBlock")
                                && descriptor.equals("()I")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    BLOCK_STATE_COMPAT,
                                    "getLightBlock",
                                    "(Ljava/lang/Object;)I",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(COMPOUND_TAG)
                                && descriptor.equals("(Ljava/lang/String;I)I")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COMPOUND_TAG_COMPAT,
                                    "getInt",
                                    "(Ljava/lang/Object;Ljava/lang/String;I)I",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(COMPOUND_TAG)
                                && (name.equals("getCompound") || name.equals("method_10562")
                                || name.equals("getList") || name.equals("method_10554")
                                || name.equals("getByteArray") || name.equals("method_10547"))
                                && descriptor.equals("(Ljava/lang/String;)Ljava/util/Optional;")) {
                            String getter = switch (name) {
                                case "getList", "method_10554" -> "getList";
                                case "getByteArray", "method_10547" -> "getByteArray";
                                default -> "getCompound";
                            };
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COMPOUND_TAG_COMPAT,
                                    getter,
                                    "(Ljava/lang/Object;Ljava/lang/String;)Ljava/util/Optional;",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(COMPOUND_TAG)
                                && descriptor.equals("(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COMPOUND_TAG_COMPAT,
                                    "getString",
                                    "(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(POSE_STACK)
                                && name.equals("mulPose")
                                && descriptor.equals("(" + QUATERNION_FC + ")V")) {
                            super.visitMethodInsn(opcode, owner, name, "(" + QUATERNION_F + ")V", isInterface);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(POSE_STACK)
                                && name.equals("mulPose")
                                && descriptor.equals("(" + MATRIX4FC + ")V")) {
                            super.visitMethodInsn(opcode, owner, name, "(" + MATRIX4F + ")V", isInterface);
                        } else {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                        }
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyTextureSetup(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_TEXTURE_BAKERY)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals("setupTexture") || !descriptor.equals("()V")) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }

                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_TEXTURE_BAKERY, "rasterizer", VOXY_RASTERIZER);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        TEXTURE_COMPAT,
                        "setupBlockAtlas",
                        "(Ljava/lang/Object;)V",
                        false
                );
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(1, 1);
                method.visitEnd();
                return null;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyLightMapHelper(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_LIGHT_MAP_HELPER)) return input;

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals("getLightmapTextureId") || !descriptor.equals("()I")) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }

                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                method.visitCode();
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        LIGHT_MAP_COMPAT,
                        "getLightmapTextureId",
                        "()I",
                        false
                );
                method.visitInsn(Opcodes.IRETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
                return null;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyFluidClassification(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String className = reader.getClassName();
        if (!className.equals(VOXY_MODEL_FACTORY) && !className.equals(VOXY_TEXTURE_BAKERY)) return input;

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                boolean modelFactory = className.equals(VOXY_MODEL_FACTORY)
                        && name.equals("processTextureBakeResult")
                        && descriptor.startsWith("(IL" + BLOCK_STATE + ";");
                boolean textureBakery = className.equals(VOXY_TEXTURE_BAKERY)
                        && name.equals("renderToOutput")
                        && descriptor.equals("(L" + BLOCK_STATE + ";J)I");
                return modelFactory || textureBakery
                        ? new FluidClassificationMethodVisitor(delegate)
                        : delegate;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static final class FluidClassificationMethodVisitor extends MethodVisitor {
        private boolean pendingBlockLookup;

        private FluidClassificationMethodVisitor(MethodVisitor delegate) {
            super(Opcodes.ASM9, delegate);
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
            if (!pendingBlockLookup
                    && opcode == Opcodes.INVOKEVIRTUAL
                    && owner.equals(BLOCK_STATE)
                    && name.equals("getBlock")
                    && descriptor.equals("()L" + BLOCK + ";")) {
                pendingBlockLookup = true;
                return;
            }
            flushPendingBlockLookup();
            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
        }

        @Override
        public void visitTypeInsn(int opcode, String type) {
            if (pendingBlockLookup) {
                if (opcode == Opcodes.INSTANCEOF && type.equals(LIQUID_BLOCK)) {
                    super.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            FLUID_STATE_COMPAT,
                            "isFluidBlockState",
                            "(Ljava/lang/Object;)Z",
                            false
                    );
                    pendingBlockLookup = false;
                    return;
                }
                flushPendingBlockLookup();
            }
            super.visitTypeInsn(opcode, type);
        }

        @Override
        public void visitInsn(int opcode) {
            flushPendingBlockLookup();
            super.visitInsn(opcode);
        }

        @Override
        public void visitIntInsn(int opcode, int operand) {
            flushPendingBlockLookup();
            super.visitIntInsn(opcode, operand);
        }

        @Override
        public void visitVarInsn(int opcode, int var) {
            flushPendingBlockLookup();
            super.visitVarInsn(opcode, var);
        }

        @Override
        public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
            flushPendingBlockLookup();
            super.visitFieldInsn(opcode, owner, name, descriptor);
        }

        @Override
        public void visitJumpInsn(int opcode, Label label) {
            flushPendingBlockLookup();
            super.visitJumpInsn(opcode, label);
        }

        @Override
        public void visitInvokeDynamicInsn(String name, String descriptor, org.objectweb.asm.Handle bootstrapMethodHandle, Object... bootstrapMethodArguments) {
            flushPendingBlockLookup();
            super.visitInvokeDynamicInsn(name, descriptor, bootstrapMethodHandle, bootstrapMethodArguments);
        }

        @Override
        public void visitLdcInsn(Object value) {
            flushPendingBlockLookup();
            super.visitLdcInsn(value);
        }

        @Override
        public void visitIincInsn(int var, int increment) {
            flushPendingBlockLookup();
            super.visitIincInsn(var, increment);
        }

        @Override
        public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
            flushPendingBlockLookup();
            super.visitTableSwitchInsn(min, max, dflt, labels);
        }

        @Override
        public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
            flushPendingBlockLookup();
            super.visitLookupSwitchInsn(dflt, keys, labels);
        }

        @Override
        public void visitMultiANewArrayInsn(String descriptor, int numDimensions) {
            flushPendingBlockLookup();
            super.visitMultiANewArrayInsn(descriptor, numDimensions);
        }

        @Override
        public void visitEnd() {
            flushPendingBlockLookup();
            super.visitEnd();
        }

        private void flushPendingBlockLookup() {
            if (!pendingBlockLookup) return;
            super.visitMethodInsn(
                    Opcodes.INVOKEVIRTUAL,
                    BLOCK_STATE,
                    "getBlock",
                    "()L" + BLOCK + ";",
                    false
            );
            pendingBlockLookup = false;
        }
    }

    private static byte[] patchVoxyMetaFromLayer(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_TEXTURE_BAKERY)) return input;

        String descriptor = "(L" + RENDER_TYPE + ";)I";
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String methodDescriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals("getMetaFromLayer") || !methodDescriptor.equals(descriptor)) {
                    return super.visitMethod(access, name, methodDescriptor, signature, exceptions);
                }

                MethodVisitor method = super.visitMethod(access, name, methodDescriptor, signature, exceptions);
                Label hasDiscard = new Label();
                Label returnMeta = new Label();
                method.visitCode();
                addLayerCheck(method, "cutout", hasDiscard);
                addLayerCheck(method, "cutoutMipped", hasDiscard);
                addLayerCheck(method, "translucent", hasDiscard);
                addLayerCheck(method, "tripwire", hasDiscard);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitJumpInsn(Opcodes.GOTO, returnMeta);
                method.visitLabel(hasDiscard);
                method.visitInsn(Opcodes.ICONST_1);
                method.visitLabel(returnMeta);
                method.visitInsn(Opcodes.ICONST_2);
                method.visitInsn(Opcodes.IOR);
                method.visitInsn(Opcodes.IRETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
                return null;
            }

            private void addLayerCheck(MethodVisitor method, String factory, Label target) {
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        RENDER_TYPE,
                        factory,
                        "()L" + RENDER_TYPE + ";",
                        false
                );
                method.visitJumpInsn(Opcodes.IF_ACMPEQ, target);
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyIrisPipeline(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_IRIS_PIPELINE_MIXIN)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("voxy$injectViewportSetup")) return delegate;

                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                        AnnotationVisitor inject = super.visitAnnotation(annotationDescriptor, visible);
                        if (!INJECT.equals(annotationDescriptor)) return inject;

                        return new AnnotationVisitor(Opcodes.ASM9, inject) {
                            @Override
                            public AnnotationVisitor visitAnnotation(String name, String descriptor) {
                                AnnotationVisitor at = super.visitAnnotation(name, descriptor);
                                if (!name.equals("at") || !AT.equals(descriptor)) return at;
                                return patchIrisActiveTextureTarget(at);
                            }

                            @Override
                            public AnnotationVisitor visitArray(String name) {
                                AnnotationVisitor atArray = super.visitArray(name);
                                if (!name.equals("at")) return atArray;

                                return new AnnotationVisitor(Opcodes.ASM9, atArray) {
                                    @Override
                                    public AnnotationVisitor visitAnnotation(String ignored, String descriptor) {
                                        AnnotationVisitor at = super.visitAnnotation(ignored, descriptor);
                                        if (!AT.equals(descriptor)) return at;
                                        return patchIrisActiveTextureTarget(at);
                                    }
                                };
                            }
                        };
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchLegacyIrisSamplerInjection(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/mixin/iris/MixinIrisSamplers")) return input;
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private boolean found;
            @Override public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if (name.equals("voxy$injectSamplers")) { found = true; return null; }
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }
            @Override public void visitEnd() {
                if (!found) throw new IllegalStateException("Unsupported Voxy Iris sampler injection");
                String holder = "net/coderbot/iris/gl/sampler/SamplerHolder";
                String pipeline = "net/coderbot/iris/pipeline/WorldRenderingPipeline";
                String concrete = "net/coderbot/iris/pipeline/newshader/NewWorldRenderingPipeline";
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC,
                        "voxy$injectSamplers", "(L" + holder + ";L" + pipeline + ";"
                                + "Lnet/minecraft/client/renderer/texture/AbstractTexture;"
                                + "Lnet/coderbot/iris/gbuffer_overrides/matching/InputAvailability;"
                                + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
                addInjectAnnotation(method, "addLevelSamplers", "RETURN", null, false);
                method.visitCode();
                Label done = new Label();
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitTypeInsn(Opcodes.INSTANCEOF, concrete);
                method.visitJumpInsn(Opcodes.IFEQ, done);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitTypeInsn(Opcodes.CHECKCAST, concrete);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/iris/VoxySamplers", "addSamplers",
                        "(L" + concrete + ";L" + holder + ";)V", false);
                method.visitLabel(done);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
                super.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyIrisSamplers(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_IRIS_SAMPLERS)) return input;

        String newerDescriptor =
                "(Lnet/irisshaders/iris/gl/texture/TextureType;"
                        + "Ljava/util/function/IntSupplier;"
                        + "Ljava/util/function/Supplier;"
                        + "[Ljava/lang/String;)Z";
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                        if (opcode == Opcodes.GETSTATIC
                                && owner.equals(IRIS_GL_SAMPLER)
                                && fieldName.equals("MIPPED_NEAREST_NEAREST")
                                && fieldDescriptor.equals("L" + IRIS_GL_SAMPLER + ";")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, IRIS_SAMPLER_COMPAT,
                                    "mippedNearest", "()Ljava/lang/Object;", false);
                            super.visitTypeInsn(Opcodes.CHECKCAST, IRIS_GL_SAMPLER);
                            return;
                        }
                        super.visitFieldInsn(opcode, owner, fieldName, fieldDescriptor);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals(IRIS_SAMPLER_HOLDER)
                                && methodName.equals("addDynamicSampler")
                                && methodDescriptor.equals(newerDescriptor)) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    IRIS_SAMPLER_COMPAT,
                                    "addDynamicSampler",
                                    "(Ljava/lang/Object;Ljava/lang/Object;"
                                            + "Ljava/util/function/IntSupplier;"
                                            + "Ljava/util/function/Supplier;"
                                            + "[Ljava/lang/String;)Z",
                                    false
                            );
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyIrisSamplerHolder(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_IRIS_SAMPLER_HOLDER)) return input;

        String textureType = "Lnet/irisshaders/iris/gl/texture/TextureType;";
        String valueUpdateNotifier = "Lnet/irisshaders/iris/gl/state/ValueUpdateNotifier;";
        String glSampler = "Lnet/irisshaders/iris/gl/sampler/GlSampler;";
        String intSupplier = "Ljava/util/function/IntSupplier;";
        String supplier = "Ljava/util/function/Supplier;";
        String names = "[Ljava/lang/String;";
        String newDynamic = "(" + textureType + intSupplier + valueUpdateNotifier + supplier + names + ")Z";
        String oldDynamic = "(" + textureType + intSupplier + glSampler + names + ")Z";
        String oldDynamicWithNotifier = "(" + textureType + intSupplier + valueUpdateNotifier + glSampler + names + ")Z";
        String newDefault = "(" + textureType + intSupplier + valueUpdateNotifier + supplier + names + ")Z";
        String oldDefault = "(" + textureType + intSupplier + valueUpdateNotifier + glSampler + names + ")Z";

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private final Set<String> methods = new HashSet<>();

            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                methods.add(name + descriptor);
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (!methods.contains("addDynamicSampler" + oldDynamic)) {
                    addDynamicBridge(oldDynamic, false);
                }
                if (!methods.contains("addDynamicSampler" + oldDynamicWithNotifier)) {
                    addDynamicBridge(oldDynamicWithNotifier, true);
                }
                if (!methods.contains("addDefaultSampler" + oldDefault)) {
                    addDefaultBridge(oldDefault, newDefault);
                }
                super.visitEnd();
            }

            private void addDynamicBridge(String descriptor, boolean withNotifier) {
                MethodVisitor method = super.visitMethod(
                        Opcodes.ACC_PUBLIC,
                        "addDynamicSampler",
                        descriptor,
                        null,
                        null
                );
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                if (withNotifier) {
                    method.visitVarInsn(Opcodes.ALOAD, 3);
                    method.visitVarInsn(Opcodes.ALOAD, 4);
                    method.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            IRIS_SAMPLER_COMPAT,
                            "samplerSupplier",
                            "(Ljava/lang/Object;)Ljava/util/function/Supplier;",
                            false
                    );
                    method.visitVarInsn(Opcodes.ALOAD, 5);
                } else {
                    method.visitInsn(Opcodes.ACONST_NULL);
                    method.visitVarInsn(Opcodes.ALOAD, 3);
                    method.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            IRIS_SAMPLER_COMPAT,
                            "samplerSupplier",
                            "(Ljava/lang/Object;)Ljava/util/function/Supplier;",
                            false
                    );
                    method.visitVarInsn(Opcodes.ALOAD, 4);
                }
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_IRIS_SAMPLER_HOLDER,
                        "addDynamicSampler",
                        newDynamic,
                        false
                );
                method.visitInsn(Opcodes.IRETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }

            private void addDefaultBridge(String descriptor, String targetDescriptor) {
                MethodVisitor method = super.visitMethod(
                        Opcodes.ACC_PUBLIC,
                        "addDefaultSampler",
                        descriptor,
                        null,
                        null
                );
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        IRIS_SAMPLER_COMPAT,
                        "samplerSupplier",
                        "(Ljava/lang/Object;)Ljava/util/function/Supplier;",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_IRIS_SAMPLER_HOLDER,
                        "addDefaultSampler",
                        targetDescriptor,
                        false
                );
                method.visitInsn(Opcodes.IRETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static AnnotationVisitor patchIrisActiveTextureTarget(AnnotationVisitor delegate) {
        return new AnnotationVisitor(Opcodes.ASM9, delegate) {
            @Override
            public void visit(String name, Object value) {
                if (name.equals("target")
                        && value instanceof String target
                        && target.equals("Lcom/mojang/blaze3d/opengl/GlStateManager;_activeTexture(I)V")) {
                    super.visit(name, "Lcom/mojang/blaze3d/systems/RenderSystem;activeTexture(I)V");
                } else {
                    super.visit(name, value);
                }
            }
        };
    }

    private static byte[] patchVoxyBakedModel(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_TEXTURE_BAKERY)) return input;

        String descriptor = "(L" + BLOCK_STATE + ";L" + RENDER_TYPE + ";)V";
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String methodDescriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals("bakeBlockModel") || !methodDescriptor.equals(descriptor)) {
                    return super.visitMethod(access, name, methodDescriptor, signature, exceptions);
                }

                MethodVisitor method = super.visitMethod(access, name, methodDescriptor, signature, exceptions);
                addCompatibleBakeBlockModel(method);
                return null;
            }

            private void addCompatibleBakeBlockModel(MethodVisitor method) {
                String vertexConsumer = "L" + VOXY_VERTEX_CONSUMER + ";";
                String quadList = "Ljava/util/List;";
                String quad = "L" + BAKED_QUAD + ";";
                Label visible = new Label();
                Label faceLoop = new Label();
                Label faceDone = new Label();
                Label quadLoop = new Label();
                Label quadDone = new Label();

                method.visitCode();

                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        BLOCK_STATE,
                        "getRenderShape",
                        "()L" + RENDER_SHAPE + ";",
                        false
                );
                method.visitFieldInsn(
                        Opcodes.GETSTATIC,
                        RENDER_SHAPE,
                        "INVISIBLE",
                        "L" + RENDER_SHAPE + ";"
                );
                method.visitJumpInsn(Opcodes.IF_ACMPNE, visible);
                method.visitInsn(Opcodes.RETURN);

                method.visitLabel(visible);

                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyModelTintBridge", "beginBlock", "(Ljava/lang/Object;)V", false);

                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        MINECRAFT,
                        "getInstance",
                        "()L" + MINECRAFT + ";",
                        false
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        MINECRAFT,
                        "getBlockRenderer",
                        "()Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "net/minecraft/client/renderer/block/BlockRenderDispatcher",
                        "getBlockModel",
                        "(L" + BLOCK_STATE + ";)L" + BAKED_MODEL + ";",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitInsn(Opcodes.SWAP);
                method.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/compat/RoxyCreateStaticModelCompat", "wrap",
                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false);

                method.visitTypeInsn(Opcodes.CHECKCAST, BAKED_MODEL);
                method.visitVarInsn(Opcodes.ASTORE, 3);

                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        VOXY_TEXTURE_BAKERY,
                        "getMetaFromLayer",
                        "(L" + RENDER_TYPE + ";)I",
                        false
                );
                method.visitVarInsn(Opcodes.ISTORE, 4);

                method.visitLdcInsn(42L);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        RANDOM_SOURCE,
                        "create",
                        "(J)L" + RANDOM_SOURCE + ";",
                        true
                );
                method.visitVarInsn(Opcodes.ASTORE, 5);

                method.visitIntInsn(Opcodes.BIPUSH, 7);
                method.visitTypeInsn(Opcodes.ANEWARRAY, DIRECTION);
                method.visitVarInsn(Opcodes.ASTORE, 6);
                String[] directions = {"DOWN", "UP", "NORTH", "SOUTH", "WEST", "EAST"};
                for (int index = 0; index < directions.length; index++) {
                    method.visitVarInsn(Opcodes.ALOAD, 6);
                    method.visitIntInsn(Opcodes.BIPUSH, index);
                    method.visitFieldInsn(
                            Opcodes.GETSTATIC,
                            DIRECTION,
                            directions[index],
                            "L" + DIRECTION + ";"
                    );
                    method.visitInsn(Opcodes.AASTORE);
                }

                method.visitInsn(Opcodes.ICONST_0);
                method.visitVarInsn(Opcodes.ISTORE, 7);
                method.visitLabel(faceLoop);
                method.visitVarInsn(Opcodes.ILOAD, 7);
                method.visitIntInsn(Opcodes.BIPUSH, 7);
                method.visitJumpInsn(Opcodes.IF_ICMPGE, faceDone);

                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitLdcInsn(42L);
                method.visitMethodInsn(
                        Opcodes.INVOKEINTERFACE,
                        RANDOM_SOURCE,
                        "setSeed",
                        "(J)V",
                        true
                );
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 6);
                method.visitVarInsn(Opcodes.ILOAD, 7);
                method.visitInsn(Opcodes.AALOAD);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(
                        Opcodes.INVOKEINTERFACE,
                        BAKED_MODEL,
                        "getQuads",
                        "(L" + BLOCK_STATE + ";L" + DIRECTION + ";L" + RANDOM_SOURCE + ";)" + quadList,
                        true
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEINTERFACE,
                        "java/util/List",
                        "iterator",
                        "()Ljava/util/Iterator;",
                        true
                );
                method.visitVarInsn(Opcodes.ASTORE, 8);

                method.visitLabel(quadLoop);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitMethodInsn(
                        Opcodes.INVOKEINTERFACE,
                        "java/util/Iterator",
                        "hasNext",
                        "()Z",
                        true
                );
                method.visitJumpInsn(Opcodes.IFEQ, quadDone);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitMethodInsn(
                        Opcodes.INVOKEINTERFACE,
                        "java/util/Iterator",
                        "next",
                        "()Ljava/lang/Object;",
                        true
                );
                method.visitTypeInsn(Opcodes.CHECKCAST, BAKED_QUAD);
                method.visitVarInsn(Opcodes.ASTORE, 9);

                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_TEXTURE_BAKERY, "vc", vertexConsumer);
                method.visitVarInsn(Opcodes.ALOAD, 9);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 9);
                method.visitVarInsn(Opcodes.ILOAD, 4);
                method.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyModelTintBridge", "metadata",
                        "(Ljava/lang/Object;Ljava/lang/Object;I)I", false);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_VERTEX_CONSUMER,
                        "quad",
                        "(L" + BAKED_QUAD + ";I)" + vertexConsumer,
                        false
                );
                method.visitInsn(Opcodes.POP);
                method.visitJumpInsn(Opcodes.GOTO, quadLoop);

                method.visitLabel(quadDone);
                method.visitIincInsn(7, 1);
                method.visitJumpInsn(Opcodes.GOTO, faceLoop);

                method.visitLabel(faceDone);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyModelTinting(byte[] input) {
        ClassReader reader = new ClassReader(input);
        boolean factory = reader.getClassName().equals(VOXY_MODEL_FACTORY);
        boolean raster = reader.getClassName().equals("me/cortex/voxy/client/core/model/bakery/SoftwareRasterizer");
        if (!factory && !raster) return input;
        int[] hooks = {0};
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (factory && name.equals("getColourProvider")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.ARETURN) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                        "net/rasanovum/roxy/bridge/RoxyModelTintBridge", "wrapProvider",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/client/color/block/BlockColor");
                                hooks[0]++;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (raster && name.equals("rasterPixel") && descriptor.equals("(IFFF)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            if (owner.equals(reader.getClassName()) && name.equals("sampleTexture") && descriptor.equals("(FF)I")) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, owner, "a1", "Lorg/joml/Vector3f;");
                                super.visitFieldInsn(Opcodes.GETFIELD, "org/joml/Vector3f", "x", "F");
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Float", "floatToRawIntBits", "(F)I", false);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                        "net/rasanovum/roxy/bridge/RoxyModelTintBridge", "tintSample", "(II)I", false);
                                hooks[0]++;
                            }
                        }
                    };
                }
                return method;
            }
        }, 0);
        if (hooks[0] != 1) throw new IllegalStateException("Unsupported Voxy model tinting: " + reader.getClassName());
        return writer.toByteArray();
    }

    private static byte[] patchVoxyModelFactory(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_MODEL_FACTORY)) return input;

        String lock = "Ljava/util/concurrent/locks/ReentrantLock;";
        String inFlight = "Lit/unimi/dsi/fastutil/ints/IntOpenHashSet;";
        String queue = "Ljava/util/concurrent/ConcurrentLinkedDeque;";
        String mapper = "Lme/cortex/voxy/common/world/other/Mapper;";
        String fluidState = "Lnet/minecraft/world/level/material/FluidState;";
        String blockBake = VOXY_MODEL_FACTORY + "$BlockBake";
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals("addEntry") || !descriptor.equals("(I)Z")) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }

                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                method.visitCode();

                Label markEntry = new Label();
                Label marked = new Label();
                Label enqueue = new Label();

                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "idMappings", "[I");
                method.visitVarInsn(Opcodes.ILOAD, 1);
                method.visitInsn(Opcodes.IALOAD);
                method.visitInsn(Opcodes.ICONST_M1);
                method.visitJumpInsn(Opcodes.IF_ICMPEQ, markEntry);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitInsn(Opcodes.IRETURN);

                method.visitLabel(markEntry);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "blockStatesInFlightLock", lock);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/concurrent/locks/ReentrantLock", "lock", "()V", false);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "blockStatesInFlight", inFlight);
                method.visitVarInsn(Opcodes.ILOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "it/unimi/dsi/fastutil/ints/IntOpenHashSet", "add", "(I)Z", false);
                method.visitJumpInsn(Opcodes.IFNE, marked);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "blockStatesInFlightLock", lock);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/concurrent/locks/ReentrantLock", "unlock", "()V", false);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitInsn(Opcodes.IRETURN);

                method.visitLabel(marked);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "blockStatesInFlightLock", lock);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/concurrent/locks/ReentrantLock", "unlock", "()V", false);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/invoke/VarHandle", "loadLoadFence", "()V", false);

                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "idMappings", "[I");
                method.visitVarInsn(Opcodes.ILOAD, 1);
                method.visitInsn(Opcodes.IALOAD);
                method.visitInsn(Opcodes.ICONST_M1);
                method.visitJumpInsn(Opcodes.IF_ICMPEQ, enqueue);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitInsn(Opcodes.IRETURN);

                method.visitLabel(enqueue);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "mapper", mapper);
                method.visitVarInsn(Opcodes.ILOAD, 1);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "me/cortex/voxy/common/world/other/Mapper",
                        "getBlockStateFromBlockId",
                        "(I)L" + BLOCK_STATE + ";",
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 2);

                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        BLOCK_STATE,
                        "getBlock",
                        "()Lnet/minecraft/world/level/block/Block;",
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 4);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitTypeInsn(Opcodes.INSTANCEOF, "net/minecraft/world/level/block/StairBlock");
                Label notStair = new Label();
                method.visitJumpInsn(Opcodes.IFEQ, notStair);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/world/level/block/StairBlock");
                method.visitVarInsn(Opcodes.ASTORE, 3);
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitFieldInsn(
                        Opcodes.GETFIELD,
                        "net/minecraft/world/level/block/StairBlock",
                        "baseState",
                        "L" + BLOCK_STATE + ";"
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        BLOCK_STATE,
                        "getBlock",
                        "()Lnet/minecraft/world/level/block/Block;",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "net/minecraft/world/level/block/Block",
                        "withPropertiesOf",
                        "(L" + BLOCK_STATE + ";)L" + BLOCK_STATE + ";",
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 2);

                method.visitLabel(notStair);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        FLUID_STATE_COMPAT,
                        "isFluidBlockState",
                        "(Ljava/lang/Object;)Z",
                        false
                );
                method.visitVarInsn(Opcodes.ISTORE, 3);
                Label enqueueCurrent = new Label();
                method.visitVarInsn(Opcodes.ILOAD, 3);
                method.visitJumpInsn(Opcodes.IFNE, enqueueCurrent);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        BLOCK_STATE,
                        "getFluidState",
                        "()" + fluidState,
                        false
                );
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/level/material/FluidState", "isEmpty", "()Z", false);
                method.visitJumpInsn(Opcodes.IFNE, enqueueCurrent);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        BLOCK_STATE,
                        "getFluidState",
                        "()" + fluidState,
                        false
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "net/minecraft/world/level/material/FluidState",
                        "createLegacyBlock",
                        "()L" + BLOCK_STATE + ";",
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 4);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "mapper", mapper);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "me/cortex/voxy/common/world/other/Mapper",
                        "getIdForBlockState",
                        "(L" + BLOCK_STATE + ";)I",
                        false
                );
                method.visitVarInsn(Opcodes.ISTORE, 5);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ILOAD, 5);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_MODEL_FACTORY, "addEntry", "(I)Z", false);
                method.visitInsn(Opcodes.POP);

                method.visitLabel(enqueueCurrent);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        DYNAMIC_TREES_COMPAT,
                        "usePrimitiveLog",
                        "(Ljava/lang/Object;)Ljava/lang/Object;",
                        false
                );
                method.visitTypeInsn(Opcodes.CHECKCAST, BLOCK_STATE);
                method.visitVarInsn(Opcodes.ASTORE, 2);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "bakeQueue", queue);
                method.visitTypeInsn(Opcodes.NEW, blockBake);
                method.visitInsn(Opcodes.DUP);
                method.visitVarInsn(Opcodes.ILOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKESPECIAL, blockBake, "<init>", "(IL" + BLOCK_STATE + ";)V", false);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "java/util/concurrent/ConcurrentLinkedDeque",
                        "add",
                        "(Ljava/lang/Object;)Z",
                        false
                );
                method.visitInsn(Opcodes.POP);
                method.visitInsn(Opcodes.ICONST_1);
                method.visitInsn(Opcodes.IRETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
                return null;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyModelColorGetter(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String owner = VOXY_MODEL_FACTORY + "$2";
        if (!reader.getClassName().equals(owner)) return input;

        String getBlockTintDesc = "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/ColorResolver;)I";
        int[] hooks = {0};
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                if ((!name.equals("getBlockTint") && !name.equals("m_6171_")) || !descriptor.equals(getBlockTintDesc)) {
                    return delegate;
                }
                hooks[0]++;
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        Label hasBiome = new Label();
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitFieldInsn(Opcodes.GETFIELD, owner, "val$biome", "Lnet/minecraft/world/level/biome/Biome;");
                        super.visitJumpInsn(Opcodes.IFNONNULL, hasBiome);
                        super.visitLdcInsn(0xFFFFFF);
                        super.visitInsn(Opcodes.IRETURN);
                        super.visitLabel(hasBiome);
                        super.visitFrame(
                                Opcodes.F_NEW,
                                3,
                                new Object[]{owner, "net/minecraft/core/BlockPos", "net/minecraft/world/level/ColorResolver"},
                                0,
                                null
                        );
                    }
                };
            }
        }, ClassReader.EXPAND_FRAMES);
        if (hooks[0] != 1) throw new IllegalStateException("Unsupported Voxy model color getter: " + owner);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyIceModelFlags(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_MODEL_FACTORY)) return input;

        String textureData = "[Lme/cortex/voxy/client/core/model/ColourDepthTextureData;";
        String result = "L" + VOXY_MODEL_FACTORY + "$ModelBakeResultUpload;";
        String descriptor = "(IL" + BLOCK_STATE + ";" + textureData + "ZZL" + RENDER_TYPE + ";)" + result;
        var node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        var method = node.methods.stream()
                .filter(candidate -> candidate.name.equals("processTextureBakeResult")
                        && candidate.desc.equals(descriptor))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unsupported Voxy model flag method"));

        org.objectweb.asm.tree.MethodInsnNode target = null;
        int matches = 0;
        for (var instruction : method.instructions) {
            if (!(instruction instanceof org.objectweb.asm.tree.MethodInsnNode call)
                    || call.getOpcode() != Opcodes.INVOKESTATIC
                    || !call.owner.equals("org/lwjgl/system/MemoryUtil")
                    || !call.name.equals("memPutInt")
                    || !call.desc.equals("(JI)V")) continue;

            var flags = previousRealInstruction(call);
            var pointer = flags == null ? null : previousRealInstruction(flags);
            if (flags instanceof org.objectweb.asm.tree.VarInsnNode flagsLoad
                    && flagsLoad.getOpcode() == Opcodes.ILOAD
                    && pointer instanceof org.objectweb.asm.tree.VarInsnNode pointerLoad
                    && pointerLoad.getOpcode() == Opcodes.LLOAD
                    && isModelFlagsWriteSite(flagsLoad, pointerLoad)) {
                target = call;
                matches++;
            }
        }
        if (matches != 1 || target == null) {
            throw new IllegalStateException("Unsupported Voxy model flag write site");
        }

        var patch = new org.objectweb.asm.tree.InsnList();
        patch.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 2));
        patch.add(new org.objectweb.asm.tree.InsnNode(Opcodes.SWAP));
        patch.add(new org.objectweb.asm.tree.MethodInsnNode(
                Opcodes.INVOKESTATIC,
                VOXY_ICE_MODEL_COMPAT,
                "addIceBackfaceFlag",
                "(Ljava/lang/Object;I)I",
                false
        ));
        method.instructions.insertBefore(target, patch);

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean isModelFlagsWriteSite(
            org.objectweb.asm.tree.VarInsnNode flagsLoad,
            org.objectweb.asm.tree.VarInsnNode pointerLoad
    ) {
        if (flagsLoad.var != 24 || pointerLoad.var != 15) return false;
        org.objectweb.asm.tree.AbstractInsnNode instruction = previousRealInstruction(flagsLoad);
        int flagWrites = 0;
        boolean initialized = false;
        while (instruction != null) {
            if (instruction instanceof org.objectweb.asm.tree.VarInsnNode store
                    && store.getOpcode() == Opcodes.ISTORE
                    && store.var == flagsLoad.var) {
                org.objectweb.asm.tree.AbstractInsnNode producer = previousRealInstruction(store);
                if (producer == null) return false;
                if (producer.getOpcode() == Opcodes.ICONST_0) {
                    if (initialized || flagWrites != 4) return false;
                    initialized = true;
                } else if (producer.getOpcode() == Opcodes.IOR && !initialized && flagWrites < 4) {
                    var zero = previousRealInstruction(producer);
                    var jump = previousRealInstruction(zero);
                    var bit = previousRealInstruction(jump);
                    int expectedBit = 8 >> flagWrites;
                    int actualBit = bit instanceof org.objectweb.asm.tree.IntInsnNode push && push.getOpcode() == Opcodes.BIPUSH
                            ? push.operand : bit == null ? -1 : bit.getOpcode() - Opcodes.ICONST_0;
                    if (zero == null || zero.getOpcode() != Opcodes.ICONST_0
                            || jump == null || jump.getOpcode() != Opcodes.GOTO || actualBit != expectedBit) return false;
                    flagWrites++;
                } else {
                    return false;
                }
            } else if (instruction instanceof org.objectweb.asm.tree.VarInsnNode pointerStore
                    && pointerStore.getOpcode() == Opcodes.LSTORE && pointerStore.var == pointerLoad.var) {
                var add = previousRealInstruction(pointerStore);
                var amount = previousRealInstruction(add);
                var pointer = previousRealInstruction(amount);
                return initialized && flagWrites == 4 && add != null && add.getOpcode() == Opcodes.LADD
                        && amount instanceof org.objectweb.asm.tree.LdcInsnNode constant
                        && constant.cst instanceof Long value && value == 24L
                        && pointer instanceof org.objectweb.asm.tree.VarInsnNode pointerAdvance
                        && pointerAdvance.getOpcode() == Opcodes.LLOAD && pointerAdvance.var == pointerLoad.var;
            }
            instruction = instruction.getPrevious();
        }
        return false;
    }

    private static org.objectweb.asm.tree.AbstractInsnNode previousRealInstruction(
            org.objectweb.asm.tree.AbstractInsnNode instruction
    ) {
        if (instruction == null) return null;
        org.objectweb.asm.tree.AbstractInsnNode previous = instruction.getPrevious();
        while (previous != null && previous.getOpcode() < 0) previous = previous.getPrevious();
        return previous;
    }

    private static byte[] patchVoxyVertexConsumer(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_VERTEX_CONSUMER)) return input;

        String descriptor = "(L" + BAKED_QUAD + ";I)L" + VOXY_VERTEX_CONSUMER + ";";
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private final Set<String> methods = new HashSet<>();

            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String methodDescriptor,
                    String signature,
                    String[] exceptions
            ) {
                methods.add(name + methodDescriptor);
                if (!name.equals("quad") || !methodDescriptor.equals(descriptor)) {
                    return super.visitMethod(access, name, methodDescriptor, signature, exceptions);
                }

                MethodVisitor method = super.visitMethod(access, name, methodDescriptor, signature, exceptions);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ILOAD, 2);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        VOXY_VERTEX_CONSUMER_COMPAT,
                        "writeQuad",
                        "(Ljava/lang/Object;Ljava/lang/Object;I)Ljava/lang/Object;",
                        false
                );
                method.visitTypeInsn(Opcodes.CHECKCAST, VOXY_VERTEX_CONSUMER);
                method.visitInsn(Opcodes.ARETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
                return null;
            }

            @Override
            public void visitEnd() {
                String consumer = "Lcom/mojang/blaze3d/vertex/VertexConsumer;";
                String implementation = "L" + VOXY_VERTEX_CONSUMER + ";";
                if (!methods.contains("vertex(DDD)" + consumer)) {
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "vertex", "(DDD)" + consumer, null, null);
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    for (int index : new int[]{1, 3, 5}) {
                        method.visitVarInsn(Opcodes.DLOAD, index);
                        method.visitInsn(Opcodes.D2F);
                    }
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VERTEX_CONSUMER, "addVertex", "(FFF)" + implementation, false);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                if (!methods.contains("overlayCoords(II)" + consumer)) {
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "overlayCoords", "(II)" + consumer, null, null);
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitVarInsn(Opcodes.ILOAD, 1);
                    method.visitVarInsn(Opcodes.ILOAD, 2);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VERTEX_CONSUMER, "setUv1", "(II)" + implementation, false);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                if (!methods.contains("defaultColor(IIII)V")) {
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "defaultColor", "(IIII)V", null, null);
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    for (int index = 1; index <= 4; index++) method.visitVarInsn(Opcodes.ILOAD, index);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VERTEX_CONSUMER, "setColor", "(IIII)" + implementation, false);
                    method.visitInsn(Opcodes.POP);
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                for (String name : new String[]{"endVertex", "unsetDefaultColor"}) {
                    if (methods.contains(name + "()V")) continue;
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, name, "()V", null, null);
                    method.visitCode();
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                super.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyRenderSystemShutdown(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_SYSTEM)) return input;

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("<init>")
                        && descriptor.equals("(Lme/cortex/voxy/common/world/WorldEngine;Lme/cortex/voxy/common/thread/ServiceManager;)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "observeEngine",
                                    "(Ljava/lang/Object;)V",
                                    false
                            );
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_RENDER_COMPAT,
                                        "registerRenderer",
                                        "(Ljava/lang/Object;)V",
                                        false
                                );
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (!name.equals("shutdown") || !descriptor.equals("()V")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "resetTerrainFogLifecycle", "()V", false);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "net/rasanovum/roxy/compat/RoxyLodEntityOcclusion", "reset", "()V", false);
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitMethodInsn(
                                Opcodes.INVOKESTATIC,
                                VOXY_RENDER_COMPAT,
                                "retireRenderer",
                                "(Ljava/lang/Object;)V",
                                false
                        );
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyModelBakeryConstructorCleanup(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_MODEL_BAKERY)) return input;

        var node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        int patched = 0;
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            if (!method.name.equals("<init>")
                    || !method.desc.equals("(Lme/cortex/voxy/common/world/other/Mapper;)V")) continue;

            org.objectweb.asm.tree.LabelNode start = null;
            org.objectweb.asm.tree.MethodInsnNode factoryConstructor = null;
            for (org.objectweb.asm.tree.AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction instanceof org.objectweb.asm.tree.TypeInsnNode type
                        && type.getOpcode() == Opcodes.NEW
                        && type.desc.equals("me/cortex/voxy/client/core/model/ModelFactory")) {
                    if (start != null) throw new IllegalStateException("Duplicate Voxy model factory allocation");
                    start = new org.objectweb.asm.tree.LabelNode();
                    method.instructions.insertBefore(instruction, start);
                }
                if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode invocation
                        && invocation.getOpcode() == Opcodes.INVOKESPECIAL
                        && invocation.owner.equals("me/cortex/voxy/client/core/model/ModelFactory")
                        && invocation.name.equals("<init>")
                        && invocation.desc.equals("(Lme/cortex/voxy/common/world/other/Mapper;L"
                        + VOXY_MODEL_STORE + ";)V")) {
                    if (factoryConstructor != null) throw new IllegalStateException("Duplicate Voxy model factory constructor");
                    factoryConstructor = invocation;
                }
            }

            if (start == null || factoryConstructor == null) {
                throw new IllegalStateException("Unsupported Voxy model bakery constructor");
            }

            org.objectweb.asm.tree.AbstractInsnNode factoryStore = factoryConstructor.getNext();
            while (factoryStore != null && factoryStore.getOpcode() < 0) factoryStore = factoryStore.getNext();
            if (!(factoryStore instanceof org.objectweb.asm.tree.FieldInsnNode field)
                    || field.getOpcode() != Opcodes.PUTFIELD
                    || !field.owner.equals(VOXY_MODEL_BAKERY)
                    || !field.name.equals("factory")
                    || !field.desc.equals("Lme/cortex/voxy/client/core/model/ModelFactory;")) {
                throw new IllegalStateException("Unsupported Voxy model factory assignment");
            }

            org.objectweb.asm.tree.LabelNode end = new org.objectweb.asm.tree.LabelNode();
            method.instructions.insert(factoryStore, end);
            int primaryLocal = method.maxLocals;
            int cleanupLocal = primaryLocal + 1;
            method.maxLocals += 2;

            org.objectweb.asm.tree.InsnList handler = new org.objectweb.asm.tree.InsnList();
            org.objectweb.asm.tree.LabelNode handlerStart = new org.objectweb.asm.tree.LabelNode();
            handler.add(handlerStart);
            handler.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ASTORE, primaryLocal));
            org.objectweb.asm.tree.InsnList freeStore = new org.objectweb.asm.tree.InsnList();
            freeStore.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
            freeStore.add(new org.objectweb.asm.tree.FieldInsnNode(
                    Opcodes.GETFIELD, VOXY_MODEL_BAKERY, "storage", "L" + VOXY_MODEL_STORE + ";"));
            freeStore.add(new org.objectweb.asm.tree.MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL, VOXY_MODEL_STORE, "free", "()V", false));
            appendSuppressedCleanup(method, handler, primaryLocal, cleanupLocal, freeStore);
            handler.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, primaryLocal));
            handler.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ATHROW));
            method.instructions.add(handler);
            method.tryCatchBlocks.add(new org.objectweb.asm.tree.TryCatchBlockNode(
                    start, end, handlerStart, "java/lang/Throwable"));
            patched++;
        }
        if (patched != 1) throw new IllegalStateException("Unsupported Voxy model bakery constructor count: " + patched);

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyRenderSystemConstructorCleanup(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_SYSTEM)) return input;

        var node = new org.objectweb.asm.tree.ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        int patched = 0;
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            if (!method.name.equals("<init>")
                    || !method.desc.equals("(Lme/cortex/voxy/common/world/WorldEngine;"
                    + "Lme/cortex/voxy/common/thread/ServiceManager;)V")) continue;

            org.objectweb.asm.tree.TryCatchBlockNode constructorFailure = null;
            int originalLocal = -1;
            org.objectweb.asm.tree.VarInsnNode worldLoad = null;
            org.objectweb.asm.tree.MethodInsnNode releaseRef = null;
            for (org.objectweb.asm.tree.TryCatchBlockNode block : method.tryCatchBlocks) {
                if (!"java/lang/RuntimeException".equals(block.type)) continue;
                boolean hasRelease = false;
                for (org.objectweb.asm.tree.AbstractInsnNode instruction = block.handler.getNext();
                     instruction != null;
                     instruction = instruction.getNext()) {
                    if (instruction.getOpcode() < 0) continue;
                    if (instruction instanceof org.objectweb.asm.tree.VarInsnNode variable
                            && variable.getOpcode() == Opcodes.ASTORE && originalLocal < 0) {
                        originalLocal = variable.var;
                    }
                    if (instruction instanceof org.objectweb.asm.tree.MethodInsnNode invocation
                            && invocation.getOpcode() == Opcodes.INVOKEVIRTUAL
                            && invocation.owner.equals("me/cortex/voxy/common/world/WorldEngine")
                            && invocation.name.equals("releaseRef") && invocation.desc.equals("()V")) {
                        org.objectweb.asm.tree.AbstractInsnNode load = previousRealInstruction(invocation);
                        if (!(load instanceof org.objectweb.asm.tree.VarInsnNode variable)
                                || variable.getOpcode() != Opcodes.ALOAD || variable.var != 1) {
                            throw new IllegalStateException("Unsupported Voxy world reference release shape");
                        }
                        worldLoad = variable;
                        releaseRef = invocation;
                        hasRelease = true;
                        break;
                    }
                    if (instruction instanceof org.objectweb.asm.tree.InsnNode insn
                            && (insn.getOpcode() == Opcodes.ATHROW || insn.getOpcode() == Opcodes.RETURN)) break;
                }
                if (hasRelease) {
                    if (constructorFailure != null) throw new IllegalStateException("Duplicate Voxy renderer constructor cleanup");
                    constructorFailure = block;
                }
            }
            if (constructorFailure == null || worldLoad == null || releaseRef == null || originalLocal < 0) {
                throw new IllegalStateException("Unsupported Voxy renderer constructor cleanup");
            }

            constructorFailure.type = null;
            int cleanupLocal = method.maxLocals;
            int indexLocal = cleanupLocal + 1;
            method.maxLocals += 2;

            org.objectweb.asm.tree.InsnList restoreBindings = new org.objectweb.asm.tree.InsnList();
            org.objectweb.asm.tree.LabelNode loop = new org.objectweb.asm.tree.LabelNode();
            org.objectweb.asm.tree.LabelNode done = new org.objectweb.asm.tree.LabelNode();
            restoreBindings.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ICONST_0));
            restoreBindings.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ISTORE, indexLocal));
            restoreBindings.add(loop);
            restoreBindings.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, indexLocal));
            restoreBindings.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 3));
            restoreBindings.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARRAYLENGTH));
            restoreBindings.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IF_ICMPGE, done));
            restoreBindings.add(new org.objectweb.asm.tree.LdcInsnNode(37074));
            restoreBindings.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, indexLocal));
            restoreBindings.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 3));
            restoreBindings.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ILOAD, indexLocal));
            restoreBindings.add(new org.objectweb.asm.tree.InsnNode(Opcodes.IALOAD));
            restoreBindings.add(new org.objectweb.asm.tree.MethodInsnNode(
                    Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL30C", "glBindBufferBase", "(III)V", false));
            restoreBindings.add(new org.objectweb.asm.tree.IincInsnNode(indexLocal, 1));
            restoreBindings.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.GOTO, loop));
            restoreBindings.add(done);
            org.objectweb.asm.tree.InsnList beforeRelease = new org.objectweb.asm.tree.InsnList();
            appendSuppressedCleanup(method, beforeRelease, originalLocal, cleanupLocal, restoreBindings);
            method.instructions.insertBefore(worldLoad, beforeRelease);

            org.objectweb.asm.tree.InsnList release = new org.objectweb.asm.tree.InsnList();
            release.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            release.add(new org.objectweb.asm.tree.MethodInsnNode(
                    Opcodes.INVOKEVIRTUAL,
                    "me/cortex/voxy/common/world/WorldEngine",
                    "releaseRef",
                    "()V",
                    false));
            org.objectweb.asm.tree.InsnList beforeRethrow = new org.objectweb.asm.tree.InsnList();
            appendSuppressedCleanup(method, beforeRethrow, originalLocal, cleanupLocal, release);
            method.instructions.insertBefore(worldLoad, beforeRethrow);
            method.instructions.remove(worldLoad);
            method.instructions.remove(releaseRef);

            patched++;
        }
        if (patched != 1) throw new IllegalStateException("Unsupported Voxy renderer constructor count: " + patched);

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void appendSuppressedCleanup(
            org.objectweb.asm.tree.MethodNode method,
            org.objectweb.asm.tree.InsnList destination,
            int primaryLocal,
            int cleanupLocal,
            org.objectweb.asm.tree.InsnList cleanup
    ) {
        org.objectweb.asm.tree.LabelNode start = new org.objectweb.asm.tree.LabelNode();
        org.objectweb.asm.tree.LabelNode end = new org.objectweb.asm.tree.LabelNode();
        org.objectweb.asm.tree.LabelNode handler = new org.objectweb.asm.tree.LabelNode();
        org.objectweb.asm.tree.LabelNode done = new org.objectweb.asm.tree.LabelNode();
        org.objectweb.asm.tree.LabelNode sameThrowable = new org.objectweb.asm.tree.LabelNode();
        destination.add(start);
        destination.add(cleanup);
        destination.add(end);
        destination.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.GOTO, done));
        destination.add(handler);
        destination.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ASTORE, cleanupLocal));
        destination.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, cleanupLocal));
        destination.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, primaryLocal));
        destination.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IF_ACMPEQ, sameThrowable));
        destination.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, primaryLocal));
        destination.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, cleanupLocal));
        destination.add(new org.objectweb.asm.tree.MethodInsnNode(
                Opcodes.INVOKEVIRTUAL, "java/lang/Throwable", "addSuppressed", "(Ljava/lang/Throwable;)V", false));
        destination.add(sameThrowable);
        destination.add(done);
        method.tryCatchBlocks.add(new org.objectweb.asm.tree.TryCatchBlockNode(start, end, handler, "java/lang/Throwable"));
    }

    private static byte[] patchVoxyRenderSystemWorkDrain(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_SYSTEM)) return input;

        int[] patched = new int[1];
        int[] renderEntries = new int[1];
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("renderOpaque")
                        && descriptor.equals("(Lme/cortex/voxy/client/core/rendering/Viewport;)V")) {
                    renderEntries[0]++;
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxy/fog/RoxyVoxyFogPatch", "beginFrameTerrainFog", "()V", false);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(
                                    Opcodes.GETFIELD,
                                    VOXY_RENDER_SYSTEM,
                                    "nodeManager",
                                    "L" + VOXY_ASYNC_NODE_MANAGER + ";"
                            );
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    "me/cortex/voxy/client/core/util/IrisUtil",
                                    "irisShaderPackEnabled",
                                    "()Z",
                                    false
                            );
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    "me/cortex/voxy/client/core/util/IrisUtil",
                                    "irisShadowActive",
                                    "()Z",
                                    false
                            );
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxy/render/RoxyVoxyWorkDrain",
                                    "beginRender",
                                    "(Ljava/lang/Object;ZZ)V",
                                    false
                            );
                        }
                    };
                }
                if (!name.equals("frexStillHasWork") || !descriptor.equals("()Z")) return method;
                patched[0]++;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        Label noWork = new Label();
                        super.visitFieldInsn(
                                Opcodes.GETSTATIC,
                                "me/cortex/voxy/client/core/rendering/util/DownloadStream",
                                "INSTANCE",
                                "Lme/cortex/voxy/client/core/rendering/util/DownloadStream;"
                        );
                        super.visitMethodInsn(
                                Opcodes.INVOKEVIRTUAL,
                                "me/cortex/voxy/client/core/rendering/util/DownloadStream",
                                "tick",
                                "()V",
                                false
                        );
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitFieldInsn(
                                Opcodes.GETFIELD,
                                VOXY_RENDER_SYSTEM,
                                "nodeManager",
                                "L" + VOXY_ASYNC_NODE_MANAGER + ";"
                        );
                        super.visitInsn(Opcodes.DUP);
                        super.visitMethodInsn(
                                Opcodes.INVOKEVIRTUAL,
                                VOXY_ASYNC_NODE_MANAGER,
                                "hasWork",
                                "()Z",
                                false
                        );
                        super.visitMethodInsn(
                                Opcodes.INVOKESTATIC,
                                "net/rasanovum/roxy/render/RoxyVoxyWorkDrain",
                                "shouldRun",
                                "(Ljava/lang/Object;Z)Z",
                                false
                        );
                        super.visitJumpInsn(Opcodes.IFEQ, noWork);
                        super.visitFieldInsn(
                                Opcodes.GETSTATIC,
                                "me/cortex/voxy/client/core/rendering/util/UploadStream",
                                "INSTANCE",
                                "Lme/cortex/voxy/client/core/rendering/util/UploadStream;"
                        );
                        super.visitMethodInsn(
                                Opcodes.INVOKEVIRTUAL,
                                "me/cortex/voxy/client/core/rendering/util/UploadStream",
                                "tick",
                                "()V",
                                false
                        );
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11", "glFlush", "()V", false);
                        super.visitInsn(Opcodes.ICONST_1);
                        super.visitInsn(Opcodes.IRETURN);
                        super.visitLabel(noWork);
                        super.visitInsn(Opcodes.ICONST_0);
                        super.visitInsn(Opcodes.IRETURN);
                    }
                };
            }
        }, 0);
        if (patched[0] != 1 || renderEntries[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy render-system work drain");
        }
        return writer.toByteArray();
    }



    private static byte[] patchVoxyDepthClearState(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/core/AbstractRenderPipeline")) return input;
        int[] matches = {0};
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("initDepthStencil") || !descriptor.equals("(IIIIII)V")) return method;
                matches[0]++;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override public void visitCode() {
                        super.visitCode();
                        super.visitInsn(Opcodes.ICONST_1);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11C", "glDepthMask", "(Z)V", false);
                        super.visitIntInsn(Opcodes.SIPUSH, 255);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11C", "glStencilMask", "(I)V", false);
                    }
                };
            }
        }, 0);
        if (matches[0] != 1) throw new IllegalStateException("Unsupported Voxy depth/stencil initialization");
        return writer.toByteArray();
    }

    private static byte[] patchVoxyVisibleChunkBounds(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_CHUNK_BOUND_RENDERER)) return input;
        String helper = "net/rasanovum/roxyhost/RoxyChunkBoundaryMask";
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] matches = new int[2];
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("<init>")) return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override public void visitInsn(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitTypeInsn(Opcodes.NEW, helper);
                            super.visitInsn(Opcodes.DUP);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(Opcodes.INVOKESPECIAL, helper, "<init>", "(Ljava/lang/Object;)V", false);
                            super.visitFieldInsn(Opcodes.PUTFIELD, VOXY_CHUNK_BOUND_RENDERER, "roxy$visibleMask", "L" + helper + ";");
                            matches[0]++;
                        }
                        super.visitInsn(opcode);
                    }
                };
                if (name.equals("render") && descriptor.equals("(L" + VOXY_VIEWPORT + ";)V")) return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override public void visitCode() {
                        super.visitCode();
                        super.visitInsn(Opcodes.ICONST_1);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11C", "glDepthMask", "(Z)V", false);
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitFieldInsn(Opcodes.GETFIELD, VOXY_CHUNK_BOUND_RENDERER, "roxy$visibleMask", "L" + helper + ";");
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, helper, "sync", "(Ljava/lang/Object;)V", false);
                        matches[1]++;
                    }
                };
                return method;
            }
            @Override public void visitEnd() {
                super.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "roxy$visibleMask", "L" + helper + ";", null, null).visitEnd();
                super.visitEnd();
            }
        }, 0);
        if (matches[0] != 1 || matches[1] != 1) throw new IllegalStateException("Unsupported Voxy chunk boundary renderer");
        return writer.toByteArray();
    }

    private static byte[] patchVoxyChunkBoundReset(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_CHUNK_BOUND_RENDERER)) return input;

        int[] methodMatches = new int[1];
        int[] queueClears = new int[1];
        int[] removeMatches = new int[1];
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("removeSection") && descriptor.equals("(J)V")) {
                    removeMatches[0]++;
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            Label checkMap = new Label();
                            Label done = new Label();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(
                                    Opcodes.GETFIELD,
                                    VOXY_CHUNK_BOUND_RENDERER,
                                    "addQueue",
                                    "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;"
                            );
                            super.visitVarInsn(Opcodes.LLOAD, 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    "it/unimi/dsi/fastutil/longs/LongOpenHashSet",
                                    "remove",
                                    "(J)Z",
                                    false
                            );
                            super.visitJumpInsn(Opcodes.IFEQ, checkMap);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(checkMap);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(
                                    Opcodes.GETFIELD,
                                    VOXY_CHUNK_BOUND_RENDERER,
                                    "chunk2idx",
                                    "Lit/unimi/dsi/fastutil/longs/Long2IntOpenHashMap;"
                            );
                            super.visitVarInsn(Opcodes.LLOAD, 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    "it/unimi/dsi/fastutil/longs/Long2IntOpenHashMap",
                                    "containsKey",
                                    "(J)Z",
                                    false
                            );
                            super.visitJumpInsn(Opcodes.IFEQ, done);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(
                                    Opcodes.GETFIELD,
                                    VOXY_CHUNK_BOUND_RENDERER,
                                    "remQueue",
                                    "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;"
                            );
                            super.visitVarInsn(Opcodes.LLOAD, 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    "it/unimi/dsi/fastutil/longs/LongOpenHashSet",
                                    "add",
                                    "(J)Z",
                                    false
                            );
                            super.visitInsn(Opcodes.POP);
                            super.visitLabel(done);
                            super.visitInsn(Opcodes.RETURN);
                        }
                    };
                }
                if (!name.equals("reset") || !descriptor.equals("()V")) return method;
                methodMatches[0]++;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitMethodInsn(
                            int opcode,
                            String owner,
                            String methodName,
                            String methodDescriptor,
                            boolean isInterface
                    ) {
                        super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("it/unimi/dsi/fastutil/longs/Long2IntOpenHashMap")
                                && methodName.equals("clear")
                                && methodDescriptor.equals("()V")) {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(
                                    Opcodes.GETFIELD,
                                    VOXY_CHUNK_BOUND_RENDERER,
                                    "remQueue",
                                    "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;"
                            );
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    "it/unimi/dsi/fastutil/longs/LongOpenHashSet",
                                    "clear",
                                    "()V",
                                    false
                            );
                            queueClears[0]++;
                        }
                    }
                };
            }
        }, 0);
        if (methodMatches[0] != 1 || queueClears[0] != 1 || removeMatches[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy chunk-bound reset");
        }
        return writer.toByteArray();
    }

    private static byte[] patchVoxyLevelRendererLifecycle(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_LEVEL_RENDERER_MIXIN)) return input;

        int[] reloadOrderPatched = new int[1];
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("voxy$reloadVoxyRenderer")
                        && descriptor.equals("(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                            AnnotationVisitor annotation = super.visitAnnotation(annotationDescriptor, visible);
                            if (!annotationDescriptor.equals(INJECT)) return annotation;
                            return new AnnotationVisitor(Opcodes.ASM9, annotation) {
                                @Override
                                public void visit(String key, Object value) {
                                    if (key.equals("order") && value instanceof Integer order && order == 900) {
                                        reloadOrderPatched[0]++;
                                        super.visit(key, 1100);
                                    } else {
                                        super.visit(key, value);
                                    }
                                }
                            };
                        }

                        @Override
                        public void visitCode() {
                            super.visitCode();
                            Label original = new Label();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    ROXY_VOXY_RENDER_RELOAD_COMPAT,
                                    "deferVoxyReload",
                                    "(Ljava/lang/Object;)Z",
                                    false
                            );
                            super.visitJumpInsn(Opcodes.IFEQ, original);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(original);
                        }
                    };
                }
                if (!name.equals("voxy$captureSetWorld") || !descriptor.endsWith(")V")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(
                                Opcodes.INVOKESTATIC,
                                VOXY_RENDER_COMPAT,
                                "observeWorld",
                                "(Ljava/lang/Object;)V",
                                false
                        );
                    }
                };
            }
        }, 0);
        if (reloadOrderPatched[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy MixinLevelRenderer reload injection order");
        }
        return writer.toByteArray();
    }

    private static byte[] patchVoxyCommandsReload(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_COMMANDS)) return input;

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("reloadInstance") || !descriptor.endsWith(")I")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    private boolean prepared;
                    private boolean immediateReloadPatched;

                    @Override
                    public void visitMethodInsn(
                            int opcode,
                            String owner,
                            String methodName,
                            String methodDescriptor,
                            boolean isInterface
                    ) {
                        if (!immediateReloadPatched
                                && opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(MINECRAFT_LEVEL_RENDERER)
                                && methodName.equals("allChanged")
                                && methodDescriptor.equals("()V")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    ROXY_VOXY_RENDER_RELOAD_COMPAT,
                                    "invokeImmediateVoxyReload",
                                    "(Ljava/lang/Object;)V",
                                    false
                            );
                            immediateReloadPatched = true;
                            return;
                        }
                        if (!prepared
                                && opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals(VOXY_RENDER_SYSTEM_BRIDGE)
                                && methodName.equals("voxy$shutdownRenderer")
                                && methodDescriptor.equals("()V")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "prepareFullInstanceReload",
                                    "()V",
                                    false
                            );
                            prepared = true;
                        }
                        super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyRenderSystemViewport(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_SYSTEM)) return input;

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visitEnd() {
                MethodVisitor method = visitMethod(
                        Opcodes.ACC_PUBLIC,
                        "setupViewport",
                        VOXY_SETUP_VIEWPORT_1_21_1,
                        null,
                        null
                );
                addCompatibleSetupViewport(method);
                super.visitEnd();
            }

            private void addCompatibleSetupViewport(MethodVisitor method) {
                String viewportDescriptor = "()L" + VOXY_VIEWPORT + ";";
                String matrixDescriptor = "()Lrepack/joml/Matrix4f;";
                String rawViewport = "L" + VOXY_VIEWPORT + ";";
                Label viewportReady = new Label();
                Label noFrameAdvance = new Label();

                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_RENDER_SYSTEM, "getViewport", viewportDescriptor, false);
                method.visitVarInsn(Opcodes.ASTORE, 8);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitJumpInsn(Opcodes.IFNONNULL, viewportReady);
                method.visitInsn(Opcodes.ACONST_NULL);
                method.visitInsn(Opcodes.ARETURN);

                method.visitLabel(viewportReady);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(
                        Opcodes.GETFIELD,
                        VOXY_RENDER_SYSTEM,
                        "properties",
                        "L" + VOXY_RENDER_PROPERTIES + ";"
                );
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        SODIUM_CHUNK_RENDER_MATRICES,
                        "projection",
                        matrixDescriptor,
                        false
                );
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyMatrixBridge", "convert", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                method.visitTypeInsn(Opcodes.CHECKCAST, "org/joml/Matrix4f");
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        VOXY_RENDER_SYSTEM,
                        "computeProjectionMat",
                        "(L" + VOXY_RENDER_PROPERTIES + ";Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;",
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 9);

                method.visitInsn(Opcodes.ICONST_4);
                method.visitIntInsn(Opcodes.NEWARRAY, Opcodes.T_INT);
                method.visitVarInsn(Opcodes.ASTORE, 10);
                method.visitIntInsn(Opcodes.SIPUSH, 2978);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "org/lwjgl/opengl/GL11",
                        "glGetIntegerv",
                        "(I[I)V",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitInsn(Opcodes.ICONST_2);
                method.visitInsn(Opcodes.IALOAD);
                method.visitVarInsn(Opcodes.ISTORE, 11);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitInsn(Opcodes.ICONST_3);
                method.visitInsn(Opcodes.IALOAD);
                method.visitVarInsn(Opcodes.ISTORE, 12);

                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(
                        Opcodes.GETFIELD,
                        VOXY_RENDER_SYSTEM,
                        "pipeline",
                        "Lme/cortex/voxy/client/core/AbstractRenderPipeline;"
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "me/cortex/voxy/client/core/AbstractRenderPipeline",
                        "getRenderScalingFactor",
                        "()[F",
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 13);
                Label noScaling = new Label();
                method.visitVarInsn(Opcodes.ALOAD, 13);
                method.visitJumpInsn(Opcodes.IFNULL, noScaling);
                method.visitVarInsn(Opcodes.ILOAD, 11);
                method.visitInsn(Opcodes.I2F);
                method.visitVarInsn(Opcodes.ALOAD, 13);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitInsn(Opcodes.FALOAD);
                method.visitInsn(Opcodes.FMUL);
                method.visitInsn(Opcodes.F2I);
                method.visitVarInsn(Opcodes.ISTORE, 11);
                method.visitVarInsn(Opcodes.ILOAD, 12);
                method.visitInsn(Opcodes.I2F);
                method.visitVarInsn(Opcodes.ALOAD, 13);
                method.visitInsn(Opcodes.ICONST_1);
                method.visitInsn(Opcodes.FALOAD);
                method.visitInsn(Opcodes.FMUL);
                method.visitInsn(Opcodes.F2I);
                method.visitVarInsn(Opcodes.ISTORE, 12);
                method.visitLabel(noScaling);

                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        SODIUM_CHUNK_RENDER_MATRICES,
                        "projection",
                        matrixDescriptor,
                        false
                );
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyMatrixBridge", "convert", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                method.visitTypeInsn(Opcodes.CHECKCAST, "org/joml/Matrix4f");
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_VIEWPORT,
                        "setVanillaProjection",
                        "(Lorg/joml/Matrix4fc;)L" + VOXY_VIEWPORT + ";",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 9);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_VIEWPORT,
                        "setProjection",
                        "(Lorg/joml/Matrix4f;)L" + VOXY_VIEWPORT + ";",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitTypeInsn(Opcodes.NEW, "org/joml/Matrix4f");
                method.visitInsn(Opcodes.DUP);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        SODIUM_CHUNK_RENDER_MATRICES,
                        "modelView",
                        matrixDescriptor,
                        false
                );
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyMatrixBridge", "convert", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                method.visitTypeInsn(Opcodes.CHECKCAST, "org/joml/Matrix4f");
                method.visitMethodInsn(
                        Opcodes.INVOKESPECIAL,
                        "org/joml/Matrix4f",
                        "<init>",
                        "(Lorg/joml/Matrix4fc;)V",
                        false
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_VIEWPORT,
                        "setModelView",
                        "(Lorg/joml/Matrix4fc;)L" + VOXY_VIEWPORT + ";",
                        false
                );
                method.visitVarInsn(Opcodes.DLOAD, 2);
                method.visitVarInsn(Opcodes.DLOAD, 4);
                method.visitVarInsn(Opcodes.DLOAD, 6);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_VIEWPORT,
                        "setCamera",
                        "(DDD)L" + VOXY_VIEWPORT + ";",
                        false
                );
                method.visitVarInsn(Opcodes.ILOAD, 11);
                method.visitVarInsn(Opcodes.ILOAD, 12);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_VIEWPORT,
                        "setScreenSize",
                        "(II)L" + VOXY_VIEWPORT + ";",
                        false
                );
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        SODIUM_FOG_PARAMETERS,
                        "current",
                        "()L" + SODIUM_FOG_PARAMETERS + ";",
                        false
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_VIEWPORT,
                        "setFogParameters",
                        "(L" + SODIUM_FOG_PARAMETERS + ";)L" + VOXY_VIEWPORT + ";",
                        false
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_VIEWPORT,
                        "update",
                        viewportDescriptor,
                        false
                );
                method.visitInsn(Opcodes.POP);

                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "me/cortex/voxy/client/VoxyClient",
                        "getOcclusionDebugState",
                        "()I",
                        false
                );
                method.visitJumpInsn(Opcodes.IFNE, noFrameAdvance);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitInsn(Opcodes.DUP);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_VIEWPORT, "frameId", "I");
                method.visitInsn(Opcodes.ICONST_1);
                method.visitInsn(Opcodes.IADD);
                method.visitFieldInsn(Opcodes.PUTFIELD, VOXY_VIEWPORT, "frameId", "I");
                method.visitLabel(noFrameAdvance);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitInsn(Opcodes.ARETURN);
                method.visitMaxs(8, 14);
                method.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyDefaultChunkRenderer(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_DEFAULT_CHUNK_RENDERER)) return input;

        String matrices = "L" + SODIUM_CHUNK_RENDER_MATRICES + ";";
        String commandList = "Lnet/caffeinemc/mods/sodium/client/gl/device/CommandList;";
        String renderLists = "Lnet/caffeinemc/mods/sodium/client/render/chunk/lists/ChunkRenderListIterable;";
        String renderPass = "L" + SODIUM_TERRAIN_RENDER_PASS + ";";
        String camera = "L" + SODIUM_CAMERA_TRANSFORM + ";";
        String callbackInfo = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
        String handlerDescriptor = "(" + matrices + commandList + renderLists + renderPass + camera + callbackInfo + ")V";
        String doRenderDescriptor = "(" + matrices + renderPass + camera + ")V";

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (name.equals("voxy$cancelThingie") && descriptor.contains("FogParameters")) {
                    MethodVisitor method = super.visitMethod(access, name, handlerDescriptor, null, exceptions);
                    addCancelHandler(method, access);
                    return null;
                }
                if (name.equals("voxy$injectRender") && descriptor.contains("FogParameters")) {
                    MethodVisitor method = super.visitMethod(access, name, handlerDescriptor, null, exceptions);
                    addRenderHandler(method);
                    return null;
                }
                if (name.equals("doRender") && descriptor.contains("FogParameters")) {
                    MethodVisitor method = super.visitMethod(access, name, doRenderDescriptor, null, exceptions);
                    addDoRender(method);
                    return null;
                }
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }

            private void addCancelHandler(MethodVisitor method, int access) {
                addHeadInjectAnnotation(method, true);
                Label done = new Label();
                method.visitCode();
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "me/cortex/voxy/client/core/util/IrisUtil",
                        "irisShadowActive",
                        "()Z",
                        false
                );
                method.visitJumpInsn(Opcodes.IFNE, done);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "me/cortex/voxy/client/VoxyClient",
                        "disableSodiumChunkRender",
                        "()Z",
                        false
                );
                method.visitJumpInsn(Opcodes.IFEQ, done);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(
                        Opcodes.INVOKESPECIAL,
                        "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer",
                        "begin",
                        "(" + renderPass + ")V",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_DEFAULT_CHUNK_RENDERER, "doRender", doRenderDescriptor, false);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(
                        Opcodes.INVOKESPECIAL,
                        "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer",
                        "end",
                        "()V",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 6);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "org/spongepowered/asm/mixin/injection/callback/CallbackInfo",
                        "cancel",
                        "()V",
                        false
                );
                method.visitLabel(done);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(5, 8);
                method.visitEnd();
            }

            private void addRenderHandler(MethodVisitor method) {
                addInvokeEndInjectAnnotation(method);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_DEFAULT_CHUNK_RENDERER, "doRender", doRenderDescriptor, false);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(4, 8);
                method.visitEnd();
            }

            private void addDoRender(MethodVisitor method) {
                method.visitAnnotation("Lorg/spongepowered/asm/mixin/Unique;", true).visitEnd();
                Label done = new Label();
                Label useCurrentViewport = new Label();
                Label render = new Label();
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitFieldInsn(
                        Opcodes.GETSTATIC,
                        "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses",
                        "CUTOUT",
                        renderPass
                );
                method.visitJumpInsn(Opcodes.IF_ACMPNE, done);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "me/cortex/voxy/client/core/util/IrisUtil",
                        "irisShadowActive",
                        "()Z",
                        false
                );
                method.visitJumpInsn(Opcodes.IFNE, done);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        MINECRAFT,
                        "getInstance",
                        "()L" + MINECRAFT + ";",
                        false
                );
                method.visitFieldInsn(
                        Opcodes.GETFIELD,
                        MINECRAFT,
                        "levelRenderer",
                        "Lnet/minecraft/client/renderer/LevelRenderer;"
                );
                method.visitTypeInsn(Opcodes.CHECKCAST, "me/cortex/voxy/client/core/IGetVoxyRenderSystem");
                method.visitMethodInsn(
                        Opcodes.INVOKEINTERFACE,
                        "me/cortex/voxy/client/core/IGetVoxyRenderSystem",
                        "voxy$getRenderSystem",
                        "()L" + VOXY_RENDER_SYSTEM + ";",
                        true
                );
                method.visitVarInsn(Opcodes.ASTORE, 4);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitJumpInsn(Opcodes.IFNULL, done);
                method.visitInsn(Opcodes.ACONST_NULL);
                method.visitVarInsn(Opcodes.ASTORE, 5);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/compat/RoxyIrisViewportCompat",
                        "consumeCapturedViewport",
                        "()Z",
                        false
                );
                method.visitJumpInsn(Opcodes.IFEQ, useCurrentViewport);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_RENDER_SYSTEM,
                        "getViewport",
                        "()L" + VOXY_VIEWPORT + ";",
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 5);
                method.visitJumpInsn(Opcodes.GOTO, render);
                method.visitLabel(useCurrentViewport);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                for (String axis : new String[]{"X", "Y", "Z"}) {
                    method.visitVarInsn(Opcodes.ALOAD, 3);
                    method.visitFieldInsn(Opcodes.GETFIELD, SODIUM_CAMERA_TRANSFORM, "block" + axis, "I");
                    method.visitInsn(Opcodes.I2D);
                    method.visitVarInsn(Opcodes.ALOAD, 3);
                    method.visitFieldInsn(Opcodes.GETFIELD, SODIUM_CAMERA_TRANSFORM, "delta" + axis, "F");
                    method.visitInsn(Opcodes.F2D);
                    method.visitInsn(Opcodes.DADD);
                }
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_RENDER_SYSTEM,
                        "setupViewport",
                        VOXY_SETUP_VIEWPORT_1_21_1,
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 5);
                method.visitLabel(render);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyFramebufferBridge",
                        "prepareVoxySource",
                        "()J",
                        false
                );
                method.visitVarInsn(Opcodes.LSTORE, 6);
                Label sourceReady = new Label();
                method.visitVarInsn(Opcodes.LLOAD, 6);
                method.visitInsn(Opcodes.L2I);
                method.visitJumpInsn(Opcodes.IFNE, sourceReady);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        MINECRAFT,
                        "getInstance",
                        "()L" + MINECRAFT + ";",
                        false
                );
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        MINECRAFT,
                        "getMainRenderTarget",
                        "()Lcom/mojang/blaze3d/pipeline/RenderTarget;",
                        false
                );
                method.visitInsn(Opcodes.ICONST_0);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "com/mojang/blaze3d/pipeline/RenderTarget",
                        "bindWrite",
                        "(Z)V",
                        false
                );
                method.visitLabel(sourceReady);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyFramebufferBridge",
                        "useMainColorAttachment",
                        "()V",
                        false
                );
                Label renderStart = new Label();
                Label renderEnd = new Label();
                Label renderFailed = new Label();
                Label renderDone = new Label();
                method.visitTryCatchBlock(renderStart, renderEnd, renderFailed, null);
                method.visitLabel(renderStart);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_RENDER_SYSTEM,
                        "renderOpaque",
                        "(L" + VOXY_VIEWPORT + ";)V",
                        false
                );
                method.visitLabel(renderEnd);
                method.visitVarInsn(Opcodes.LLOAD, 6);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyFramebufferBridge",
                        "restoreFramebuffer",
                        "(J)V",
                        false
                );
                method.visitJumpInsn(Opcodes.GOTO, renderDone);
                method.visitLabel(renderFailed);
                method.visitVarInsn(Opcodes.ASTORE, 8);
                method.visitVarInsn(Opcodes.LLOAD, 6);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyFramebufferBridge",
                        "restoreFramebuffer",
                        "(J)V",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitInsn(Opcodes.ATHROW);
                method.visitLabel(renderDone);
                method.visitLabel(done);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(10, 9);
                method.visitEnd();
            }

            private void addHeadInjectAnnotation(MethodVisitor method, boolean cancellable) {
                AnnotationVisitor inject = method.visitAnnotation(INJECT, true);
                AnnotationVisitor methods = inject.visitArray("method");
                methods.visit(null, "render");
                methods.visitEnd();
                AnnotationVisitor at = inject.visitAnnotation("at", AT);
                at.visit("value", "HEAD");
                at.visitEnd();
                if (cancellable) inject.visit("cancellable", true);
                inject.visitEnd();
            }

            private void addInvokeEndInjectAnnotation(MethodVisitor method) {
                AnnotationVisitor inject = method.visitAnnotation(INJECT, true);
                AnnotationVisitor methods = inject.visitArray("method");
                methods.visit(null, "render");
                methods.visitEnd();
                AnnotationVisitor at = inject.visitAnnotation("at", AT);
                at.visit("value", "INVOKE");
                at.visit(
                        "target",
                        "Lnet/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer;end()V"
                );
                at.visitEnum("shift", "Lorg/spongepowered/asm/mixin/injection/At$Shift;", "BEFORE");
                at.visitEnd();
                inject.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyPalettedContainerFactory(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_WORLD_IMPORTER)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitMethodInsn(
                            int opcode,
                            String owner,
                            String methodName,
                            String methodDescriptor,
                            boolean isInterface
                    ) {
                        if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals(VOXY_PALETTED_CONTAINER_FACTORY)
                                && methodName.equals("method_74159")
                                && methodDescriptor.equals(
                                "(Lnet/minecraft/core/RegistryAccess;)L" + VOXY_PALETTED_CONTAINER_FACTORY + ";")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_PALETTED_CONTAINER_FACTORY_COMPAT,
                                    "create",
                                    "(Lnet/minecraft/core/RegistryAccess;)L" + VOXY_PALETTED_CONTAINER_FACTORY_COMPAT + ";",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(VOXY_PALETTED_CONTAINER_FACTORY)
                                && methodName.equals("comp_4790")
                                && methodDescriptor.equals("()Lcom/mojang/serialization/Codec;")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    VOXY_PALETTED_CONTAINER_FACTORY_COMPAT,
                                    "biomeContainerCodec",
                                    methodDescriptor,
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(VOXY_PALETTED_CONTAINER_FACTORY)
                                && methodName.equals("comp_4787")
                                && methodDescriptor.equals("()Lcom/mojang/serialization/Codec;")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    VOXY_PALETTED_CONTAINER_FACTORY_COMPAT,
                                    "blockStatesContainerCodec",
                                    methodDescriptor,
                                    false
                            );
                        } else {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        }
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyStoredStateDataFix(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/common/world/other/Mapper$StateEntry")) return input;
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] patched = {0};
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("deserialize")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEINTERFACE && owner.equals("com/mojang/datafixers/DataFixer")
                                && name.equals("update") && descriptor.equals("(Lcom/mojang/datafixers/DSL$TypeReference;Lcom/mojang/serialization/Dynamic;II)Lcom/mojang/serialization/Dynamic;")) {
                            super.visitInsn(Opcodes.SWAP);
                            super.visitIntInsn(Opcodes.BIPUSH, 100);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Math", "max", "(II)I", false);
                            super.visitInsn(Opcodes.SWAP);
                            patched[0]++;
                        }
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    }
                };
            }
        }, 0);
        if (patched[0] != 1) throw new IllegalStateException("Unsupported Voxy cached block-state data fixer");
        return writer.toByteArray();
    }

    private static byte[] patchVoxyWorldImporterDefaultBiomeProvider(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_WORLD_IMPORTER)) return input;

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("<init>")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    private int providerConstructionStage;

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        if (opcode == Opcodes.NEW && type.equals(VOXY_DEFAULT_BIOME_PROVIDER)) {
                            providerConstructionStage = 1;
                            return;
                        }
                        super.visitTypeInsn(opcode, type);
                    }

                    @Override
                    public void visitInsn(int opcode) {
                        if (providerConstructionStage == 1 && opcode == Opcodes.DUP) {
                            providerConstructionStage = 2;
                            return;
                        }
                        super.visitInsn(opcode);
                    }

                    @Override
                    public void visitVarInsn(int opcode, int variable) {
                        if (providerConstructionStage == 2
                                && opcode == Opcodes.ALOAD
                                && variable == 0) {
                            providerConstructionStage = 3;
                            return;
                        }
                        super.visitVarInsn(opcode, variable);
                    }

                    @Override
                    public void visitMethodInsn(
                            int opcode,
                            String owner,
                            String methodName,
                            String methodDescriptor,
                            boolean isInterface
                    ) {
                        if (providerConstructionStage == 3
                                && opcode == Opcodes.INVOKESPECIAL
                                && owner.equals(VOXY_DEFAULT_BIOME_PROVIDER)
                                && methodName.equals("<init>")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_IMPORT_COMPAT,
                                    "createDefaultBiomeProvider",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;",
                                    false
                            );
                            super.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/world/level/chunk/PalettedContainerRO");
                            providerConstructionStage = 0;
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyWorldCallback(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_WORLD_MIXIN)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private int callbackAccess;
            private boolean callbackFound;

            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals(VOXY_WORLD_CALLBACK)
                        || !descriptor.equals(VOXY_WORLD_CALLBACK_1_21_11)) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }

                callbackFound = true;
                callbackAccess = access;
                MethodVisitor original = super.visitMethod(
                        access,
                        VOXY_WORLD_CALLBACK_ORIGINAL,
                        descriptor,
                        signature,
                        exceptions
                );
                return new MethodVisitor(Opcodes.ASM9, original) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
                        if (annotation.equals(INJECT)) return null;
                        return super.visitAnnotation(annotation, visible);
                    }
                };
            }

            @Override
            public void visitEnd() {
                if (callbackFound) {
                    addWorldCallbackBridge(this, callbackAccess);
                }
                super.visitEnd();
            }

            private void addWorldCallbackBridge(ClassVisitor visitor, int access) {
                MethodVisitor method = visitor.visitMethod(
                        access,
                        VOXY_WORLD_CALLBACK,
                        VOXY_WORLD_CALLBACK_1_21_1,
                        null,
                        null
                );
                AnnotationVisitor inject = method.visitAnnotation(INJECT, true);
                AnnotationVisitor methods = inject.visitArray("method");
                methods.visit(null, "<init>");
                methods.visitEnd();
                AnnotationVisitor at = inject.visitAnnotation("at", AT);
                at.visit("value", "RETURN");
                at.visitEnd();
                inject.visitEnd();

                boolean isStatic = (access & Opcodes.ACC_STATIC) != 0;
                int firstArgument = isStatic ? 0 : 1;
                int properties = firstArgument;
                int key = properties + 1;
                int dimensionEntry = key + 1;
                int isClient = dimensionEntry + 2;
                int debugWorld = isClient + 1;
                int seed = debugWorld + 1;
                int maxChainedNeighborUpdates = seed + 2;
                int callbackInfo = maxChainedNeighborUpdates + 1;

                method.visitCode();
                if (!isStatic) method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, properties);
                method.visitVarInsn(Opcodes.ALOAD, key);
                method.visitInsn(Opcodes.ACONST_NULL);
                method.visitVarInsn(Opcodes.ALOAD, dimensionEntry);
                method.visitVarInsn(Opcodes.ILOAD, isClient);
                method.visitVarInsn(Opcodes.ILOAD, debugWorld);
                method.visitVarInsn(Opcodes.LLOAD, seed);
                method.visitVarInsn(Opcodes.ILOAD, maxChainedNeighborUpdates);
                method.visitVarInsn(Opcodes.ALOAD, callbackInfo);
                method.visitMethodInsn(
                        isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL,
                        VOXY_WORLD_MIXIN,
                        VOXY_WORLD_CALLBACK_ORIGINAL,
                        VOXY_WORLD_CALLBACK_1_21_11,
                        false
                );
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(isStatic ? 11 : 12, callbackInfo + 1);
                method.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyNodeStore(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_NODE_STORE)) return input;

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("setNodeRequest") && descriptor.equals("(II)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) emitNodeStoreRequestMirror(this);
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (name.equals("markRequestInFlight") && descriptor.equals("(I)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitInsn(Opcodes.RETURN);
                        }
                    };
                }
                if (name.equals("unmarkRequestInFlight") && descriptor.equals("(I)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ILOAD, 1);
                            super.visitLdcInsn((1 << 19) - 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    VOXY_NODE_STORE,
                                    "setNodeRequest",
                                    "(II)V",
                                    false
                            );
                            super.visitInsn(Opcodes.RETURN);
                        }
                    };
                }
                if (name.equals("isNodeRequestInFlight") && descriptor.equals("(I)Z")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            Label clear = new Label();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ILOAD, 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    VOXY_NODE_STORE,
                                    "getNodeRequest",
                                    "(I)I",
                                    false
                            );
                            super.visitLdcInsn((1 << 19) - 1);
                            super.visitJumpInsn(Opcodes.IF_ICMPEQ, clear);
                            super.visitInsn(Opcodes.ICONST_1);
                            super.visitInsn(Opcodes.IRETURN);
                            super.visitLabel(clear);
                            super.visitInsn(Opcodes.ICONST_0);
                            super.visitInsn(Opcodes.IRETURN);
                        }
                    };
                }
                return method;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static void emitNodeStoreRequestMirror(MethodVisitor method) {
        Label clear = new Label();
        Label write = new Label();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ILOAD, 1);
        method.visitMethodInsn(
                Opcodes.INVOKESTATIC,
                VOXY_NODE_STORE,
                "id2idx",
                "(I)I",
                false
        );
        method.visitInsn(Opcodes.ICONST_1);
        method.visitInsn(Opcodes.IADD);
        method.visitVarInsn(Opcodes.ISTORE, 3);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitFieldInsn(Opcodes.GETFIELD, VOXY_NODE_STORE, "localNodeData", "[J");
        method.visitVarInsn(Opcodes.ILOAD, 3);
        method.visitInsn(Opcodes.LALOAD);
        method.visitVarInsn(Opcodes.LSTORE, 4);
        method.visitVarInsn(Opcodes.ILOAD, 2);
        method.visitLdcInsn((1 << 19) - 1);
        method.visitJumpInsn(Opcodes.IF_ICMPEQ, clear);
        method.visitVarInsn(Opcodes.LLOAD, 4);
        method.visitLdcInsn(Long.MIN_VALUE);
        method.visitInsn(Opcodes.LOR);
        method.visitVarInsn(Opcodes.LSTORE, 4);
        method.visitJumpInsn(Opcodes.GOTO, write);
        method.visitLabel(clear);
        method.visitVarInsn(Opcodes.LLOAD, 4);
        method.visitLdcInsn(Long.MAX_VALUE);
        method.visitInsn(Opcodes.LAND);
        method.visitVarInsn(Opcodes.LSTORE, 4);
        method.visitLabel(write);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitFieldInsn(Opcodes.GETFIELD, VOXY_NODE_STORE, "localNodeData", "[J");
        method.visitVarInsn(Opcodes.ILOAD, 3);
        method.visitVarInsn(Opcodes.LLOAD, 4);
        method.visitInsn(Opcodes.LASTORE);
    }

    private static byte[] patchVoxyAllocationList(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_ALLOCATION_LIST)) return input;

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private boolean hasGetOrNull;

            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (name.equals("getOrNull") && descriptor.equals("(I)Ljava/lang/Object;")) {
                    hasGetOrNull = true;
                }
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (!hasGetOrNull) {
                    MethodVisitor method = writer.visitMethod(
                            Opcodes.ACC_PUBLIC,
                            "getOrNull",
                            "(I)Ljava/lang/Object;",
                            null,
                            null
                    );
                    Label nullValue = new Label();
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ILOAD, 1);
                    method.visitJumpInsn(Opcodes.IFLT, nullValue);
                    method.visitVarInsn(Opcodes.ILOAD, 1);
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitFieldInsn(Opcodes.GETFIELD, VOXY_ALLOCATION_LIST, "objects", "[Ljava/lang/Object;");
                    method.visitInsn(Opcodes.ARRAYLENGTH);
                    method.visitJumpInsn(Opcodes.IF_ICMPGE, nullValue);
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitFieldInsn(
                            Opcodes.GETFIELD,
                            VOXY_ALLOCATION_LIST,
                            "bitSet",
                            "L" + VOXY_HIERARCHICAL_BIT_SET + ";"
                    );
                    method.visitVarInsn(Opcodes.ILOAD, 1);
                    method.visitMethodInsn(
                            Opcodes.INVOKEVIRTUAL,
                            VOXY_HIERARCHICAL_BIT_SET,
                            "isSet",
                            "(I)Z",
                            false
                    );
                    method.visitJumpInsn(Opcodes.IFEQ, nullValue);
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitFieldInsn(Opcodes.GETFIELD, VOXY_ALLOCATION_LIST, "objects", "[Ljava/lang/Object;");
                    method.visitVarInsn(Opcodes.ILOAD, 1);
                    method.visitInsn(Opcodes.AALOAD);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitLabel(nullValue);
                    method.visitInsn(Opcodes.ACONST_NULL);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                super.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyAsyncNodeManager(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_ASYNC_NODE_MANAGER)) return input;

        int[] publicationSignals = new int[1];
        int[] productionSignals = new int[1];
        int[] maintenanceChecks = new int[1];
        int[] gpuRequestCalls = new int[1];
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("run") && descriptor.equals("()V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        private boolean sawZero;
                        private boolean injected;
                        private boolean publicationPending;
                        private Label publicationSuccess;
                        private boolean workCounterDecremented;
                        private Label productionStart;

                        @Override
                        public void visitMethodInsn(
                                int opcode,
                                String owner,
                                String methodName,
                                String methodDescriptor,
                                boolean isInterface
                        ) {
                            if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals(VOXY_NODE_MANAGER)
                                    && methodName.equals("processRequest") && methodDescriptor.equals("(J)V")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT,
                                        "processGpuRequest", "(Ljava/lang/Object;J)V", false);
                                gpuRequestCalls[0]++;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            if (!injected && opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("java/util/concurrent/atomic/AtomicInteger")
                                    && methodName.equals("get") && methodDescriptor.equals("()I")) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT,
                                        "workOrMaintenance", "(Ljava/lang/Object;I)I", false);
                                maintenanceChecks[0]++;
                            }
                            if (opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("java/util/concurrent/atomic/AtomicInteger")
                                    && methodName.equals("addAndGet")
                                    && methodDescriptor.equals("(I)I")) {
                                workCounterDecremented = true;
                            }
                            if (opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("java/lang/invoke/VarHandle")
                                    && methodName.equals("compareAndSet")
                                    && methodDescriptor.endsWith("Lme/cortex/voxy/client/core/rendering/hierachical/AsyncNodeManager$SyncResults;)Z")) {
                                publicationPending = true;
                            }
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            sawZero = opcode == Opcodes.ICONST_0;
                            super.visitInsn(opcode);
                        }

                        @Override
                        public void visitVarInsn(int opcode, int variable) {
                            super.visitVarInsn(opcode, variable);
                            if (!injected && sawZero && opcode == Opcodes.ISTORE && variable == 1) {
                                injected = true;
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "processAsync",
                                        "(Ljava/lang/Object;)V",
                                        false
                                );
                            }
                            sawZero = false;
                        }

                        @Override
                        public void visitJumpInsn(int opcode, Label label) {
                            if (workCounterDecremented && opcode == Opcodes.IFNE && productionStart == null) {
                                productionStart = label;
                                workCounterDecremented = false;
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT,
                                        "shouldPublish", "(Ljava/lang/Object;I)Z", false);
                            }
                            if (publicationPending && opcode == Opcodes.IFNE) {
                                publicationPending = false;
                                publicationSuccess = label;
                            }
                            super.visitJumpInsn(opcode, label);
                        }

                        @Override
                        public void visitLabel(Label label) {
                            super.visitLabel(label);
                            if (label == productionStart) {
                                productionStart = null;
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        "net/rasanovum/roxy/render/RoxyVoxyWorkDrain",
                                        "beginProduction",
                                        "(Ljava/lang/Object;)V",
                                        false
                                );
                                productionSignals[0]++;
                            }
                            if (label != publicationSuccess) return;
                            publicationSuccess = null;
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxy/render/RoxyVoxyWorkDrain",
                                    "publishResult",
                                    "(Ljava/lang/Object;)V",
                                    false
                            );
                            publicationSignals[0]++;
                        }

                        @Override
                        public void visitEnd() {
                            if (!injected) {
                                throw new IllegalStateException("Unsupported Voxy AsyncNodeManager.run bytecode");
                            }
                            super.visitEnd();
                        }
                    };
                }
                return method;
            }
        }, 0);
        if (publicationSignals[0] != 1 || productionSignals[0] != 1
                || maintenanceChecks[0] != 2 || gpuRequestCalls[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy async result publication");
        }
        return writer.toByteArray();
    }

    private static byte[] patchVoxyTraversalRequestSubmission(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_HIERARCHICAL_OCCLUSION_TRAVERSER)) return input;

        int[] methodMatches = new int[1];
        int[] submissionSignals = new int[1];
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("forwardDownloadResult") || !descriptor.equals("(JJ)V")) return method;
                methodMatches[0]++;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitMethodInsn(
                            int opcode,
                            String owner,
                            String methodName,
                            String methodDescriptor,
                            boolean isInterface
                    ) {
                        super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(VOXY_ASYNC_NODE_MANAGER)
                                && methodName.equals("submitRequestBatch")
                                && methodDescriptor.equals("(Lme/cortex/voxy/common/util/MemoryBuffer;)V")) {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(
                                    Opcodes.GETFIELD,
                                    VOXY_HIERARCHICAL_OCCLUSION_TRAVERSER,
                                    "nodeManager",
                                    "L" + VOXY_ASYNC_NODE_MANAGER + ";"
                            );
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    "net/rasanovum/roxy/render/RoxyVoxyWorkDrain",
                                    "signalRequest",
                                    "(Ljava/lang/Object;)V",
                                    false
                            );
                            submissionSignals[0]++;
                        }
                    }
                };
            }
        }, 0);
        if (methodMatches[0] != 1 || submissionSignals[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy traversal request submission");
        }
        return writer.toByteArray();
    }

    private static byte[] patchVoxyNodeManagerRequests(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_NODE_MANAGER)) return input;

        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("processRequest") && descriptor.equals("(J)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        private boolean afterInFlightCheck;
                        private boolean mapGetPending;
                        private boolean requestMappingHooked;

                        @Override
                        public void visitMethodInsn(
                                int opcode,
                                String owner,
                                String methodName,
                                String methodDescriptor,
                                boolean isInterface
                        ) {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            if (opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals(FASTUTIL_LONG_INT_MAP)
                                    && methodName.equals("get")
                                    && methodDescriptor.equals("(J)I")
                                    && !requestMappingHooked) {
                                mapGetPending = true;
                            }
                            if (methodName.equals("isNodeRequestInFlight")
                                    && methodDescriptor.equals("(I)Z")) {
                                afterInFlightCheck = true;
                            }
                        }

                        @Override
                        public void visitVarInsn(int opcode, int variable) {
                            super.visitVarInsn(opcode, variable);
                            if (mapGetPending && opcode == Opcodes.ISTORE && variable == 3) {
                                mapGetPending = false;
                                requestMappingHooked = true;
                                Label continueRequest = new Label();
                                super.visitVarInsn(Opcodes.ILOAD, 3);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "isRequestEntry",
                                        "(I)Z",
                                        false
                                );
                                super.visitJumpInsn(Opcodes.IFEQ, continueRequest);
                                super.visitInsn(Opcodes.RETURN);
                                super.visitLabel(continueRequest);
                            }
                        }

                        @Override
                        public void visitJumpInsn(int opcode, Label label) {
                            if (afterInFlightCheck && opcode == Opcodes.IFEQ) {
                                afterInFlightCheck = false;
                                super.visitVarInsn(Opcodes.ISTORE, 10);
                                super.visitVarInsn(Opcodes.ILOAD, 10);
                                super.visitJumpInsn(Opcodes.IFEQ, label);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.LLOAD, 1);
                                super.visitVarInsn(Opcodes.ILOAD, 3);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "repairInFlightRequest",
                                        "(Ljava/lang/Object;JI)Z",
                                        false
                                );
                                super.visitJumpInsn(Opcodes.IFEQ, label);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.LLOAD, 1);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "defer",
                                        "(Ljava/lang/Object;J)V",
                                        false
                                );
                                super.visitInsn(Opcodes.RETURN);
                                return;
                            }
                            super.visitJumpInsn(opcode, label);
                        }
                    };
                }
                if (name.equals("finishRequest")
                        && descriptor.equals("(L" + VOXY_SINGLE_NODE_REQUEST + ";)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitMethodInsn(
                                        Opcodes.INVOKEVIRTUAL,
                                        VOXY_SINGLE_NODE_REQUEST,
                                        "getPosition",
                                        "()J",
                                        false
                                );
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "retry",
                                        "(Ljava/lang/Object;J)V",
                                        false
                                );
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (name.equals("finishRequest")
                        && descriptor.equals("(IL" + VOXY_NODE_CHILD_REQUEST + ";)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.ALOAD, 2);
                                super.visitMethodInsn(
                                        Opcodes.INVOKEVIRTUAL,
                                        VOXY_NODE_CHILD_REQUEST,
                                        "getPosition",
                                        "()J",
                                        false
                                );
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "retry",
                                        "(Ljava/lang/Object;J)V",
                                        false
                                );
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (name.equals("makeLeafChildRequest") && descriptor.equals("(I)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        private final Label start = new Label();
                        private final Label end = new Label();
                        private final Label handler = new Label();
                        private boolean requestPutPending;
                        private boolean childMapPutPending;
                        private boolean childPutPending;

                        @Override
                        public void visitCode() {
                            super.visitTryCatchBlock(start, end, handler, null);
                            super.visitCode();
                            super.visitLabel(start);
                        }

                        @Override
                        public void visitMethodInsn(
                                int opcode,
                                String owner,
                                String methodName,
                                String methodDescriptor,
                                boolean isInterface
                        ) {
                            flushChildMapPut();
                            if (owner.equals(VOXY_ALLOCATION_LIST)
                                    && methodName.equals("put")
                                    && methodDescriptor.equals("(Ljava/lang/Object;)I")) {
                                super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                                requestPutPending = true;
                                return;
                            }
                            if (owner.equals(FASTUTIL_LONG_INT_MAP)
                                    && methodName.equals("put")
                                    && methodDescriptor.equals("(JI)I")) {
                                childMapPutPending = true;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        }

                        @Override
                        public void visitVarInsn(int opcode, int variable) {
                            flushChildMapPut();
                            super.visitVarInsn(opcode, variable);
                            if (opcode == Opcodes.ISTORE && requestPutPending) {
                                requestPutPending = false;
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.LLOAD, 2);
                                super.visitVarInsn(Opcodes.ILOAD, 1);
                                super.visitVarInsn(Opcodes.ILOAD, variable);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "beginLeafRequest",
                                        "(Ljava/lang/Object;JII)V",
                                        false
                                );
                            }
                            if (opcode == Opcodes.ISTORE && childPutPending) {
                                childPutPending = false;
                                Label noRestore = new Label();
                                super.visitVarInsn(Opcodes.ILOAD, variable);
                                super.visitInsn(Opcodes.ICONST_M1);
                                super.visitJumpInsn(Opcodes.IF_ICMPEQ, noRestore);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(
                                        Opcodes.GETFIELD,
                                        VOXY_NODE_MANAGER,
                                        "activeSectionMap",
                                        "L" + FASTUTIL_LONG_INT_MAP + ";"
                                );
                                super.visitVarInsn(Opcodes.LLOAD, 8);
                                super.visitVarInsn(Opcodes.ILOAD, variable);
                                super.visitMethodInsn(
                                        Opcodes.INVOKEVIRTUAL,
                                        FASTUTIL_LONG_INT_MAP,
                                        "put",
                                        "(JI)I",
                                        false
                                );
                                super.visitInsn(Opcodes.POP);
                                super.visitLabel(noRestore);
                            }
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            flushChildMapPut();
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "completeLeafRequest",
                                        "(Ljava/lang/Object;)V",
                                        false
                                );
                            }
                            super.visitInsn(opcode);
                        }

                        private void flushChildMapPut() {
                            if (!childMapPutPending) return;
                            childMapPutPending = false;
                            childPutPending = true;
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    FASTUTIL_LONG_INT_MAP,
                                    "put",
                                    "(JI)I",
                                    false
                            );
                        }

                        @Override
                        public void visitMaxs(int maxStack, int maxLocals) {
                            super.visitLabel(end);
                            super.visitLabel(handler);
                            super.visitVarInsn(Opcodes.ASTORE, 12);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ILOAD, 1);
                            super.visitVarInsn(Opcodes.ALOAD, 12);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_REQUEST_COMPAT,
                                    "abortLeafRequest",
                                    "(Ljava/lang/Object;ILjava/lang/Throwable;)V",
                                    false
                            );
                            super.visitInsn(Opcodes.RETURN);
                            super.visitMaxs(0, 0);
                        }
                    };
                }
                if (name.equals("updateChildSectionsInner")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        private boolean childMapPutPending;

                        @Override
                        public void visitMethodInsn(
                                int opcode,
                                String owner,
                                String methodName,
                                String methodDescriptor,
                                boolean isInterface
                        ) {
                            flushChildMapPut();
                            if (owner.equals(FASTUTIL_LONG_INT_MAP)
                                    && methodName.equals("put")
                                    && methodDescriptor.equals("(JI)I")) {
                                childMapPutPending = true;
                                return;
                            }
                            if (owner.equals(VOXY_SECTION_WATCHER)
                                    && methodName.equals("watch")
                                    && methodDescriptor.equals("(JI)Z")) {
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "watchChild",
                                        "(Ljava/lang/Object;JI)Z",
                                        false
                                );
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            if (childMapPutPending && opcode == Opcodes.ICONST_M1) {
                                childMapPutPending = false;
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_REQUEST_COMPAT,
                                        "putChildMapping",
                                        "(Ljava/lang/Object;JI)I",
                                        false
                                );
                            } else {
                                flushChildMapPut();
                            }
                            super.visitInsn(opcode);
                        }

                        @Override
                        public void visitVarInsn(int opcode, int variable) {
                            flushChildMapPut();
                            super.visitVarInsn(opcode, variable);
                        }

                        @Override
                        public void visitJumpInsn(int opcode, Label label) {
                            flushChildMapPut();
                            super.visitJumpInsn(opcode, label);
                        }

                        @Override
                        public void visitEnd() {
                            flushChildMapPut();
                            super.visitEnd();
                        }

                        private void flushChildMapPut() {
                            if (!childMapPutPending) return;
                            childMapPutPending = false;
                            super.visitMethodInsn(
                                    Opcodes.INVOKEVIRTUAL,
                                    FASTUTIL_LONG_INT_MAP,
                                    "put",
                                    "(JI)I",
                                    false
                            );
                        }
                    };
                }
                if (name.equals("verifyNode")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.LLOAD, 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_REQUEST_COMPAT,
                                    "verifyNodeState",
                                    "(Ljava/lang/Object;J)V",
                                    false
                            );
                        }
                    };
                }
                return method;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyRenderGenerationService(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_GENERATION_SERVICE)) return input;

        String processDescriptor = "(L" + VOXY_RENDER_DATA_FACTORY
                + ";Lit/unimi/dsi/fastutil/ints/IntOpenHashSet;)V";
        int[] enqueueMatched = new int[1];
        int[] liveHookInjected = new int[1];
        int[] computeMatched = new int[1];
        int[] creationHookInjected = new int[1];
        int[] resultConsumerSetterMatched = new int[1];
        ClassWriter writer = new RoxyClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("setResultConsumer")
                        && descriptor.equals("(Ljava/util/function/Consumer;)V")) {
                    resultConsumerSetterMatched[0]++;
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "wrapResultConsumer",
                                    "(Ljava/util/function/Consumer;)Ljava/util/function/Consumer;",
                                    false
                            );
                            super.visitVarInsn(Opcodes.ASTORE, 1);
                        }
                    };
                }
                if (name.equals("enqueueTask") && descriptor.equals("(J)V")) {
                    enqueueMatched[0]++;
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        private boolean liveCheckPending;
                        private Label liveLabel;
                        private boolean taskCreationPending;
                        private boolean taskStored;

                        @Override
                        public void visitMethodInsn(
                                int opcode,
                                String owner,
                                String methodName,
                                String methodDescriptor,
                                boolean isInterface
                        ) {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            liveCheckPending = opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("me/cortex/voxy/common/thread/Service")
                                    && methodName.equals("isLive")
                                    && methodDescriptor.equals("()Z");
                            if (opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("it/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap")
                                    && methodName.equals("computeIfAbsent")
                                    && methodDescriptor.equals(
                                    "(JLit/unimi/dsi/fastutil/longs/Long2ObjectFunction;)Ljava/lang/Object;")) {
                                taskCreationPending = true;
                                computeMatched[0]++;
                            }
                            if (opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("java/util/concurrent/locks/StampedLock")
                                    && methodName.equals("unlockWrite")
                                    && methodDescriptor.equals("(J)V")
                                    && taskStored) {
                                taskStored = false;
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.LLOAD, 1);
                                super.visitVarInsn(Opcodes.ALOAD, 6);
                                super.visitVarInsn(Opcodes.ALOAD, 3);
                                super.visitInsn(Opcodes.ICONST_0);
                                super.visitInsn(Opcodes.BALOAD);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_RENDER_COMPAT,
                                        "recordRenderTaskCreation",
                                        "(Ljava/lang/Object;JLjava/lang/Object;Z)V",
                                        false
                                );
                                creationHookInjected[0]++;
                            }
                        }

                        @Override
                        public void visitVarInsn(int opcode, int variable) {
                            super.visitVarInsn(opcode, variable);
                            if (taskCreationPending && opcode == Opcodes.ASTORE && variable == 6) {
                                taskCreationPending = false;
                                taskStored = true;
                            }
                        }

                        @Override
                        public void visitJumpInsn(int opcode, Label label) {
                            if (liveCheckPending && opcode == Opcodes.IFNE) {
                                liveLabel = label;
                                liveCheckPending = false;
                            }
                            super.visitJumpInsn(opcode, label);
                        }

                        @Override
                        public void visitLabel(Label label) {
                            super.visitLabel(label);
                            if (label != liveLabel) return;
                            liveLabel = null;
                            Label continueEnqueue = new Label();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.LLOAD, 1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "deferRenderTaskIfInFlight",
                                    "(Ljava/lang/Object;J)Z",
                                    false
                            );
                            super.visitJumpInsn(Opcodes.IFEQ, continueEnqueue);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(continueEnqueue);
                            liveHookInjected[0]++;
                        }
                    };
                }
                if (!name.equals("processJob") || !descriptor.equals(processDescriptor)) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitInsn(int opcode) {
                        if (retryQueueAddPending && opcode == Opcodes.POP) {
                            super.visitInsn(opcode);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ALOAD, 3);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "recordRenderTaskRetry",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                    false
                            );
                            retryQueueAddPending = false;
                            return;
                        }
                        if (opcode == Opcodes.ATHROW) {
                            super.visitInsn(Opcodes.ICONST_1);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "finishRenderTask",
                                    "(Z)V",
                                    false
                            );
                        } else if (opcode == Opcodes.RETURN) {
                            super.visitInsn(Opcodes.ICONST_0);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "finishRenderTask",
                                    "(Z)V",
                                    false
                            );
                            }
                            super.visitInsn(opcode);
                        }

                    @Override
                    public void visitMethodInsn(
                            int opcode,
                            String owner,
                            String methodName,
                            String methodDescriptor,
                            boolean isInterface
                    ) {
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("java/util/concurrent/PriorityBlockingQueue")
                                && methodName.equals("poll")
                                && methodDescriptor.equals("()Ljava/lang/Object;")) {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            visitInsn(Opcodes.DUP);
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitInsn(Opcodes.SWAP);
                            visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "beginRenderTask",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("java/util/concurrent/PriorityBlockingQueue")
                                && methodName.equals("add")
                                && methodDescriptor.equals("(Ljava/lang/Object;)Z")) {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            retryQueueAddPending = true;
                        } else {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        }
                    }

                    private boolean retryQueueAddPending;
                };
            }
        }, 0);
        if (enqueueMatched[0] != 1
                || resultConsumerSetterMatched[0] != 1
                || liveHookInjected[0] != 1
                || computeMatched[0] != 1
                || creationHookInjected[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy render-generation enqueue layout");
        }
        return writer.toByteArray();
    }

    private static byte[] patchVoxyClientLevelCallback(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_CLIENT_LEVEL_MIXIN)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private int callbackAccess;
            private boolean callbackFound;

            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals(VOXY_CLIENT_LEVEL_CALLBACK)
                        || !descriptor.equals(VOXY_CLIENT_LEVEL_CALLBACK_1_21_11)) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }

                callbackFound = true;
                callbackAccess = access;
                MethodVisitor original = super.visitMethod(
                        access,
                        VOXY_CLIENT_LEVEL_CALLBACK_ORIGINAL,
                        descriptor,
                        signature,
                        exceptions
                );
                return new MethodVisitor(Opcodes.ASM9, original) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
                        if (annotation.equals(INJECT)) return null;
                        return super.visitAnnotation(annotation, visible);
                    }
                };
            }

            @Override
            public void visitEnd() {
                if (callbackFound) addClientLevelCallbackBridge(this, callbackAccess);
                super.visitEnd();
            }

            private void addClientLevelCallbackBridge(ClassVisitor visitor, int access) {
                MethodVisitor method = visitor.visitMethod(
                        access,
                        VOXY_CLIENT_LEVEL_CALLBACK,
                        VOXY_CLIENT_LEVEL_CALLBACK_1_21_1,
                        null,
                        null
                );
                addInjectAnnotation(method, "<init>", "TAIL", null, true);

                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitVarInsn(Opcodes.ILOAD, 5);
                method.visitVarInsn(Opcodes.ILOAD, 6);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitVarInsn(Opcodes.ILOAD, 9);
                method.visitVarInsn(Opcodes.LLOAD, 10);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitVarInsn(Opcodes.ALOAD, 12);
                method.visitMethodInsn(
                        Opcodes.INVOKESPECIAL,
                        VOXY_CLIENT_LEVEL_MIXIN,
                        VOXY_CLIENT_LEVEL_CALLBACK_ORIGINAL,
                        VOXY_CLIENT_LEVEL_CALLBACK_1_21_11,
                        false
                );
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(13, 13);
                method.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyRenderSystemCallback(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_SYSTEM_MIXIN)) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private int callbackAccess;
            private boolean callbackFound;

            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals(VOXY_RENDER_SYSTEM_CALLBACK) || callbackFound) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }
                callbackFound = true;
                callbackAccess = access;
                return null;
            }

            @Override
            public void visitEnd() {
                if (callbackFound) {
                    MethodVisitor method = visitMethod(
                            callbackAccess,
                            VOXY_RENDER_SYSTEM_CALLBACK,
                            VOXY_RENDER_SYSTEM_CALLBACK_NEW,
                            null,
                            null
                    );
                    addInjectAnnotation(method, "initRenderer", "RETURN", 900, false);
                    method.visitCode();
                    method.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            "me/cortex/voxy/client/VoxyClient",
                            "initVoxyClient",
                            "()V",
                            false
                    );
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 3);
                    method.visitEnd();
                }
                super.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static void addInjectAnnotation(
            MethodVisitor method,
            String targetMethod,
            String atValue,
            Integer order,
            boolean remap
    ) {
        AnnotationVisitor inject = method.visitAnnotation(INJECT, true);
        AnnotationVisitor methods = inject.visitArray("method");
        methods.visit(null, targetMethod);
        methods.visitEnd();
        if (order != null) inject.visit("order", order);
        inject.visit("remap", remap);
        AnnotationVisitor at = inject.visitAnnotation("at", AT);
        at.visit("value", atValue);
        at.visitEnd();
        inject.visitEnd();
    }

    private static byte[] patchJavaVersion(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visit(
                    int version,
                    int access,
                    String name,
                    String signature,
                    String superName,
                    String[] interfaces
            ) {
                super.visit(version > Opcodes.V17 ? Opcodes.V17 : version, access, name, signature, superName, interfaces);
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchClasspathDirectoryScan(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if ((access & Opcodes.ACC_STATIC) != 0
                        && name.equals("collectAllClasses")
                        && descriptor.equals("(Ljava/lang/String;)Ljava/util/List;")) {
                    method.visitCode();
                    method.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            "java/util/List",
                            "of",
                            "()Ljava/util/List;",
                            true
                    );
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(1, 1);
                    method.visitEnd();
                    return null;
                }
                return method;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchNeoForgeColorMapAccess(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                        if (opcode == Opcodes.GETFIELD
                                && owner.equals(BLOCK_COLORS)
                                && name.equals("blockColors")
                                && descriptor.equals("Lnet/minecraft/core/IdMapper;")) {
                            visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COLOR_COMPAT,
                                    "getColorMapper",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;",
                                    false
                            );
                            visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/core/IdMapper");
                        } else {
                            super.visitFieldInsn(opcode, owner, name, descriptor);
                        }
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchFabricMetadataAccess(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals(FABRIC_METADATA)
                                && name.equals("getCustomValue")
                                && descriptor.equals("(Ljava/lang/String;)L" + FABRIC_CUSTOM_VALUE + ";")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    LOADER_COMPAT,
                                    "getCustomValue",
                                    "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;",
                                    false
                            );
                            super.visitTypeInsn(Opcodes.CHECKCAST, FABRIC_CUSTOM_VALUE);
                        } else if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals("net/fabricmc/loader/api/FabricLoader")
                                && name.equals("isModLoaded") && descriptor.equals("(Ljava/lang/String;)Z")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, LOADER_COMPAT, "isModLoaded",
                                    "(Ljava/lang/Object;Ljava/lang/String;)Z", false);
                        } else {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                        }
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static final class RoxyClassRemapper extends ClassRemapper {
        private final RoxyRemapper remapper;
        private final MixinMetadata metadata;

        private RoxyClassRemapper(ClassVisitor visitor, RoxyRemapper remapper, MixinMetadata metadata) {
            super(Opcodes.ASM9, visitor, remapper);
            this.remapper = remapper;
            this.metadata = metadata;
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(descriptor, visitor, remapper, metadata);
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(null, visitor, remapper, metadata);
        }

        @Override
        protected FieldVisitor createFieldRemapper(FieldVisitor visitor) {
            return new RoxyFieldRemapper(visitor, remapper, metadata);
        }

        @Override
        protected MethodVisitor createMethodRemapper(MethodVisitor visitor) {
            return new RoxyMethodRemapper(visitor, remapper, metadata);
        }
    }

    private static final class RoxyFieldRemapper extends FieldRemapper {
        private final RoxyRemapper remapper;
        private final MixinMetadata metadata;

        private RoxyFieldRemapper(FieldVisitor visitor, RoxyRemapper remapper, MixinMetadata metadata) {
            super(Opcodes.ASM9, visitor, remapper);
            this.remapper = remapper;
            this.metadata = metadata;
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(descriptor, visitor, remapper, metadata);
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(null, visitor, remapper, metadata);
        }
    }

    private static final class RoxyMethodRemapper extends MethodRemapper {
        private final RoxyRemapper remapper;
        private final MixinMetadata metadata;

        private RoxyMethodRemapper(MethodVisitor visitor, RoxyRemapper remapper, MixinMetadata metadata) {
            super(Opcodes.ASM9, visitor, remapper);
            this.remapper = remapper;
            this.metadata = metadata;
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(descriptor, visitor, remapper, metadata);
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(null, visitor, remapper, metadata);
        }
    }

    private static final class RoxyRemapper extends Remapper {
        private final RoxyMappings mappings;
        private final String mixinClass;
        private final MixinMetadata metadata;

        private RoxyRemapper(RoxyMappings mappings, String mixinClass, MixinMetadata metadata) {
            this.mappings = mappings;
            this.mixinClass = mixinClass;
            this.metadata = metadata;
        }

        @Override
        public String map(String internalName) {
            return mappings.mapClass(internalName);
        }

        @Override
        public String mapFieldName(String owner, String name, String descriptor) {
            MixinMember shadow = metadata.fieldsByName.get(name);
            if (owner.equals(mixinClass) && shadow != null) {
                String targetName = stripPrefix(name, shadow.prefix);
                String mapped = mappings.mapFieldName(metadata.targetOwner(), targetName, shadow.descriptor);
                return shadow.prefix + mapped;
            }
            return mappings.mapFieldName(owner, name, descriptor);
        }

        @Override
        public String mapMethodName(String owner, String name, String descriptor) {
            MixinMember shadow = metadata.methodsByName.get(name);
            if (owner.equals(mixinClass) && shadow != null) {
                String targetName = stripPrefix(name, shadow.prefix);
                String mapped = mappings.mapMethodName(metadata.targetOwner(), targetName, shadow.descriptor);
                return shadow.prefix + mapped;
            }
            return mappings.mapMethodName(owner, name, descriptor);
        }

        private static String stripPrefix(String name, String prefix) {
            return !prefix.isEmpty() && name.startsWith(prefix) ? name.substring(prefix.length()) : name;
        }
    }

    private static final class RoxyAnnotationRemapper extends AnnotationRemapper {
        private final String descriptor;
        private final RoxyRemapper remapper;
        private final MixinMetadata metadata;

        private RoxyAnnotationRemapper(
                String descriptor,
                AnnotationVisitor visitor,
                RoxyRemapper remapper,
                MixinMetadata metadata
        ) {
            super(Opcodes.ASM9, descriptor, visitor, remapper);
            this.descriptor = descriptor;
            this.remapper = remapper;
            this.metadata = metadata;
        }

        @Override
        public void visit(String name, Object value) {
            if (value instanceof String string) {
                value = mapString(name, string);
            }
            super.visit(name, value);
        }

        @Override
        public AnnotationVisitor visitArray(String name) {
            AnnotationVisitor delegate = super.visitArray(name);
            return new AnnotationVisitor(Opcodes.ASM9, delegate) {
                @Override
                public void visit(String ignored, Object value) {
                    if (value instanceof String string) {
                        value = mapString(name, string);
                    }
                    if (delegate != null) delegate.visit(ignored, value);
                }

                @Override
                public AnnotationVisitor visitAnnotation(String ignored, String nestedDescriptor) {
                    AnnotationVisitor nested = delegate == null ? null : delegate.visitAnnotation(ignored, nestedDescriptor);
                    return new RoxyAnnotationRemapper(nestedDescriptor, nested, remapper, metadata);
                }

                @Override
                public void visitEnd() {
                    if (delegate != null) delegate.visitEnd();
                }
            };
        }

        @Override
        public AnnotationVisitor visitAnnotation(String name, String nestedDescriptor) {
            AnnotationVisitor nested = super.visitAnnotation(name, nestedDescriptor);
            return new RoxyAnnotationRemapper(nestedDescriptor, nested, remapper, metadata);
        }

        private String mapString(String name, String value) {
            if (descriptor == null) return value;
            if (descriptor.equals(MIXIN) && name.equals("targets")) {
                return remapper.mappings.mapClassString(value);
            }
            if (name.equals("method") && isInjectionAnnotation(descriptor)) {
                String mapped = remapper.mappings.mapInjectionReference(value, metadata.targetOwner());
                return adaptMinecraftDisconnect(mapped, metadata);
            }
            if (descriptor.equals(AT) && name.equals("target")) {
                return remapper.mappings.mapMemberReference(value, metadata.targetOwner());
            }
            if ((descriptor.equals(ACCESSOR) || descriptor.equals(INVOKER)) && name.equals("value")) {
                return remapper.mappings.mapMemberReference(value, metadata.targetOwner());
            }
            return value;
        }

        private static String adaptMinecraftDisconnect(String reference, MixinMetadata metadata) {
            if (metadata.targetOwner().equals(MINECRAFT) && reference.equals(NEWER_DISCONNECT)) {
                return MC_1_21_1_DISCONNECT;
            }
            return reference;
        }

        private static boolean isInjectionAnnotation(String descriptor) {
            return descriptor.equals(INJECT)
                    || descriptor.equals(REDIRECT)
                    || descriptor.equals(MODIFY_ARG)
                    || descriptor.equals(MODIFY_ARGS)
                    || descriptor.equals(MODIFY_VARIABLE)
                    || descriptor.equals(MODIFY_CONSTANT)
                    || descriptor.endsWith("/ModifyExpressionValue;")
                    || descriptor.endsWith("/ModifyReturnValue;")
                    || descriptor.endsWith("/WrapOperation;")
                    || descriptor.endsWith("/WrapWithCondition;");
        }
    }

    private static final class MixinMetadata {
        private final Set<String> targets = new HashSet<>();
        private final Map<MemberKey, MixinMember> fields = new HashMap<>();
        private final Map<MemberKey, MixinMember> methods = new HashMap<>();
        private final Map<String, MixinMember> fieldsByName = new HashMap<>();
        private final Map<String, MixinMember> methodsByName = new HashMap<>();

        private static MixinMetadata read(ClassReader reader) {
            MixinMetadata metadata = new MixinMetadata();
            reader.accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (!descriptor.equals(MIXIN)) return null;
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public void visit(String name, Object value) {
                            addTarget(metadata, name, value);
                        }

                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String ignored, Object value) {
                                    addTarget(metadata, name, value);
                                }
                            };
                        }
                    };
                }

                @Override
                public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                    return new FieldVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
                            if (!annotation.equals(SHADOW)) return null;
                            MixinMember member = new MixinMember(false, descriptor, "");
                            return shadowVisitor(member, () -> {
                                metadata.fields.put(new MemberKey(name, descriptor), member);
                                metadata.fieldsByName.put(name, member);
                            });
                        }
                    };
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
                            if (annotation.equals(SHADOW)) {
                                MixinMember member = new MixinMember(true, descriptor, "");
                                return shadowVisitor(member, () -> {
                                    metadata.methods.put(new MemberKey(name, descriptor), member);
                                    metadata.methodsByName.put(name, member);
                                });
                            }
                            if (annotation.equals(OVERWRITE)) {
                                MixinMember member = new MixinMember(true, descriptor, "");
                                metadata.methods.put(new MemberKey(name, descriptor), member);
                                metadata.methodsByName.put(name, member);
                            }
                            return null;
                        }
                    };
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return metadata;
        }

        private static AnnotationVisitor shadowVisitor(MixinMember member, Runnable finish) {
            return new AnnotationVisitor(Opcodes.ASM9) {
                @Override
                public void visit(String name, Object value) {
                    if (name.equals("prefix") && value instanceof String prefix) member.prefix = prefix;
                }

                @Override
                public void visitEnd() {
                    finish.run();
                }
            };
        }

        private static void addTarget(MixinMetadata metadata, String name, Object value) {
            if (!(name.equals("value") || name.equals("targets"))) return;
            if (value instanceof Type type) {
                metadata.targets.add(type.getInternalName());
            } else if (value instanceof String string) {
                metadata.targets.add(string.replace('.', '/'));
            }
        }

        private String targetOwner() {
            return targets.stream().findFirst().orElse("");
        }
    }

    private static final class MixinMember {
        private final boolean method;
        private final String descriptor;
        private String prefix;

        private MixinMember(boolean method, String descriptor, String prefix) {
            this.method = method;
            this.descriptor = descriptor;
            this.prefix = prefix;
        }
    }

    private record MemberKey(String name, String descriptor) {
    }
}

