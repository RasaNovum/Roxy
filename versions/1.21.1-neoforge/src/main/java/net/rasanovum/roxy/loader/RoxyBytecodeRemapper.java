package net.rasanovum.roxy.loader;

import net.rasanovum.roxy.compat.RoxyCompatConfig;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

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
    private static final String POSE_STACK_COMPAT = "net/rasanovum/roxy/bridge/RoxyPoseStackBridge";
    private static final String COLOR_HELPER_NEW = "net/minecraft/class_9848";
    private static final String FABRIC_METADATA = "net/fabricmc/loader/api/metadata/ModMetadata";
    private static final String FABRIC_CUSTOM_VALUE = "net/fabricmc/loader/api/metadata/CustomValue";
    private static final String LOADER_COMPAT = "net/rasanovum/roxy/loader/RoxyFabricMetadataCompat";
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
    private static final String VOXY_MDIC_SECTION_RENDERER =
            "me/cortex/voxy/client/core/rendering/section/backend/mdic/MDICSectionRenderer";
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
                    + "Lnet/minecraft/core/RegistryAccess;"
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
    private static final String SURFACE_SAMPLES_COMPAT =
            "net/rasanovum/roxy/bridge/RoxySurfaceSamplesBridge";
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
    private static final String VOXY_CONFIG_MENU = "me/cortex/voxy/client/config/VoxyConfigMenu";
    private static final String VOXY_VIEWPORT = "me/cortex/voxy/client/core/rendering/Viewport";
    private static final String VOXY_RENDER_PROPERTIES = "me/cortex/voxy/client/core/RenderProperties";
    private static final String VOXY_IRIS_RENDER_PIPELINE = "me/cortex/voxy/client/core/IrisVoxyRenderPipeline";
    private static final String VOXY_DEFAULT_CHUNK_RENDERER = "me/cortex/voxy/client/mixin/sodium/MixinDefaultChunkRenderer";
    private static final String VOXY_NVIDIUM_RENDER_PIPELINE = "me/cortex/voxy/client/mixin/nvidium/MixinRenderPipeline";
    private static final String SODIUM_VIEWPORT = "net/caffeinemc/mods/sodium/client/render/viewport/Viewport";
    private static final String ACEDIUM_COMPAT = "net/rasanovum/roxy/compat/RoxyAcediumCompat";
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
        private static final Map<String, Class<?>> LOADED_CACHE = new ConcurrentHashMap<>();
        private final ClassLoader contextClassLoader;
        private final Set<String> missingCache = new java.util.HashSet<>();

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
            Class<?> cached = LOADED_CACHE.get(internalName);
            if (cached != null) return cached;
            if (missingCache.contains(internalName)) return null;
            String binaryName = internalName.replace('/', '.');
            ClassLoader ownClassLoader = RoxyBytecodeRemapper.class.getClassLoader();
            ClassLoader systemClassLoader = ClassLoader.getSystemClassLoader();
            Class<?> loaded = tryLoad(binaryName, contextClassLoader);
            if (loaded == null && ownClassLoader != contextClassLoader) {
                loaded = tryLoad(binaryName, ownClassLoader);
            }
            if (loaded == null && systemClassLoader != contextClassLoader && systemClassLoader != ownClassLoader) {
                loaded = tryLoad(binaryName, systemClassLoader);
            }
            if (loaded == null) {
                loaded = tryLoad(binaryName, null);
            }
            if (loaded != null) {
                LOADED_CACHE.putIfAbsent(internalName, loaded);
            } else {
                missingCache.add(internalName);
            }
            return loaded;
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

    private static final Map<String, List<UnaryOperator<byte[]>>> CLASS_PATCHES = buildClassPatches();

    private static Map<String, List<UnaryOperator<byte[]>>> buildClassPatches() {
        Map<String, List<UnaryOperator<byte[]>>> map = new HashMap<>();
        registerPatch(map, "me/cortex/voxy/commonImpl/VoxyInstance", RoxyInstanceLockPatch::patch);
        registerPatch(map, "me/cortex/voxy/common/world/other/Mapper", RoxyBytecodeRemapper::patchVoxyMissingStates);
        registerPatch(map, VOXY_MODEL_FACTORY, RoxyBytecodeRemapper::patchVoxyTextureTintUpload);
        registerPatch(map, "me/cortex/voxy/client/core/NormalRenderPipeline", RoxyBytecodeRemapper::patchVoxyNormalFog);
        registerPatch(map, VOXY_MDIC_SECTION_RENDERER, RoxyBytecodeRemapper::patchVoxyTerrainFogUpload);
        registerPatch(map, "me/cortex/voxy/client/core/SSAO", RoxyBytecodeRemapper::patchVoxySsaoFogUpload);
        registerPatch(map, "me/cortex/voxy/client/core/NormalRenderPipeline", RoxyBytecodeRemapper::patchVoxyNormalFogSetup);
        registerPatch(map, RoxyFramebufferResizePatch.NORMAL_RENDER_PIPELINE, RoxyFramebufferResizePatch::patchNormalRenderPipeline);
        registerPatch(map, RoxyVertigoIngestPatch.VOXY_INGEST_SERVICE, RoxyVertigoIngestPatch::patch);
        registerPatch(map, RoxyIntelPrefixSumPatch.MDIC_SECTION_RENDERER, RoxyIntelPrefixSumPatch::patch);
        registerPatch(map, VOXY_WORLD_MIXIN, RoxyBytecodeRemapper::patchVoxyWorldCallback);
        registerPatch(map, VOXY_NODE_STORE, RoxyBytecodeRemapper::patchVoxyNodeStore);
        registerPatch(map, VOXY_ALLOCATION_LIST, RoxyBytecodeRemapper::patchVoxyAllocationList);
        registerPatch(map, VOXY_ASYNC_NODE_MANAGER, RoxyBytecodeRemapper::patchVoxyAsyncNodeManager);
        registerPatch(map, VOXY_HIERARCHICAL_OCCLUSION_TRAVERSER, RoxyBytecodeRemapper::patchVoxyTraversalRequestSubmission);
        registerPatch(map, VOXY_NODE_MANAGER, RoxyBytecodeRemapper::patchVoxyNodeManagerRequests);
        registerPatch(map, VOXY_CLIENT_LEVEL_MIXIN, RoxyBytecodeRemapper::patchVoxyClientLevelCallback);
        registerPatch(map, VOXY_RENDER_GENERATION_SERVICE, RoxyBytecodeRemapper::patchVoxyRenderGenerationService);
        registerPatch(map, VOXY_RENDER_SYSTEM_MIXIN, RoxyBytecodeRemapper::patchVoxyRenderSystemCallback);
        registerPatch(map, VOXY_RENDER_SYSTEM, RoxyBytecodeRemapper::patchVoxyRenderSystemShutdown);
        registerPatch(map, VOXY_RENDER_SYSTEM, RoxyBytecodeRemapper::patchVoxyRenderSystemWorkDrain);
        registerPatch(map, VOXY_CHUNK_BOUND_RENDERER, RoxyBytecodeRemapper::patchVoxyChunkBoundReset);
        registerPatch(map, VOXY_CHUNK_BOUND_RENDERER, RoxyBytecodeRemapper::patchVoxyVisibleChunkBounds);
        registerPatch(map, "me/cortex/voxy/client/core/AbstractRenderPipeline", RoxyBytecodeRemapper::patchVoxyDepthClearState);
        registerPatch(map, VOXY_LEVEL_RENDERER_MIXIN, RoxyBytecodeRemapper::patchVoxyLevelRendererLifecycle);
        registerPatch(map, VOXY_COMMANDS, RoxyBytecodeRemapper::patchVoxyCommandsReload);
        registerPatch(map, VOXY_RENDER_SYSTEM, RoxyBytecodeRemapper::patchVoxyRenderSystemViewport);
        registerPatch(map, VOXY_DEFAULT_CHUNK_RENDERER, RoxyBytecodeRemapper::patchVoxyDefaultChunkRenderer);
        registerPatch(map, VOXY_NVIDIUM_RENDER_PIPELINE, RoxyBytecodeRemapper::patchVoxyNvidiumRenderPipeline);
        registerPatch(map, VOXY_TEXTURE_BAKERY, RoxyBytecodeRemapper::patchVoxyTextureSetup);
        registerPatch(map, VOXY_TEXTURE_BAKERY, RoxyBytecodeRemapper::patchVoxyBakedModel);
        registerPatch(map, VOXY_MODEL_FACTORY, RoxyBytecodeRemapper::patchVoxyModelTinting);
        registerPatch(map, "me/cortex/voxy/client/core/model/bakery/SoftwareRasterizer", RoxyBytecodeRemapper::patchVoxyModelTinting);
        registerPatch(map, VOXY_MODEL_FACTORY, RoxyBytecodeRemapper::patchVoxyModelFactory);
        registerPatch(map, VOXY_MODEL_FACTORY + "$2", RoxyBytecodeRemapper::patchVoxyModelColorGetter);
        registerPatch(map, VOXY_MODEL_FACTORY, RoxyBytecodeRemapper::patchVoxyIceModelFlags);
        registerPatch(map, VOXY_RENDER_DATA_FACTORY, bytes -> RoxyCompatConfig.terrainSlabsEnabled() ? patchVoxyTerrainSlabSnow(bytes) : bytes);
        UnaryOperator<byte[]> tfcPatch = bytes -> RoxyCompatConfig.tfcEnabled() ? RoxyTfcBytecodePatch.patch(bytes) : bytes;
        registerPatch(map, VOXY_MODEL_FACTORY, tfcPatch);
        registerPatch(map, VOXY_MODEL_FACTORY + "$ModelBakeResultUpload", tfcPatch);
        registerPatch(map, VOXY_RENDER_DATA_FACTORY, tfcPatch);
        registerPatch(map, "me/cortex/voxy/client/core/model/ModelBakerySubsystem", tfcPatch);
        registerPatch(map, VOXY_MODEL_BAKERY, RoxyBytecodeRemapper::patchVoxyModelBakeryConstructorCleanup);
        registerPatch(map, VOXY_RENDER_SYSTEM, RoxyBytecodeRemapper::patchVoxyRenderSystemConstructorCleanup);
        registerPatch(map, VOXY_MODEL_FACTORY, RoxyBytecodeRemapper::patchVoxyFluidClassification);
        registerPatch(map, VOXY_TEXTURE_BAKERY, RoxyBytecodeRemapper::patchVoxyFluidClassification);
        registerPatch(map, VOXY_TEXTURE_BAKERY, RoxyBytecodeRemapper::patchVoxyMetaFromLayer);
        registerPatch(map, VOXY_VERTEX_CONSUMER, RoxyBytecodeRemapper::patchVoxyVertexConsumer);
        registerPatch(map, VOXY_LIGHT_MAP_HELPER, RoxyBytecodeRemapper::patchVoxyLightMapHelper);
        registerPatch(map, VOXY_IRIS_PIPELINE_MIXIN, RoxyBytecodeRemapper::patchVoxyIrisPipeline);
        registerPatch(map, VOXY_IRIS_RENDER_PIPELINE, RoxyBytecodeRemapper::patchVoxyIrisDepthOutput);
        registerPatch(map, VOXY_IRIS_SAMPLERS, RoxyBytecodeRemapper::patchVoxyIrisSamplers);
        registerPatch(map, VOXY_IRIS_SAMPLER_HOLDER, RoxyBytecodeRemapper::patchVoxyIrisSamplerHolder);
        registerPatch(map, RoxyIrisSamplerPatch.PIPELINE_DATA, RoxyIrisSamplerPatch::patch);
        registerPatch(map, RoxyIrisSamplerPatch.IRIS_UTIL, RoxyIrisSamplerPatch::patch);
        registerPatch(map, RoxyIrisSamplerPatch.VOXY_RENDER_SYSTEM, RoxyIrisSamplerPatch::patch);
        registerPatch(map, RoxyPaletteCompatPatch.WORLD_CONVERSION_FACTORY, RoxyPaletteCompatPatch::patch);
        registerPatch(map, VOXY_IRIS_SHADER_PATCH, RoxyBytecodeRemapper::patchVoxyGsonCompatibility);
        registerPatch(map, VOXY_CLIENT_INSTANCE, RoxyBytecodeRemapper::patchVoxyIntegratedServerWorldPath);
        registerPatch(map, VOXY_COMMANDS, RoxyBytecodeRemapper::patchVoxyIntegratedServerWorldPath);
        registerPatch(map, VOXY_WORLD_IMPORTER, RoxyBytecodeRemapper::patchVoxyPalettedContainerFactory);
        registerPatch(map, VOXY_WORLD_IMPORTER, RoxyBytecodeRemapper::patchVoxyWorldImporterDefaultBiomeProvider);
        registerPatch(map, "me/cortex/voxy/common/world/other/Mapper$StateEntry", RoxyBytecodeRemapper::patchVoxyStoredStateDataFix);
        registerPatch(map, VOXY_CONFIG, RoxyBytecodeRemapper::patchVoxyConfigDefaults);
        registerPatch(map, VOXY_CONFIG_MENU, RoxyBytecodeRemapper::patchVoxyConfigMenu);
        return map;
    }

    private static void registerPatch(
            Map<String, List<UnaryOperator<byte[]>>> map,
            String className,
            UnaryOperator<byte[]> patch
    ) {
        map.computeIfAbsent(className, ignored -> new ArrayList<>()).add(patch);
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
        String mappedClass = remapper.map(sourceClass);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new RoxyClassRemapper(writer, remapper, metadata), 0);
        byte[] output = patchJavaVersion(patchNeoForgeColorMapAccess(patchClasspathDirectoryScan(writer.toByteArray())));
        List<UnaryOperator<byte[]>> classPatches = CLASS_PATCHES.get(mappedClass);
        if (classPatches != null) {
            for (UnaryOperator<byte[]> patch : classPatches) {
                output = patch.apply(output);
            }
        }
        output = patchMinecraftVersionBridges(output);
        if (mappedClass.equals("me/cortex/voxy/client/VoxyClient")) {
            output = patchMacOSGraphicsGuard(output);
        }
        if (mappedClass.startsWith("me/cortex/voxy/")) {
            output = patchVoxyJomlMemoryAccess(output);
        }
        return patchFabricMetadata ? patchFabricMetadataAccess(output) : output;
    }

    private static byte[] patchVoxyTerrainSlabSnow(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_DATA_FACTORY)) return input;

        String world = "me/cortex/voxy/common/world/WorldEngine";
        String section = "me/cortex/voxy/common/world/WorldSection";
        String mapper = "me/cortex/voxy/common/world/other/Mapper";
        String compat = "net/rasanovum/roxy/compat/RoxyTerrainSlabsCompat";
        int[] matches = new int[3];
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                boolean mesh = name.equals("generateMesh") && descriptor.startsWith("(L" + section + ";)");
                boolean outerFaces = name.equals("generateYZNonOpaqueOuterGeometry") && descriptor.equals("(I)V");
                boolean nonOpaqueFace = name.equals("shouldMeshNonOpaqueBlockFace") && descriptor.equals("(IJJJJ)Z");
                if (!mesh && !outerFaces && !nonOpaqueFace) return delegate;
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean itf) {
                        super.visitMethodInsn(opcode, owner, method, desc, itf);
                        if (!mesh || !owner.equals(VOXY_RENDER_DATA_FACTORY)
                                || !method.equals("acquireNeighborData") || !desc.equals("(L" + section + ";I)V")) return;
                        loadField("world", "L" + world + ";");
                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, world, "getMapper", "()L" + mapper + ";", false);
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, section, "_unsafeGetRawDataArray", "()[J", false);
                        loadField("neighboringFaces", "[J");
                        super.visitVarInsn(Opcodes.ILOAD, 3);
                        loadField("sectionData", "[J");
                        loadField("opaqueMasks", "[I");
                        loadField("nonOpaqueMasks", "[I");
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyTerrainSlabs",
                                "adjustSnow", "(Ljava/lang/Object;[J[JI[J[I[I)V", false);
                        matches[0]++;
                    }

                    private void loadField(String field, String desc) {
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitFieldInsn(Opcodes.GETFIELD, VOXY_RENDER_DATA_FACTORY, field, desc);
                    }

                    @Override
                    public void visitVarInsn(int opcode, int index) {
                        super.visitVarInsn(opcode, index);
                        if (outerFaces && opcode == Opcodes.ILOAD && (index == 20 || index == 25)) {
                            super.visitVarInsn(Opcodes.LLOAD, 16);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, compat, "occludesSnow", "(ZJ)Z", false);
                            matches[1]++;
                        }
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                        if ((outerFaces || nonOpaqueFace) && Long.valueOf(0x3fffc000000L).equals(value)) {
                            super.visitLdcInsn(0x800003fffc000000L);
                            matches[2]++;
                            return;
                        }
                        super.visitLdcInsn(value);
                    }
                };
            }
        }, 0);
        if (matches[0] != 1 || matches[1] != 4 || matches[2] != 3) {
            throw new IllegalStateException("Unsupported Voxy terrain snow mesher layout");
        }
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
                                    "net/rasanovum/roxy/compat/RoxyBetterFogCompat", "glUniform4f", "(IFFFF)V", false);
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
                                && field.equals("translucentTerrainShader")
                                && desc.equals("Lme/cortex/voxy/client/core/gl/shader/Shader;");
                        super.visitFieldInsn(opcode, owner, field, desc);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
                        super.visitMethodInsn(opcode, owner, called, desc, itf);
                        if (translucentShader && opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("me/cortex/voxy/client/core/gl/shader/Shader")
                                && called.equals("bind") && desc.equals("()V")) {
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
                        ssaoShader = opcode == Opcodes.GETFIELD && owner.equals("me/cortex/voxy/client/core/SSAO")
                                && field.equals("ssaoCompute") && desc.equals("Lme/cortex/voxy/client/core/gl/shader/Shader;");
                        super.visitFieldInsn(opcode, owner, field, desc);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
                        super.visitMethodInsn(opcode, owner, called, desc, itf);
                        if (ssaoShader && opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("me/cortex/voxy/client/core/gl/shader/Shader")
                                && called.equals("bind") && desc.equals("()V")) {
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

    private static byte[] patchVoxyConfigMenu(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_CONFIG_MENU)) return input;

        ClassWriter remappedWriter = new ClassWriter(reader, 0);
        reader.accept(new ClassRemapper(remappedWriter, new Remapper() {
            @Override
            public String map(String internalName) {
                return internalName.equals(IDENTIFIER) ? RESOURCE_LOCATION : internalName;
            }
        }), 0);

        reader = new ClassReader(remappedWriter.toByteArray());
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("registerConfigLate") && descriptor.equals("(Lnet/caffeinemc/mods/sodium/api/config/structure/ConfigBuilder;)V")) {
                    return new MethodVisitor(Opcodes.ASM9, delegate) {
                        private boolean registered;
                        @Override public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
                            if (owner.equals("net/caffeinemc/mods/sodium/api/config/structure/ConfigBuilder") && called.equals("registerModOptions")) registered = true;
                            super.visitMethodInsn(opcode, owner, called, desc, itf);
                        }
                        @Override public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN && registered) {
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxySodiumOptions", "register", "(Ljava/lang/Object;)V", false);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (!name.equals("lambda$registerConfigLate$26")
                        || !descriptor.endsWith(")Z")) return delegate;
                delegate.visitCode();
                delegate.visitInsn(Opcodes.ICONST_1);
                delegate.visitInsn(Opcodes.IRETURN);
                delegate.visitMaxs(1, 1);
                delegate.visitEnd();
                return null;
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
                            String mappedName = switch (name) {
                                case "field_60923" -> "SOLID";
                                case "field_60925" -> "CUTOUT";
                                case "field_60926" -> "TRANSLUCENT";
                                case "field_60927" -> "TRIPWIRE";
                                default -> name;
                            };
                            super.visitFieldInsn(opcode, owner, mappedName, descriptor);
                        } else {
                            super.visitFieldInsn(opcode, owner, name, descriptor);
                        }
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                        if (owner.equals(GL_STATE_MANAGER_NEW)) {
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
                                && (name.equals("getChunkRenderType") || name.equals("method_23679"))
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
                            super.visitMethodInsn(opcode, owner, "getHolder", descriptor, true);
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
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    POSE_STACK_COMPAT,
                                    "mulPoseQuaternion",
                                    "(Ljava/lang/Object;" + QUATERNION_FC + ")V",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(POSE_STACK)
                                && name.equals("mulPose")
                                && descriptor.equals("(" + MATRIX4FC + ")V")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    POSE_STACK_COMPAT,
                                    "mulPoseMatrix",
                                    "(Ljava/lang/Object;" + MATRIX4FC + ")V",
                                    false
                            );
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
                            super.visitFieldInsn(opcode, owner, "MIPPED_NEAREST", fieldDescriptor);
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
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        SURFACE_SAMPLES_COMPAT,
                        "normalizeForModel",
                        "(Ljava/lang/Object;)Ljava/lang/Object;",
                        false
                );
                method.visitTypeInsn(Opcodes.CHECKCAST, BLOCK_STATE);
                method.visitVarInsn(Opcodes.ASTORE, 1);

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
                if (RoxyCompatConfig.tfcEnabled()) {
                    method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/tfc/TfcVoxyBridge",
                            "bakedModel", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                }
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
                if (!name.equals("getBlockTint") || !descriptor.equals(getBlockTintDesc)) return delegate;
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
            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String methodDescriptor,
                    String signature,
                    String[] exceptions
            ) {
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
        int[] createMethodCount = new int[1];
        int[] createGuardPatched = new int[1];
        int[] captureMethodCount = new int[1];
        int[] worldObservationPatched = new int[1];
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
                if (name.equals("voxy$createRenderer")) {
                    createMethodCount[0]++;
                    if (!descriptor.equals("()V")) return method;
                    createGuardPatched[0]++;
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            Label createRenderer = new Label();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    ROXY_VOXY_RENDER_RELOAD_COMPAT,
                                    "shouldCreateVoxyRenderer",
                                    "(Ljava/lang/Object;)Z",
                                    false
                            );
                            super.visitJumpInsn(Opcodes.IFNE, createRenderer);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(createRenderer);
                        }
                    };
                }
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
                if (!name.equals("voxy$captureSetWorld")) return method;
                captureMethodCount[0]++;
                if (!descriptor.equals("(Lnet/minecraft/client/multiplayer/ClientLevel;"
                        + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V")) return method;
                worldObservationPatched[0]++;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(
                                Opcodes.INVOKESTATIC,
                                ROXY_VOXY_RENDER_RELOAD_COMPAT,
                                "observeWorldIfPrimary",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                false
                        );
                    }
                };
            }
        }, 0);
        if (reloadOrderPatched[0] != 1
                || createMethodCount[0] != 1
                || createGuardPatched[0] != 1
                || captureMethodCount[0] != 1
                || worldObservationPatched[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy MixinLevelRenderer lifecycle shape");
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
                String matrixDescriptor = "()Lorg/joml/Matrix4fc;";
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

                Label invalidViewport = new Label();
                Label validViewport = new Label();
                method.visitVarInsn(Opcodes.ILOAD, 11);
                method.visitJumpInsn(Opcodes.IFLE, invalidViewport);
                method.visitVarInsn(Opcodes.ILOAD, 12);
                method.visitJumpInsn(Opcodes.IFGT, validViewport);
                method.visitLabel(invalidViewport);
                method.visitInsn(Opcodes.ACONST_NULL);
                method.visitInsn(Opcodes.ARETURN);
                method.visitLabel(validViewport);

                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        SODIUM_CHUNK_RENDER_MATRICES,
                        "projection",
                        matrixDescriptor,
                        false
                );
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
        String handlerDescriptor = "(" + matrices + commandList + renderLists + renderPass + camera + "Z" + callbackInfo + ")V";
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
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(
                        Opcodes.INVOKESPECIAL,
                        "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer",
                        "end",
                        "(" + renderPass + ")V",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 7);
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
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitFieldInsn(Opcodes.GETFIELD, SODIUM_CAMERA_TRANSFORM, "x", "D");
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitFieldInsn(Opcodes.GETFIELD, SODIUM_CAMERA_TRANSFORM, "y", "D");
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitFieldInsn(Opcodes.GETFIELD, SODIUM_CAMERA_TRANSFORM, "z", "D");
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_RENDER_SYSTEM,
                        "setupViewport",
                        VOXY_SETUP_VIEWPORT_1_21_1,
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 5);
                method.visitLabel(render);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitJumpInsn(Opcodes.IFNULL, done);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyFramebufferBridge",
                        "prepareVoxySource",
                        "()J",
                        false
                );
                method.visitVarInsn(Opcodes.LSTORE, 6);
                Label sourceReady = new Label();
                Label renderStart = new Label();
                Label renderEnd = new Label();
                Label renderFailed = new Label();
                Label renderDone = new Label();
                method.visitTryCatchBlock(renderStart, renderEnd, renderFailed, null);
                method.visitLabel(renderStart);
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
                AnnotationVisitor atArray = inject.visitArray("at");
                AnnotationVisitor at = atArray.visitAnnotation(null, AT);
                at.visit("value", "HEAD");
                at.visitEnd();
                atArray.visitEnd();
                if (cancellable) inject.visit("cancellable", true);
                inject.visitEnd();
            }

            private void addInvokeEndInjectAnnotation(MethodVisitor method) {
                AnnotationVisitor inject = method.visitAnnotation(INJECT, true);
                AnnotationVisitor methods = inject.visitArray("method");
                methods.visit(null, "render");
                methods.visitEnd();
                AnnotationVisitor atArray = inject.visitArray("at");
                AnnotationVisitor at = atArray.visitAnnotation(null, AT);
                at.visit("value", "INVOKE");
                at.visit(
                        "target",
                        "Lnet/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer;end"
                                + "(Lnet/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass;)V"
                );
                at.visitEnum("shift", "Lorg/spongepowered/asm/mixin/injection/At$Shift;", "BEFORE");
                at.visitEnd();
                atArray.visitEnd();
                inject.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyNvidiumRenderPipeline(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_NVIDIUM_RENDER_PIPELINE)) return input;

        String viewport = "L" + SODIUM_VIEWPORT + ";";
        String matrices = "L" + SODIUM_CHUNK_RENDER_MATRICES + ";";
        String callbackInfo = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
        String handlerDescriptor = "(" + viewport + matrices + "DDD" + callbackInfo + ")V";
        int[] matched = new int[1];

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
                if (name.equals("voxy$injectRender")) {
                    matched[0]++;
                    MethodVisitor method = super.visitMethod(access, name, handlerDescriptor, null, exceptions);
                    addNvidiumRenderHandler(method);
                    return null;
                }
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }

            private void addNvidiumRenderHandler(MethodVisitor method) {
                AnnotationVisitor inject = method.visitAnnotation(INJECT, true);
                AnnotationVisitor methods = inject.visitArray("method");
                methods.visit(null, "renderFrame");
                methods.visitEnd();
                AnnotationVisitor ats = inject.visitArray("at");
                AnnotationVisitor at = ats.visitAnnotation(null, AT);
                at.visit("value", "RETURN");
                at.visitEnd();
                ats.visitEnd();
                inject.visitEnd();

                Label done = new Label();
                Label sourceReady = new Label();
                Label renderStart = new Label();
                Label renderEnd = new Label();
                Label renderFailed = new Label();

                method.visitCode();
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "me/cortex/voxy/client/core/util/IrisUtil",
                        "irisShadowActive",
                        "()Z",
                        false
                );
                method.visitJumpInsn(Opcodes.IFNE, done);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        ACEDIUM_COMPAT,
                        "isSecondaryRenderContextActive",
                        "(Ljava/lang/Object;)Z",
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
                        "L" + MINECRAFT_LEVEL_RENDERER + ";"
                );
                method.visitTypeInsn(Opcodes.CHECKCAST, VOXY_RENDER_SYSTEM_BRIDGE);
                method.visitMethodInsn(
                        Opcodes.INVOKEINTERFACE,
                        VOXY_RENDER_SYSTEM_BRIDGE,
                        "voxy$getRenderSystem",
                        "()L" + VOXY_RENDER_SYSTEM + ";",
                        true
                );
                method.visitVarInsn(Opcodes.ASTORE, 10);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitJumpInsn(Opcodes.IFNULL, done);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitVarInsn(Opcodes.DLOAD, 3);
                method.visitVarInsn(Opcodes.DLOAD, 5);
                method.visitVarInsn(Opcodes.DLOAD, 7);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_RENDER_SYSTEM,
                        "setupViewport",
                        VOXY_SETUP_VIEWPORT_1_21_1,
                        false
                );
                method.visitVarInsn(Opcodes.ASTORE, 11);
                method.visitVarInsn(Opcodes.ALOAD, 11);
                method.visitJumpInsn(Opcodes.IFNULL, done);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyFramebufferBridge",
                        "prepareVoxySource",
                        "()J",
                        false
                );
                method.visitVarInsn(Opcodes.LSTORE, 12);
                method.visitTryCatchBlock(renderStart, renderEnd, renderFailed, null);
                method.visitLabel(renderStart);
                method.visitVarInsn(Opcodes.LLOAD, 12);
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
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitVarInsn(Opcodes.ALOAD, 11);
                method.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        VOXY_RENDER_SYSTEM,
                        "renderOpaque",
                        "(L" + VOXY_VIEWPORT + ";)V",
                        false
                );
                method.visitLabel(renderEnd);
                method.visitVarInsn(Opcodes.LLOAD, 12);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyFramebufferBridge",
                        "restoreFramebuffer",
                        "(J)V",
                        false
                );
                method.visitJumpInsn(Opcodes.GOTO, done);
                method.visitLabel(renderFailed);
                method.visitVarInsn(Opcodes.ASTORE, 14);
                method.visitVarInsn(Opcodes.LLOAD, 12);
                method.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyFramebufferBridge",
                        "restoreFramebuffer",
                        "(J)V",
                        false
                );
                method.visitVarInsn(Opcodes.ALOAD, 14);
                method.visitInsn(Opcodes.ATHROW);
                method.visitLabel(done);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }
        }, 0);
        if (matched[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy Nvidium render pipeline mixin");
        }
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
                AnnotationVisitor atArray = inject.visitArray("at");
                AnnotationVisitor at = atArray.visitAnnotation(null, AT);
                at.visit("value", "RETURN");
                at.visitEnd();
                atArray.visitEnd();
                inject.visitEnd();

                boolean isStatic = (access & Opcodes.ACC_STATIC) != 0;
                int firstArgument = isStatic ? 0 : 1;
                int properties = firstArgument;
                int key = properties + 1;
                int registryManager = key + 1;
                int dimensionEntry = registryManager + 1;
                int isClient = dimensionEntry + 2;
                int debugWorld = isClient + 1;
                int seed = debugWorld + 1;
                int maxChainedNeighborUpdates = seed + 2;
                int callbackInfo = maxChainedNeighborUpdates + 1;

                method.visitCode();
                if (!isStatic) method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, properties);
                method.visitVarInsn(Opcodes.ALOAD, key);
                method.visitVarInsn(Opcodes.ALOAD, registryManager);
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
                            if (opcode == Opcodes.RETURN || opcode == Opcodes.ATHROW) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        "net/rasanovum/roxy/render/RoxyVoxyWorkDrain",
                                        "endProduction",
                                        "(Ljava/lang/Object;)V",
                                        false
                                );
                            }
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
                            boolean clearOnCasFailure = false;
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
                                clearOnCasFailure = true;
                            }
                            super.visitJumpInsn(opcode, label);
                            if (clearOnCasFailure) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(
                                        Opcodes.INVOKESTATIC,
                                        "net/rasanovum/roxy/render/RoxyVoxyWorkDrain",
                                        "endProduction",
                                        "(Ljava/lang/Object;)V",
                                        false
                                );
                            }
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
                            super.visitCode();
                            super.visitTryCatchBlock(start, end, handler, null);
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
                return new org.objectweb.asm.tree.MethodNode(Opcodes.ASM9, access, name, descriptor, signature, exceptions) {
                    @Override
                    public void visitEnd() {
                        boolean retryQueueAddPending = false;
                        for (org.objectweb.asm.tree.AbstractInsnNode insn = instructions.getFirst(); insn != null; ) {
                            org.objectweb.asm.tree.AbstractInsnNode next = insn.getNext();
                            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call) {
                                if (call.getOpcode() == Opcodes.INVOKEVIRTUAL
                                        && call.owner.equals("java/util/concurrent/PriorityBlockingQueue")
                                        && call.name.equals("poll")
                                        && call.desc.equals("()Ljava/lang/Object;")) {
                                    org.objectweb.asm.tree.InsnList hook = new org.objectweb.asm.tree.InsnList();
                                    hook.add(new org.objectweb.asm.tree.InsnNode(Opcodes.DUP));
                                    hook.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                                    hook.add(new org.objectweb.asm.tree.InsnNode(Opcodes.SWAP));
                                    hook.add(new org.objectweb.asm.tree.MethodInsnNode(
                                            Opcodes.INVOKESTATIC,
                                            VOXY_RENDER_COMPAT,
                                            "beginRenderTask",
                                            "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                            false
                                    ));
                                    instructions.insert(call, hook);
                                } else if (call.getOpcode() == Opcodes.INVOKEVIRTUAL
                                        && call.owner.equals("java/util/concurrent/PriorityBlockingQueue")
                                        && call.name.equals("add")
                                        && call.desc.equals("(Ljava/lang/Object;)Z")) {
                                    retryQueueAddPending = true;
                                }
                            } else if (insn.getOpcode() == Opcodes.POP && retryQueueAddPending) {
                                retryQueueAddPending = false;
                                org.objectweb.asm.tree.InsnList hook = new org.objectweb.asm.tree.InsnList();
                                hook.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
                                hook.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 3));
                                hook.add(new org.objectweb.asm.tree.MethodInsnNode(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_RENDER_COMPAT,
                                        "recordRenderTaskRetry",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                        false
                                ));
                                instructions.insert(insn, hook);
                            } else if (insn.getOpcode() == Opcodes.RETURN) {
                                org.objectweb.asm.tree.InsnList hook = new org.objectweb.asm.tree.InsnList();
                                hook.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ICONST_0));
                                hook.add(new org.objectweb.asm.tree.MethodInsnNode(
                                        Opcodes.INVOKESTATIC,
                                        VOXY_RENDER_COMPAT,
                                        "finishRenderTask",
                                        "(Z)V",
                                        false
                                ));
                                instructions.insertBefore(insn, hook);
                            }
                            insn = next;
                        }
                        if (instructions.size() > 0) {
                            org.objectweb.asm.tree.LabelNode tryStart = new org.objectweb.asm.tree.LabelNode();
                            org.objectweb.asm.tree.LabelNode tryEnd = new org.objectweb.asm.tree.LabelNode();
                            org.objectweb.asm.tree.LabelNode catchHandler = new org.objectweb.asm.tree.LabelNode();
                            instructions.insert(tryStart);
                            instructions.add(tryEnd);
                            instructions.add(catchHandler);
                            instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ICONST_1));
                            instructions.add(new org.objectweb.asm.tree.MethodInsnNode(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_RENDER_COMPAT,
                                    "finishRenderTask",
                                    "(Z)V",
                                    false
                            ));
                            instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ATHROW));
                            tryCatchBlocks.add(new org.objectweb.asm.tree.TryCatchBlockNode(tryStart, tryEnd, catchHandler, null));
                        }
                        accept(method);
                    }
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

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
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
        AnnotationVisitor atArray = inject.visitArray("at");
        AnnotationVisitor at = atArray.visitAnnotation(null, AT);
        at.visit("value", atValue);
        at.visitEnd();
        atArray.visitEnd();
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
                super.visit(version > Opcodes.V21 ? Opcodes.V21 : version, access, name, signature, superName, interfaces);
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
        boolean modelFactory = reader.getClassName().equals(VOXY_MODEL_FACTORY);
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
                if (modelFactory
                        && (access & Opcodes.ACC_STATIC) != 0
                        && name.equals("getColourProvider")
                        && descriptor.equals("(L" + BLOCK + ";)Lnet/minecraft/client/color/block/BlockColor;")) {
                    delegate.visitCode();
                    delegate.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            MINECRAFT,
                            "getInstance",
                            "()L" + MINECRAFT + ";",
                            false
                    );
                    delegate.visitMethodInsn(
                            Opcodes.INVOKEVIRTUAL,
                            MINECRAFT,
                            "getBlockColors",
                            "()L" + BLOCK_COLORS + ";",
                            false
                    );
                    delegate.visitVarInsn(Opcodes.ALOAD, 0);
                    delegate.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            COLOR_COMPAT,
                            "getBlockColor",
                            "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                            false
                    );
                    delegate.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/client/color/block/BlockColor");
                    delegate.visitInsn(Opcodes.ARETURN);
                    delegate.visitMaxs(2, 1);
                    delegate.visitEnd();
                    return null;
                }
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                        if (opcode == Opcodes.GETFIELD
                                && owner.equals(BLOCK_COLORS)
                                && name.equals("blockColors")
                                && descriptor.equals("Lnet/minecraft/core/IdMapper;")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COLOR_COMPAT,
                                    "getColorMapper",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;",
                                    false
                            );
                            super.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/core/IdMapper");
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
            String mapped = mappings.mapClass(internalName);
            if (mapped.equals(SODIUM_FOG_PARAMETERS_NEW)) {
                return SODIUM_FOG_PARAMETERS;
            }
            if (mapped.equals(CHUNK_SECTION_LAYER_NEW)) {
                return RENDER_TYPE;
            }
            return mapped;
        }

        @Override
        public String mapFieldName(String owner, String name, String descriptor) {
            if (owner.equals(mixinClass)) {
                MixinMember shadow = metadata.fields.get(new MemberKey(name, descriptor));
                if (shadow == null) shadow = metadata.fieldsByName.get(name);
                if (shadow != null) {
                    String targetName = stripPrefix(name, shadow.prefix);
                    String mapped = mappings.mapFieldName(metadata.targetOwner(), targetName, shadow.descriptor);
                    return shadow.prefix + mapped;
                }
            }
            return mappings.mapFieldName(owner, name, descriptor);
        }

        @Override
        public String mapMethodName(String owner, String name, String descriptor) {
            if (owner.equals(mixinClass)) {
                MixinMember shadow = metadata.methods.get(new MemberKey(name, descriptor));
                if (shadow == null) shadow = metadata.methodsByName.get(name);
                if (shadow != null) {
                    String targetName = stripPrefix(name, shadow.prefix);
                    String mapped = mappings.mapMethodName(metadata.targetOwner(), targetName, shadow.descriptor);
                    return shadow.prefix + mapped;
                }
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
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor annotationVisitor) {
            return new RoxyAnnotationRemapper(descriptor, annotationVisitor, remapper, metadata);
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
            AnnotationVisitor delegate = av == null ? null : av.visitArray(name);
            if (delegate == null) return null;
            return new AnnotationVisitor(Opcodes.ASM9, delegate) {
                @Override
                public void visit(String ignored, Object value) {
                    if (value instanceof String string) {
                        value = mapString(name, string);
                    }
                    delegate.visit(ignored, remapper.mapValue(value));
                }

                @Override
                public void visitEnum(String ignored, String enumDescriptor, String value) {
                    delegate.visitEnum(ignored, remapper.mapDesc(enumDescriptor), value);
                }

                @Override
                public AnnotationVisitor visitAnnotation(String ignored, String nestedDescriptor) {
                    AnnotationVisitor nested = delegate.visitAnnotation(ignored, remapper.mapDesc(nestedDescriptor));
                    return nested == null ? null : new RoxyAnnotationRemapper(nestedDescriptor, nested, remapper, metadata);
                }

                @Override
                public AnnotationVisitor visitArray(String ignored) {
                    AnnotationVisitor nested = delegate.visitArray(ignored);
                    return nested == null ? null : new RoxyAnnotationRemapper(null, nested, remapper, metadata);
                }
            };
        }

        private String mapString(String name, String value) {
            if (descriptor == null) return value;
            if (descriptor.equals(MIXIN) && name.equals("targets")) {
                return remapper.mappings.mapClassString(value);
            }
            if (name.equals("method") && isInjectionAnnotation(descriptor)) {
                String mapped = remapper.mappings.mapMemberReference(value, metadata.targetOwner());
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
        private final Set<String> targets = new LinkedHashSet<>();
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
