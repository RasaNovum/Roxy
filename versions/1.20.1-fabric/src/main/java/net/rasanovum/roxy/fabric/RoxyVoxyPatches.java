package net.rasanovum.roxy.fabric;

import net.rasanovum.roxy.core.RoxyBytecodePipeline;
import net.rasanovum.roxy.core.RoxyInstanceLockPatch;
import net.rasanovum.roxy.core.RoxyVoxyNodePatches;
import net.rasanovum.roxy.loader.RoxyFramebufferResizePatch;
import net.rasanovum.roxy.loader.RoxyMacOSGraphicsPatch;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RoxyVoxyPatches {
    static final String AT = "Lorg/spongepowered/asm/mixin/injection/At;";
    static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";

    static final String COLOR_COMPAT = "net/rasanovum/roxy/bridge/RoxyColorBridge";
    static final String POSE_STACK_COMPAT = "net/rasanovum/roxy/bridge/RoxyPoseStackBridge";
    static final String RESOURCE_LOCATION_COMPAT = "net/rasanovum/roxy/bridge/RoxyResourceLocationBridge";
    static final String COLOR_HELPER_NEW = "net/minecraft/class_9848";
    static final String MINECRAFT = "net/minecraft/client/Minecraft";
    static final String MINECRAFT_LEVEL_RENDERER = "net/minecraft/client/renderer/LevelRenderer";
    static final String GAME_RENDERER = "net/minecraft/client/renderer/GameRenderer";
    static final String RESOURCE_LOCATION = "net/minecraft/resources/ResourceLocation";
    static final String BLOCK_STATE = "net/minecraft/world/level/block/state/BlockState";
    static final String BLOCK = "net/minecraft/world/level/block/Block";
    static final String LIQUID_BLOCK = "net/minecraft/world/level/block/LiquidBlock";
    static final String BLOCK_STATE_COMPAT = "net/rasanovum/roxy/bridge/RoxyBlockStateBridge";
    static final String FLUID_STATE_COMPAT = "net/rasanovum/roxy/bridge/RoxyFluidStateBridge";
    static final String COMPOUND_TAG = "net/minecraft/nbt/CompoundTag";
    static final String COMPOUND_TAG_COMPAT = "net/rasanovum/roxy/bridge/RoxyCompoundTagBridge";
    static final String TEXTURE_ATLAS = "net/minecraft/client/renderer/texture/TextureAtlas";
    static final String TEXTURE_ATLAS_COMPAT = "net/rasanovum/roxy/bridge/RoxyTextureAtlasBridge";
    static final String VOXY_TEXTURE_BAKERY = "me/cortex/voxy/client/core/model/bakery/SoftwareModelTextureBakery";
    static final String VOXY_MODEL_FACTORY = "me/cortex/voxy/client/core/model/ModelFactory";
    static final String TEXTURE_COMPAT = "net/rasanovum/roxy/bridge/RoxyTextureBridge";
    static final String VOXY_RASTERIZER = "Lme/cortex/voxy/client/core/model/bakery/SoftwareRasterizer;";
    static final String VOXY_LIGHT_MAP_HELPER = "me/cortex/voxy/client/core/rendering/util/LightMapHelper";
    static final String LIGHT_MAP_COMPAT = "net/rasanovum/roxy/bridge/RoxyLightMapBridge";
    static final String VOXY_IRIS_PIPELINE_MIXIN = "me/cortex/voxy/client/mixin/iris/MixinIrisRenderingPipeline";
    static final String VOXY_IRIS_SHADER_PATCH = "me/cortex/voxy/client/iris/IrisShaderPatch";
    static final String VOXY_IRIS_SAMPLERS = "me/cortex/voxy/client/iris/VoxySamplers";
    static final String VOXY_IRIS_SAMPLER_HOLDER = "me/cortex/voxy/client/iris/IrisVoxyRenderPipelineData$2";
    static final String VOXY_IRIS_PIPELINE_DATA = "me/cortex/voxy/client/iris/IrisVoxyRenderPipelineData";
    static final String IRIS_SAMPLER_HOLDER = "net/irisshaders/iris/gl/sampler/SamplerHolder";
    static final String IRIS_GL_SAMPLER = "net/irisshaders/iris/gl/sampler/GlSampler";
    static final String IRIS_SAMPLER_COMPAT = "net/rasanovum/roxy/compat/RoxyIrisCompat";
    static final String GSON_BUILDER = "com/google/gson/GsonBuilder";
    static final String GSON_STRICTNESS = "com/google/gson/Strictness";
    static final String VOXY_VERTEX_CONSUMER = "me/cortex/voxy/client/core/model/bakery/ReuseVertexConsumer";
    static final String VOXY_VERTEX_CONSUMER_COMPAT = "net/rasanovum/roxy/bridge/RoxyBakedQuadBridge";
    static final String VOXY_ICE_MODEL_COMPAT = "net/rasanovum/roxy/bridge/RoxyIceModelBridge";
    static final String BAKED_MODEL = "net/minecraft/client/resources/model/BakedModel";
    static final String BAKED_QUAD = "net/minecraft/client/renderer/block/model/BakedQuad";
    static final String TEXTURE_ATLAS_SPRITE = "net/minecraft/client/renderer/texture/TextureAtlasSprite";
    static final String DIRECTION = "net/minecraft/core/Direction";
    static final String RANDOM_SOURCE = "net/minecraft/util/RandomSource";
    static final String RENDER_SHAPE = "net/minecraft/world/level/block/RenderShape";
    static final String POSE_STACK = "com/mojang/blaze3d/vertex/PoseStack";
    static final String QUATERNION_FC = "Lorg/joml/Quaternionfc;";
    static final String MATRIX4FC = "Lorg/joml/Matrix4fc;";
    static final String GL_STATE_MANAGER_NEW = "com/mojang/blaze3d/opengl/GlStateManager";
    static final String GL_STATE_MANAGER_1_20_1 = "com/mojang/blaze3d/platform/GlStateManager";
    static final String VOXY_CLIENT_INSTANCE = "me/cortex/voxy/client/VoxyClientInstance";
    static final String VOXY_COMMANDS = "me/cortex/voxy/client/VoxyCommands";
    static final String VOXY_CONFIG = "me/cortex/voxy/client/config/VoxyConfig";
    static final String VOXY_VIEWPORT = "me/cortex/voxy/client/core/rendering/Viewport";
    static final String VOXY_IRIS_RENDER_PIPELINE = "me/cortex/voxy/client/core/IrisVoxyRenderPipeline";
    static final String VOXY_MDIC_SECTION_RENDERER =
            "me/cortex/voxy/client/core/rendering/section/backend/mdic/MDICSectionRenderer";
    static final String VOXY_WORLD_IMPORTER = "me/cortex/voxy/commonImpl/importers/WorldImporter";
    static final String SODIUM_FOG_PARAMETERS_NEW = "net/caffeinemc/mods/sodium/client/util/FogParameters";
    static final String SODIUM_FOG_PARAMETERS = "net/rasanovum/roxy/fog/RoxyFogParameters";
    static final String CHUNK_SECTION_LAYER_NEW = "net/minecraft/class_11515";
    static final String RENDER_TYPE = "net/minecraft/client/renderer/RenderType";
    static final String ITEM_BLOCK_RENDER_TYPES = "net/minecraft/client/renderer/ItemBlockRenderTypes";
    static final String RENDER_TYPE_COMPAT = "net/rasanovum/roxy/bridge/RoxyRenderTypeBridge";

    private RoxyVoxyPatches() {
    }

    public static void register(RoxyBytecodePipeline.Builder builder) {
        builder.aliasClass(SODIUM_FOG_PARAMETERS_NEW, SODIUM_FOG_PARAMETERS);
        builder.aliasClass(CHUNK_SECTION_LAYER_NEW, RENDER_TYPE);

        builder.addGlobalMojmapPatch(RoxyVoxyPatches::patchClasspathDirectoryScan);
        builder.addGlobalMojmapPatch(RoxyVoxyPatches::patchMinecraftVersionBridges);
        builder.addGlobalMojmapPatch(RoxyVoxyPatches::patchVoxyJomlMemoryAccess);

        builder.addClassPatch("me/cortex/voxy/common/world/other/Mapper", RoxyVoxyPatches::patchVoxyMissingStates);
        builder.addClassPatch("me/cortex/voxy/commonImpl/VoxyInstance", RoxyInstanceLockPatch::patch);
        builder.addClassPatch(VOXY_MODEL_FACTORY, RoxyVoxyPatches::patchVoxyTextureTintUpload);
        builder.addClassPatch("me/cortex/voxy/client/core/NormalRenderPipeline", RoxyVoxyPatches::patchVoxyNormalFog);
        builder.addClassPatch(VOXY_MDIC_SECTION_RENDERER, RoxyVoxyPatches::patchVoxyTerrainFogUpload);
        builder.addClassPatch("me/cortex/voxy/client/core/SSAO", RoxyVoxyPatches::patchVoxySsaoFogUpload);
        builder.addClassPatch("me/cortex/voxy/client/core/NormalRenderPipeline", RoxyVoxyPatches::patchVoxyNormalFogSetup);
        builder.addClassPatch(RoxyFramebufferResizePatch.NORMAL_RENDER_PIPELINE, RoxyFramebufferResizePatch::patchNormalRenderPipeline);
        builder.addClassPatch(RoxyMacOSGraphicsPatch.VOXY_CLIENT, RoxyMacOSGraphicsPatch::patchVoxyClient);
        builder.addClassPatch(VOXY_TEXTURE_BAKERY, RoxyVoxyPatches::patchVoxyTextureSetup);
        builder.addClassPatch(VOXY_TEXTURE_BAKERY, RoxyVoxyPatches::patchVoxyBakedModel);
        builder.addClassPatch(VOXY_MODEL_FACTORY, RoxyVoxyPatches::patchVoxyModelTinting);
        builder.addClassPatch("me/cortex/voxy/client/core/model/bakery/SoftwareRasterizer", RoxyVoxyPatches::patchVoxyModelTinting);
        builder.addClassPatch(VOXY_MODEL_FACTORY, RoxyVoxyPatches::patchVoxyModelFactory);
        builder.addClassPatch(VOXY_MODEL_FACTORY, RoxyVoxyPatches::patchVoxyIceModelFlags);
        builder.addClassPatch(VOXY_MODEL_FACTORY, RoxyVoxyPatches::patchVoxyFluidClassification);
        builder.addClassPatch(VOXY_TEXTURE_BAKERY, RoxyVoxyPatches::patchVoxyFluidClassification);
        builder.addClassPatch(VOXY_TEXTURE_BAKERY, RoxyVoxyPatches::patchVoxyMetaFromLayer);
        builder.addClassPatch(VOXY_VERTEX_CONSUMER, RoxyVoxyPatches::patchVoxyVertexConsumer);
        builder.addClassPatch(VOXY_LIGHT_MAP_HELPER, RoxyVoxyPatches::patchVoxyLightMapHelper);
        builder.addClassPatch(VOXY_IRIS_PIPELINE_MIXIN, RoxyVoxyPatches::patchVoxyIrisPipeline);
        builder.addClassPatch("me/cortex/voxy/client/mixin/iris/MixinProgramSet", RoxyVoxyPatches::patchLegacyIrisConstructorCallbacks);
        builder.addClassPatch(VOXY_IRIS_PIPELINE_MIXIN, RoxyVoxyPatches::patchLegacyIrisConstructorCallbacks);
        builder.addClassPatch(VOXY_IRIS_RENDER_PIPELINE, RoxyVoxyPatches::patchVoxyIrisDepthOutput);
        builder.addClassPatch(VOXY_IRIS_SAMPLERS, RoxyVoxyPatches::patchVoxyIrisSamplers);
        builder.addClassPatch(VOXY_IRIS_SAMPLER_HOLDER, RoxyVoxyPatches::patchVoxyIrisSamplerHolder);
        builder.addClassPatch(VOXY_IRIS_SHADER_PATCH, RoxyVoxyPatches::patchVoxyGsonCompatibility);
        builder.addClassPatch(VOXY_CLIENT_INSTANCE, RoxyVoxyPatches::patchVoxyIntegratedServerWorldPath);
        builder.addClassPatch(VOXY_COMMANDS, RoxyVoxyPatches::patchVoxyIntegratedServerWorldPath);
        builder.addClassPatch(VOXY_CONFIG, RoxyVoxyPatches::patchVoxyConfigDefaults);
        builder.addClassPatch("me/cortex/voxy/client/DebugEntries", RoxyVoxyPatches::patchVoxyDebugEntries);
        builder.addClassPatch("me/cortex/voxy/client/mixin/sodium/MixinRenderSectionManager", RoxyVoxyPatches::patchEmbeddiumSectionManager);
        builder.addClassPatch("me/cortex/voxy/client/mixin/minecraft/MixinClientChunkCache", RoxyVoxyPatches::patchChunkUnloadCallback);
        builder.addClassPatch("me/cortex/voxy/client/mixin/minecraft/MixinClientPacketListener", RoxyVoxyPatches::patchLoginSessionHook);

        RoxyVoxyNodePatches.register(builder, false);

        builder.addPostClassMojmapPatch(RoxyVoxyPatches::patchThirdPartyCompat);
        builder.addPostClassMojmapPatch(RoxyVoxyPatches::patchEmbeddiumColorMixer);
        builder.addPostClassMojmapPatch(RoxyVoxyPatches::relocateLegacyCaffeine);
        builder.addPostClassMojmapPatch(RoxyVoxyPatches::patchJava17Api);
    }

    private static byte[] patchEmbeddiumSectionManager(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/mixin/sodium/MixinRenderSectionManager")) return input;
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        for (var field : node.fields) {
            if (field.name.equals("level")) field.name = "world";
        }
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                if (instruction instanceof FieldInsnNode field
                        && field.owner.equals(node.name) && field.name.equals("level")) {
                    field.name = "world";
                }
            }
            if (method.name.equals("voxy$resetChunkTracker")) {
                method.desc = method.desc.replace("Lnet/caffeinemc/mods/sodium/client/render/chunk/translucent_sorting/SortBehavior;", "");
                method.localVariables = null;
                method.parameters = null;
                method.visibleParameterAnnotations = null;
                method.invisibleParameterAnnotations = null;
                for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                    if (instruction instanceof VarInsnNode variable && variable.var >= 4) variable.var--;
                }
            }
            if (method.name.equals("voxy$updateOnUpload")) {
                method.desc = method.desc.substring(0, method.desc.length() - 1) + "V";
                for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; ) {
                    AbstractInsnNode next = instruction.getNext();
                    if (instruction instanceof MethodInsnNode call
                            && call.name.equals("setInfo") && call.desc.endsWith(")Z")) {
                        call.desc = call.desc.substring(0, call.desc.length() - 1) + "V";
                        AbstractInsnNode branch = nextRealInstruction(call.getNext());
                        if (branch instanceof JumpInsnNode jump && jump.getOpcode() == Opcodes.IFNE) {
                            jump.setOpcode(Opcodes.GOTO);
                        }
                    }
                    if (instruction.getOpcode() == Opcodes.IRETURN) {
                        method.instructions.insertBefore(instruction, new InsnNode(Opcodes.POP));
                        method.instructions.set(instruction, new InsnNode(Opcodes.RETURN));
                    }
                    instruction = next;
                }
                if (method.visibleAnnotations != null) {
                    for (AnnotationNode annotation : method.visibleAnnotations) rewriteSetInfoTarget(annotation);
                }
                if (method.invisibleAnnotations != null) {
                    for (AnnotationNode annotation : method.invisibleAnnotations) rewriteSetInfoTarget(annotation);
                }
            }
        }
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    @SuppressWarnings("unchecked")
    private static void rewriteSetInfoTarget(AnnotationNode annotation) {
        if (annotation.values == null) return;
        for (int i = 1; i < annotation.values.size(); i += 2) {
            Object value = annotation.values.get(i);
            if (value instanceof AnnotationNode nested) {
                rewriteSetInfoTarget(nested);
            } else if (value instanceof List<?> list) {
                List<Object> mutable = (List<Object>) list;
                for (int j = 0; j < mutable.size(); j++) {
                    Object elem = mutable.get(j);
                    if (elem instanceof AnnotationNode nested) {
                        rewriteSetInfoTarget(nested);
                    } else if (elem instanceof String text && text.contains("RenderSection;setInfo(") && text.endsWith(")Z")) {
                        mutable.set(j, text.substring(0, text.length() - 1) + "V");
                    }
                }
            } else if (value instanceof String text && text.contains("RenderSection;setInfo(") && text.endsWith(")Z")) {
                annotation.values.set(i, text.substring(0, text.length() - 1) + "V");
            }
        }
    }

    private static byte[] patchEmbeddiumColorMixer(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] changed = {false};
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean isInterface) {
                        if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals("net/caffeinemc/mods/sodium/api/util/ColorMixer")
                                && method.equals("mix")
                                && desc.equals("(III)I")) {
                            changed[0] = true;
                            super.visitMethodInsn(opcode, COLOR_COMPAT, method, desc, false);
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                    }
                };
            }
        }, 0);
        return changed[0] ? writer.toByteArray() : input;
    }

    private static byte[] relocateLegacyCaffeine(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        Remapper remapper = new Remapper() {
            @Override
            public String map(String name) {
                return name.replace("net/caffeinemc/mods/sodium/client/", "me/jellysquid/mods/sodium/client/")
                        .replace("net/caffeinemc/mods/lithium/", "me/jellysquid/mods/lithium/");
            }

            @Override
            public Object mapValue(Object value) {
                if (value instanceof String text) {
                    return text.replace("net/caffeinemc/mods/sodium/client/", "me/jellysquid/mods/sodium/client/")
                            .replace("net.caffeinemc.mods.sodium.client.", "me.jellysquid.mods.sodium.client.")
                            .replace("net/caffeinemc/mods/lithium/", "me/jellysquid/mods/lithium/")
                            .replace("net.caffeinemc.mods.lithium.", "me.jellysquid.mods.lithium.");
                }
                return super.mapValue(value);
            }
        };
        reader.accept(new ClassRemapper(writer, remapper), 0);
        return writer.toByteArray();
    }

    private static byte[] patchChunkUnloadCallback(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/mixin/minecraft/MixinClientChunkCache")) return input;
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.SKIP_FRAMES);
        boolean found = false;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("voxy$captureChunkBeforeUnload")) continue;
            if (!method.desc.equals("(Lnet/minecraft/world/level/ChunkPos;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V")) {
                throw new IllegalStateException("Roxy: unsupported Voxy chunk unload callback descriptor " + method.desc);
            }
            found = true;
            method.desc = "(IILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
            method.localVariables = null;
            method.parameters = null;
            method.visibleParameterAnnotations = null;
            method.invisibleParameterAnnotations = null;
            for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
                if (instruction instanceof VarInsnNode variable && variable.var >= 2) variable.var++;
            }
            int converted = 0;
            for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; ) {
                AbstractInsnNode next = instruction.getNext();
                if (instruction instanceof VarInsnNode variable
                        && variable.getOpcode() == Opcodes.ALOAD && variable.var == 1) {
                    AbstractInsnNode after = nextRealInstruction(variable.getNext());
                    if (!(after instanceof FieldInsnNode field)
                            || field.getOpcode() != Opcodes.GETFIELD
                            || !field.owner.equals("net/minecraft/world/level/ChunkPos")
                            || !field.desc.equals("I") || !(field.name.equals("x") || field.name.equals("z"))) {
                        throw new IllegalStateException("Roxy: unsupported Voxy chunk unload coordinate access");
                    }
                    method.instructions.set(variable, new VarInsnNode(Opcodes.ILOAD, field.name.equals("x") ? 1 : 2));
                    next = field.getNext();
                    method.instructions.remove(field);
                    converted++;
                }
                instruction = next;
            }
            if (converted != 2) {
                throw new IllegalStateException("Roxy: unsupported Voxy chunk unload coordinate count " + converted);
            }
        }
        if (!found) throw new IllegalStateException("Roxy: Voxy chunk unload callback is missing");
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchLoginSessionHook(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/mixin/minecraft/MixinClientPacketListener")) return input;
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        for (MethodNode method : node.methods) {
            if (method.visibleAnnotations == null) continue;
            for (AnnotationNode annotation : method.visibleAnnotations) {
                if (!annotation.desc.equals(INJECT) || annotation.values == null) continue;
                for (int i = 0; i < annotation.values.size(); i += 2) {
                    if (!annotation.values.get(i).equals("at")) continue;
                    Object atValue = annotation.values.get(i + 1);
                    if (atValue instanceof List<?> list) {
                        for (Object value : list) {
                            if (value instanceof AnnotationNode atNode) {
                                atNode.values = new ArrayList<>(List.of("value", "HEAD"));
                            }
                        }
                    } else if (atValue instanceof AnnotationNode atNode) {
                        atNode.values = new ArrayList<>(List.of("value", "HEAD"));
                    }
                }
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchLegacyIrisConstructorCallbacks(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String programMixin = "me/cortex/voxy/client/mixin/iris/MixinProgramSet";
        if (!reader.getClassName().equals(programMixin) && !reader.getClassName().equals(VOXY_IRIS_PIPELINE_MIXIN)) return input;
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        String program = "net/irisshaders/iris/shaderpack/programs/ProgramSet";
        String pipeline = "net/irisshaders/iris/pipeline/IrisRenderingPipeline";
        String printer = "net/irisshaders/iris/pipeline/transform/ShaderPrinter";
        String source = "net/irisshaders/iris/shaderpack/programs/ComputeSource";
        String stage = "net/irisshaders/iris/shaderpack/texture/TextureStage";
        String compute = "net/irisshaders/iris/gl/program/ComputeProgram";
        String callback = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
        for (MethodNode method : node.methods) {
            if (!method.name.equals("voxy$injectPatchMaker")
                    && !method.name.equals("voxy$injectPatchDataStore")
                    && !method.name.equals("voxy$injectPipeline")) continue;
            if (method.visibleAnnotations == null || !method.visibleAnnotations.removeIf(a -> a.desc.equals(INJECT))) {
                throw new IllegalStateException("Roxy: missing Voxy Iris constructor callback " + method.name);
            }
            method.visibleAnnotations.add(new AnnotationNode("Lorg/spongepowered/asm/mixin/Unique;"));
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
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        if (node.name.equals(VOXY_WORLD_IMPORTER)) {
            for (MethodNode method : node.methods) {
                for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; ) {
                    AbstractInsnNode next = instruction.getNext();
                    if (instruction instanceof MethodInsnNode builder
                            && builder.owner.equals("org/apache/commons/compress/archivers/zip/ZipFile")
                            && builder.name.equals("builder")) {
                        AbstractInsnNode file = nextRealInstruction(builder.getNext());
                        AbstractInsnNode setFile = nextRealInstruction(file == null ? null : file.getNext());
                        AbstractInsnNode cast = nextRealInstruction(setFile == null ? null : setFile.getNext());
                        AbstractInsnNode get = nextRealInstruction(cast == null ? null : cast.getNext());
                        if (!(file instanceof VarInsnNode)
                                || !(setFile instanceof MethodInsnNode setter) || !setter.name.equals("setFile")
                                || !(cast instanceof TypeInsnNode type) || type.getOpcode() != Opcodes.CHECKCAST
                                || !(get instanceof MethodInsnNode getter) || !getter.name.equals("get")) {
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
                    public void visitMethodInsn(int opcode, String owner, String mName, String mDesc, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEINTERFACE && owner.equals("com/mojang/serialization/DataResult")) {
                            if ((mName.equals("isError") || mName.equals("hasResultOrPartial")) && mDesc.equals("()Z")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyDataResultBridge", mName,
                                        "(Lcom/mojang/serialization/DataResult;)Z", false);
                                return;
                            }
                            if ((mName.equals("getOrThrow") || mName.equals("getPartialOrThrow"))
                                    && mDesc.equals("()Ljava/lang/Object;")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxyhost/RoxyDataResultBridge", mName,
                                        "(Lcom/mojang/serialization/DataResult;)Ljava/lang/Object;", false);
                                return;
                            }
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, mName, mDesc, false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/apache/commons/lang3/stream/Streams")
                                && mName.equals("of") && mDesc.equals("([Ljava/lang/Object;)Ljava/util/stream/Stream;")) {
                            super.visitMethodInsn(opcode, "java/util/Arrays", "stream", mDesc, false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/lwjgl/system/windows/Kernel32")) {
                            if (mName.equals("getLibrary") && mDesc.equals("()Lorg/lwjgl/system/SharedLibrary;")) {
                                super.visitMethodInsn(opcode, "net/rasanovum/roxyhost/RoxyLegacyNativeBridge", "kernel32", mDesc, false);
                                return;
                            }
                            if (mName.equals("GetCurrentThread") && mDesc.equals("()J")) {
                                super.visitMethodInsn(opcode, "net/rasanovum/roxyhost/RoxyLegacyNativeBridge", "currentThread", mDesc, false);
                                return;
                            }
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/lwjgl/system/APIUtil")
                                && mName.equals("apiGetFunctionAddressOptional")
                                && mDesc.equals("(Lorg/lwjgl/system/SharedLibrary;Ljava/lang/String;)J")) {
                            super.visitMethodInsn(opcode, "net/rasanovum/roxyhost/RoxyLegacyNativeBridge", "optionalAddress", mDesc, false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("org/lwjgl/system/JNI")
                                && mName.equals("invokePPCI") && mDesc.equals("(JJSJ)I")) {
                            super.visitMethodInsn(opcode, owner, "invokePPI", mDesc, false);
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, mName, mDesc, isInterface);
                    }
                };
            }
        });
        return writer.toByteArray();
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
                if (value instanceof Handle handle && handle.getTag() == Opcodes.H_INVOKESTATIC
                        && isJava17Shim(handle.getOwner(), handle.getName(), handle.getDesc())) {
                    return new Handle(Opcodes.H_INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyJava17Bridge",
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

    private static byte[] patchVoxyJomlMemoryAccess(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String className = reader.getClassName();
        if (!className.startsWith("me/cortex/voxy/")) return input;

        ClassWriter writer = new ClassWriter(reader, 0);
        boolean[] changed = {false};
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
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

    private static byte[] patchClasspathDirectoryScan(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        boolean[] changed = {false};
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if ((access & Opcodes.ACC_STATIC) != 0
                        && name.equals("collectAllClasses")
                        && descriptor.equals("(Ljava/lang/String;)Ljava/util/List;")) {
                    changed[0] = true;
                    method.visitCode();
                    method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/List", "of", "()Ljava/util/List;", true);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(1, 1);
                    method.visitEnd();
                    return null;
                }
                return method;
            }
        }, 0);
        return changed[0] ? writer.toByteArray() : input;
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
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        var method = node.methods.stream().filter(m -> m.name.equals("loadFromStorage") && m.desc.equals("()V"))
                .findFirst().orElseThrow(() -> new IllegalStateException("Unsupported Voxy mapping loader"));
        AbstractInsnNode start = null;
        for (AbstractInsnNode instruction : method.instructions) {
            if (instruction instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW && type.desc.equals("java/util/Random")) {
                if (start != null) throw new IllegalStateException("Ambiguous Voxy missing-state recovery");
                start = instruction;
            }
        }
        if (start == null) throw new IllegalStateException("Unsupported Voxy missing-state recovery");
        LabelNode end = null;
        int missingLocal = -1;
        for (AbstractInsnNode instruction = start.getPrevious(); instruction != null; instruction = instruction.getPrevious()) {
            if (instruction instanceof JumpInsnNode jump) {
                if (jump.getOpcode() != Opcodes.IFNE || !(jump.getPrevious() instanceof MethodInsnNode call)
                        || !call.owner.equals("java/util/List") || !call.name.equals("isEmpty")) {
                    throw new IllegalStateException("Unsupported Voxy missing-state branch");
                }
                end = jump.label;
                if (!(call.getPrevious() instanceof VarInsnNode local) || local.getOpcode() != Opcodes.ALOAD) {
                    throw new IllegalStateException("Unsupported Voxy missing-state list");
                }
                missingLocal = local.var;
                break;
            }
        }
        if (end == null || method.instructions.indexOf(end) <= method.instructions.indexOf(start)) {
            throw new IllegalStateException("Unsupported Voxy missing-state branch target");
        }
        AbstractInsnNode continuation = end.getNext();
        while (continuation != null && continuation.getOpcode() < 0) continuation = continuation.getNext();
        if (!(continuation instanceof VarInsnNode entries) || entries.getOpcode() != Opcodes.ALOAD
                || !(entries.getNext() instanceof MethodInsnNode stream)
                || !stream.owner.equals("java/util/List") || !stream.name.equals("stream")) {
            throw new IllegalStateException("Unsupported Voxy indexed-state list");
        }
        InsnList replacement = new InsnList();
        replacement.add(new VarInsnNode(Opcodes.ALOAD, missingLocal));
        replacement.add(new VarInsnNode(Opcodes.ALOAD, entries.var));
        replacement.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "net/rasanovum/roxy/bridge/RoxyMissingStateBridge", "retainMissingIds", "(Ljava/util/List;Ljava/util/List;)V", false));
        method.instructions.insertBefore(start, replacement);
        while (start != end) {
            AbstractInsnNode next = start.getNext();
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
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("processTextureBakeResult")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals("me/cortex/voxy/client/core/model/MipGen") && called.equals("putTextures")) {
                            super.visitVarInsn(Opcodes.ALOAD, 6);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyTextureTintBridge", "putTextures",
                                    "(Z[Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V", false);
                            matches[0]++;
                        } else {
                            super.visitMethodInsn(opcode, owner, called, desc, itf);
                        }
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
                if (name.equals("<init>")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitFieldInsn(int opcode, String owner, String field, String desc) {
                            super.visitFieldInsn(opcode, owner, field, desc);
                            if (opcode == Opcodes.GETFIELD && owner.equals(VOXY_CONFIG) && field.equals("useEnvironmentalFog") && desc.equals("Z")) {
                                super.visitInsn(Opcodes.POP);
                                super.visitInsn(Opcodes.ICONST_1);
                                matches[0]++;
                            }
                        }
                    };
                }
                if (!name.equals("finish")
                        || !descriptor.equals("(Lme/cortex/voxy/client/core/rendering/Viewport;III)V")) {
                    return method;
                }
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean itf) {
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
        if (matches[0] != 1 || matches[1] != 1 || matches[2] != 4 || matches[3] != 1) {
            throw new IllegalStateException("Unsupported Voxy normal fog pipeline");
        }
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
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDesc) {
                        if (opcode == Opcodes.PUTFIELD
                                && owner.equals(VOXY_CONFIG)
                                && fieldName.equals("useEnvironmentalFog")
                                && fieldDesc.equals("Z")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitInsn(Opcodes.ICONST_0);
                        }
                        super.visitFieldInsn(opcode, owner, fieldName, fieldDesc);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyDebugEntries(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals("me/cortex/voxy/client/DebugEntries")) return input;
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                if (name.equals("init") || name.equals("onRebuild")) {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    method.visitCode();
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 2);
                    method.visitEnd();
                    return null;
                }
                return super.visitMethod(access, name, descriptor, signature, exceptions);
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDesc, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("net/minecraft/client/server/IntegratedServer")
                                && (methodName.equals("a") || methodName.equals("method_27050"))
                                && methodDesc.equals("(Lnet/minecraft/world/level/storage/LevelResource;)Ljava/nio/file/Path;")) {
                            methodName = "getWorldPath";
                        }
                        super.visitMethodInsn(opcode, owner, methodName, methodDesc, isInterface);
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    private boolean skippedLenientStrictness;

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDesc) {
                        if (opcode == Opcodes.GETSTATIC
                                && owner.equals(GSON_STRICTNESS)
                                && fieldName.equals("LENIENT")
                                && fieldDesc.equals("L" + GSON_STRICTNESS + ";")) {
                            skippedLenientStrictness = true;
                            return;
                        }
                        super.visitFieldInsn(opcode, owner, fieldName, fieldDesc);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDesc, boolean isInterface) {
                        if (skippedLenientStrictness
                                && opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(GSON_BUILDER)
                                && methodName.equals("setStrictness")
                                && methodDesc.equals("(L" + GSON_STRICTNESS + ";)L" + GSON_BUILDER + ";")) {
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
                        super.visitMethodInsn(opcode, owner, methodName, methodDesc, isInterface);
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDesc) {
                        if (opcode == Opcodes.GETFIELD
                                && owner.equals(TEXTURE_ATLAS)
                                && fieldDesc.equals("I")
                                && (fieldName.equals("field_64244") || fieldName.equals("maxSupportedTextureSize"))) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    TEXTURE_ATLAS_COMPAT,
                                    "getMaxSupportedTextureSize",
                                    "(Ljava/lang/Object;)I",
                                    false
                            );
                        } else if (opcode == Opcodes.GETSTATIC
                                && owner.equals(RENDER_TYPE)
                                && fieldDesc.equals("L" + RENDER_TYPE + ";")) {
                            String method = switch (fieldName) {
                                case "field_60923", "SOLID" -> "solid";
                                case "field_60925", "CUTOUT" -> "cutout";
                                case "field_60926", "TRANSLUCENT" -> "translucent";
                                case "field_60927", "TRIPWIRE" -> "tripwire";
                                case "CUTOUT_MIPPED" -> "cutoutMipped";
                                default -> null;
                            };
                            if (method == null) {
                                super.visitFieldInsn(opcode, owner, fieldName, fieldDesc);
                            } else {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, owner, method, "()" + fieldDesc, false);
                            }
                        } else {
                            super.visitFieldInsn(opcode, owner, fieldName, fieldDesc);
                        }
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDesc, boolean isInterface) {
                        if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals("me/cortex/voxy/client/DebugEntries")
                                && methodName.equals("init")
                                && methodDesc.equals("()V")) {
                            return;
                        } else if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals(MINECRAFT)
                                && methodName.equals("method_61966")
                                && methodDesc.equals("()Lnet/minecraft/class_9779;")) {
                            super.visitMethodInsn(opcode, owner, "getFrameTime", "()F", false);
                        } else if (opcode == Opcodes.INVOKEINTERFACE && owner.equals("net/minecraft/class_9779")
                                && methodName.equals("method_60637") && methodDesc.equals("(Z)F")) {
                            super.visitInsn(Opcodes.POP);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals("net/minecraft/client/multiplayer/ServerData")
                                && methodName.equals("method_52811") && methodDesc.equals("()Z")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";", false);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MINECRAFT, "isConnectedToRealms", "()Z", false);
                        } else if (opcode == Opcodes.INVOKESTATIC && owner.equals(RESOURCE_LOCATION)
                                && methodName.equals("method_60654") && methodDesc.equals("(Ljava/lang/String;)L" + RESOURCE_LOCATION + ";")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, RESOURCE_LOCATION_COMPAT, "parse", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKESTATIC && owner.equals(RESOURCE_LOCATION)
                                && methodName.equals("method_60655") && methodDesc.equals("(Ljava/lang/String;Ljava/lang/String;)L" + RESOURCE_LOCATION + ";")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, RESOURCE_LOCATION_COMPAT, "fromNamespaceAndPath", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKESTATIC && owner.equals("net/minecraft/nbt/NbtAccounter")
                                && methodName.equals("method_53898") && methodDesc.equals("()Lnet/minecraft/nbt/NbtAccounter;")) {
                            super.visitFieldInsn(Opcodes.GETSTATIC, owner, "UNLIMITED", "Lnet/minecraft/nbt/NbtAccounter;");
                        } else if (opcode == Opcodes.INVOKESTATIC && owner.equals("net/minecraft/nbt/NbtIo")
                                && methodName.equals("readCompressed")
                                && methodDesc.equals("(Ljava/io/InputStream;Lnet/minecraft/nbt/NbtAccounter;)Lnet/minecraft/nbt/CompoundTag;")) {
                            super.visitInsn(Opcodes.POP);
                            super.visitMethodInsn(opcode, owner, methodName, "(Ljava/io/InputStream;)Lnet/minecraft/nbt/CompoundTag;", false);
                        } else if (owner.equals(GL_STATE_MANAGER_NEW)) {
                            super.visitMethodInsn(opcode, GL_STATE_MANAGER_1_20_1, methodName, methodDesc, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(GAME_RENDERER)
                                && methodName.equals("getFov")
                                && methodDesc.equals("(Lnet/minecraft/client/Camera;FZ)F")) {
                            super.visitMethodInsn(opcode, owner, "roxy$getFov", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(GAME_RENDERER)
                                && methodName.equals("getProjectionMatrix")
                                && methodDesc.equals("(F)Lorg/joml/Matrix4f;")) {
                            super.visitMethodInsn(opcode, owner, "roxy$getProjectionMatrix", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(DIRECTION)
                                && methodName.equals("method_62675")
                                && methodDesc.equals("()Lnet/minecraft/core/Vec3i;")) {
                            super.visitMethodInsn(opcode, owner, "getNormal", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals(COLOR_HELPER_NEW)
                                && methodName.equals("method_75599")
                                && methodDesc.equals("(F)I")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COLOR_COMPAT,
                                    "linearToSrgbChannel",
                                    "(F)I",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals(ITEM_BLOCK_RENDER_TYPES)
                                && methodDesc.equals("(Lnet/minecraft/world/level/material/FluidState;)L" + RENDER_TYPE + ";")) {
                            super.visitMethodInsn(opcode, owner, "getRenderLayer", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals(ITEM_BLOCK_RENDER_TYPES)
                                && (methodName.equals("getChunkRenderType") || methodName.equals("method_23679"))
                                && methodDesc.equals("(L" + BLOCK_STATE + ";)L" + RENDER_TYPE + ";")) {
                            super.visitInsn(Opcodes.DUP);
                            super.visitMethodInsn(opcode, owner, "getChunkRenderType", methodDesc, isInterface);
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
                                && methodName.equals("get")
                                && methodDesc.equals("(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;")) {
                            super.visitInsn(Opcodes.DUP2);
                            super.visitInsn(Opcodes.POP);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, owner, "key", "()Lnet/minecraft/resources/ResourceKey;", true);
                            super.visitInsn(Opcodes.SWAP);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/resources/ResourceKey", "create",
                                    "(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceKey;", false);
                            super.visitMethodInsn(opcode, owner, "getHolder", "(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;", true);
                        } else if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals("net/minecraft/core/Registry")
                                && methodName.equals("getOrThrow")
                                && methodDesc.equals("(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/core/Holder$Reference;")) {
                            super.visitMethodInsn(opcode, owner, "getHolderOrThrow", methodDesc, true);
                        } else if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals("net/minecraft/WorldVersion")
                                && (methodName.equals("comp_4026") || methodName.equals("dataVersion"))
                                && methodDesc.equals("()Lnet/minecraft/world/level/storage/DataVersion;")) {
                            super.visitMethodInsn(opcode, owner, "getDataVersion", methodDesc, true);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("net/minecraft/world/level/storage/DataVersion")
                                && (methodName.equals("comp_4038") || methodName.equals("version"))
                                && methodDesc.equals("()I")) {
                            super.visitMethodInsn(opcode, owner, "getVersion", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(BAKED_QUAD)
                                && methodName.equals("comp_3725")
                                && methodDesc.equals("()Z")) {
                            super.visitMethodInsn(opcode, owner, "isShade", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(BAKED_QUAD)
                                && methodName.equals("comp_3724")
                                && methodDesc.equals("()L" + TEXTURE_ATLAS_SPRITE + ";")) {
                            super.visitMethodInsn(opcode, owner, "getSprite", methodDesc, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(BLOCK_STATE)
                                && methodName.equals("getLightBlock")
                                && methodDesc.equals("()I")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    BLOCK_STATE_COMPAT,
                                    "getLightBlock",
                                    "(Ljava/lang/Object;)I",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(COMPOUND_TAG)
                                && methodDesc.equals("(Ljava/lang/String;I)I")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COMPOUND_TAG_COMPAT,
                                    "getInt",
                                    "(Ljava/lang/Object;Ljava/lang/String;I)I",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(COMPOUND_TAG)
                                && (methodName.equals("getCompound") || methodName.equals("method_10562")
                                || methodName.equals("getList") || methodName.equals("method_10554")
                                || methodName.equals("getByteArray") || methodName.equals("method_10547"))
                                && methodDesc.equals("(Ljava/lang/String;)Ljava/util/Optional;")) {
                            String getter = switch (methodName) {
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
                                && methodDesc.equals("(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    COMPOUND_TAG_COMPAT,
                                    "getString",
                                    "(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(POSE_STACK)
                                && methodName.equals("mulPose")
                                && methodDesc.equals("(" + QUATERNION_FC + ")V")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    POSE_STACK_COMPAT,
                                    "mulPoseQuaternion",
                                    "(Ljava/lang/Object;" + QUATERNION_FC + ")V",
                                    false
                            );
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(POSE_STACK)
                                && (methodName.equals("mulPose") || methodName.equals("mulPoseMatrix"))
                                && methodDesc.equals("(" + MATRIX4FC + ")V")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    POSE_STACK_COMPAT,
                                    "mulPoseMatrix",
                                    "(Ljava/lang/Object;" + MATRIX4FC + ")V",
                                    false
                            );
                        } else {
                            super.visitMethodInsn(opcode, owner, methodName, methodDesc, isInterface);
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                if (!name.equals("getLightmapTextureId") || !descriptor.equals("()I")) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }

                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                method.visitCode();
                method.visitMethodInsn(Opcodes.INVOKESTATIC, LIGHT_MAP_COMPAT, "getLightmapTextureId", "()I", false);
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

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
        public void visitInvokeDynamicInsn(String name, String descriptor, Handle bsm, Object... bsmArgs) {
            flushPendingBlockLookup();
            super.visitInvokeDynamicInsn(name, descriptor, bsm, bsmArgs);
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
            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BLOCK_STATE, "getBlock", "()L" + BLOCK + ";", false);
            pendingBlockLookup = false;
        }
    }

    private static byte[] patchVoxyMetaFromLayer(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_TEXTURE_BAKERY)) return input;

        String descriptor = "(L" + RENDER_TYPE + ";)I";
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String methodDescriptor,
                                             String signature, String[] exceptions) {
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
                method.visitMethodInsn(Opcodes.INVOKESTATIC, RENDER_TYPE, factory, "()L" + RENDER_TYPE + ";", false);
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("voxy$injectViewportSetup")) return delegate;

                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String annotationDescriptor, boolean visible) {
                        AnnotationVisitor inject = super.visitAnnotation(annotationDescriptor, visible);
                        if (!INJECT.equals(annotationDescriptor)) return inject;

                        return new AnnotationVisitor(Opcodes.ASM9, inject) {
                            @Override
                            public AnnotationVisitor visitAnnotation(String attrName, String desc) {
                                AnnotationVisitor at = super.visitAnnotation(attrName, desc);
                                if (!attrName.equals("at") || !AT.equals(desc)) return at;
                                return patchIrisActiveTextureTarget(at);
                            }

                            @Override
                            public AnnotationVisitor visitArray(String attrName) {
                                AnnotationVisitor atArray = super.visitArray(attrName);
                                if (!attrName.equals("at")) return atArray;
                                return new AnnotationVisitor(Opcodes.ASM9, atArray) {
                                    @Override
                                    public AnnotationVisitor visitAnnotation(String ignored, String desc) {
                                        AnnotationVisitor at = super.visitAnnotation(ignored, desc);
                                        if (!AT.equals(desc)) return at;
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

    private static byte[] patchVoxyIrisSamplers(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_IRIS_SAMPLERS)) return input;

        String newerDescriptor =
                "(Lnet/irisshaders/iris/gl/texture/TextureType;"
                        + "Ljava/util/function/IntSupplier;"
                        + "Ljava/util/function/Supplier;"
                        + "[Ljava/lang/String;)Z";
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                        if (opcode == Opcodes.GETSTATIC
                                && owner.equals(IRIS_GL_SAMPLER)
                                && fieldName.equals("MIPPED_NEAREST_NEAREST")
                                && fieldDescriptor.equals("L" + IRIS_GL_SAMPLER + ";")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    IRIS_SAMPLER_COMPAT,
                                    "mippedNearest",
                                    "()Ljava/lang/Object;",
                                    false
                            );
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

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private final Set<String> methods = new HashSet<>();

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                methods.add(name + descriptor);
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (!methods.contains("addDynamicSampler" + oldDynamic)) addDynamicBridge(oldDynamic, false);
                if (!methods.contains("addDynamicSampler" + oldDynamicWithNotifier)) addDynamicBridge(oldDynamicWithNotifier, true);
                if (!methods.contains("addDefaultSampler" + oldDefault)) addDefaultBridge(oldDefault, newDefault);
                super.visitEnd();
            }

            private void addDynamicBridge(String descriptor, boolean withNotifier) {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "addDynamicSampler", descriptor, null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                if (withNotifier) {
                    method.visitVarInsn(Opcodes.ALOAD, 3);
                    method.visitVarInsn(Opcodes.ALOAD, 4);
                    method.visitMethodInsn(Opcodes.INVOKESTATIC, IRIS_SAMPLER_COMPAT, "samplerSupplier", "(Ljava/lang/Object;)Ljava/util/function/Supplier;", false);
                    method.visitVarInsn(Opcodes.ALOAD, 5);
                } else {
                    method.visitInsn(Opcodes.ACONST_NULL);
                    method.visitVarInsn(Opcodes.ALOAD, 3);
                    method.visitMethodInsn(Opcodes.INVOKESTATIC, IRIS_SAMPLER_COMPAT, "samplerSupplier", "(Ljava/lang/Object;)Ljava/util/function/Supplier;", false);
                    method.visitVarInsn(Opcodes.ALOAD, 4);
                }
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_IRIS_SAMPLER_HOLDER, "addDynamicSampler", newDynamic, false);
                method.visitInsn(Opcodes.IRETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }

            private void addDefaultBridge(String descriptor, String targetDescriptor) {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "addDefaultSampler", descriptor, null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, IRIS_SAMPLER_COMPAT, "samplerSupplier", "(Ljava/lang/Object;)Ljava/util/function/Supplier;", false);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_IRIS_SAMPLER_HOLDER, "addDefaultSampler", targetDescriptor, false);
                method.visitInsn(Opcodes.IRETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyBakedModel(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_TEXTURE_BAKERY)) return input;

        String descriptor = "(L" + BLOCK_STATE + ";L" + RENDER_TYPE + ";)V";
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String methodDescriptor,
                                             String signature, String[] exceptions) {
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
                Label visible = new Label();
                Label faceLoop = new Label();
                Label faceDone = new Label();
                Label quadLoop = new Label();
                Label quadDone = new Label();

                method.visitCode();

                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BLOCK_STATE, "getRenderShape", "()L" + RENDER_SHAPE + ";", false);
                method.visitFieldInsn(Opcodes.GETSTATIC, RENDER_SHAPE, "INVISIBLE", "L" + RENDER_SHAPE + ";");
                method.visitJumpInsn(Opcodes.IF_ACMPNE, visible);
                method.visitInsn(Opcodes.RETURN);

                method.visitLabel(visible);

                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/bridge/RoxyModelTintBridge", "beginBlock", "(Ljava/lang/Object;)V", false);

                method.visitMethodInsn(Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MINECRAFT, "getBlockRenderer",
                        "()Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;", false);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/renderer/block/BlockRenderDispatcher",
                        "getBlockModel", "(L" + BLOCK_STATE + ";)L" + BAKED_MODEL + ";", false);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitInsn(Opcodes.SWAP);
                method.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/rasanovum/roxy/compat/RoxyCreateStaticModelCompat", "wrap",
                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false);
                method.visitTypeInsn(Opcodes.CHECKCAST, BAKED_MODEL);
                method.visitVarInsn(Opcodes.ASTORE, 3);
                Label modelPresent = new Label();
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitJumpInsn(Opcodes.IFNONNULL, modelPresent);
                method.visitInsn(Opcodes.RETURN);
                method.visitLabel(modelPresent);

                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_TEXTURE_BAKERY, "getMetaFromLayer", "(L" + RENDER_TYPE + ";)I", false);
                method.visitVarInsn(Opcodes.ISTORE, 4);

                method.visitLdcInsn(42L);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, RANDOM_SOURCE, "create", "(J)L" + RANDOM_SOURCE + ";", true);
                method.visitVarInsn(Opcodes.ASTORE, 5);

                method.visitIntInsn(Opcodes.BIPUSH, 7);
                method.visitTypeInsn(Opcodes.ANEWARRAY, DIRECTION);
                method.visitVarInsn(Opcodes.ASTORE, 6);
                String[] directions = {"DOWN", "UP", "NORTH", "SOUTH", "WEST", "EAST"};
                for (int index = 0; index < directions.length; index++) {
                    method.visitVarInsn(Opcodes.ALOAD, 6);
                    method.visitIntInsn(Opcodes.BIPUSH, index);
                    method.visitFieldInsn(Opcodes.GETSTATIC, DIRECTION, directions[index], "L" + DIRECTION + ";");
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
                method.visitMethodInsn(Opcodes.INVOKEINTERFACE, RANDOM_SOURCE, "setSeed", "(J)V", true);
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 6);
                method.visitVarInsn(Opcodes.ILOAD, 7);
                method.visitInsn(Opcodes.AALOAD);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(Opcodes.INVOKEINTERFACE, BAKED_MODEL, "getQuads",
                        "(L" + BLOCK_STATE + ";L" + DIRECTION + ";L" + RANDOM_SOURCE + ";)" + quadList, true);
                method.visitInsn(Opcodes.DUP);
                Label quadsNonNull = new Label();
                method.visitJumpInsn(Opcodes.IFNONNULL, quadsNonNull);
                method.visitInsn(Opcodes.POP);
                method.visitJumpInsn(Opcodes.GOTO, quadDone);
                method.visitLabel(quadsNonNull);
                method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "iterator", "()Ljava/util/Iterator;", true);
                method.visitVarInsn(Opcodes.ASTORE, 8);

                method.visitLabel(quadLoop);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Iterator", "hasNext", "()Z", true);
                method.visitJumpInsn(Opcodes.IFEQ, quadDone);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Iterator", "next", "()Ljava/lang/Object;", true);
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
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VERTEX_CONSUMER, "quad",
                        "(L" + BAKED_QUAD + ";I)" + vertexConsumer, false);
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
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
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
                        public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean isInterface) {
                            super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                            if (owner.equals(reader.getClassName()) && called.equals("sampleTexture") && desc.equals("(FF)I")) {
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
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "me/cortex/voxy/common/world/other/Mapper",
                        "getBlockStateFromBlockId", "(I)L" + BLOCK_STATE + ";", false);
                method.visitVarInsn(Opcodes.ASTORE, 2);

                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BLOCK_STATE, "getBlock", "()Lnet/minecraft/world/level/block/Block;", false);
                method.visitVarInsn(Opcodes.ASTORE, 4);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitTypeInsn(Opcodes.INSTANCEOF, "net/minecraft/world/level/block/StairBlock");
                Label notStair = new Label();
                method.visitJumpInsn(Opcodes.IFEQ, notStair);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/world/level/block/StairBlock");
                method.visitVarInsn(Opcodes.ASTORE, 3);
                method.visitVarInsn(Opcodes.ALOAD, 3);
                method.visitFieldInsn(Opcodes.GETFIELD, "net/minecraft/world/level/block/StairBlock", "baseState", "L" + BLOCK_STATE + ";");
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BLOCK_STATE, "getBlock", "()Lnet/minecraft/world/level/block/Block;", false);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/level/block/Block",
                        "withPropertiesOf", "(L" + BLOCK_STATE + ";)L" + BLOCK_STATE + ";", false);
                method.visitVarInsn(Opcodes.ASTORE, 2);

                method.visitLabel(notStair);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, FLUID_STATE_COMPAT, "isFluidBlockState", "(Ljava/lang/Object;)Z", false);
                method.visitVarInsn(Opcodes.ISTORE, 3);
                Label enqueueCurrent = new Label();
                method.visitVarInsn(Opcodes.ILOAD, 3);
                method.visitJumpInsn(Opcodes.IFNE, enqueueCurrent);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BLOCK_STATE, "getFluidState", "()" + fluidState, false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/level/material/FluidState", "isEmpty", "()Z", false);
                method.visitJumpInsn(Opcodes.IFNE, enqueueCurrent);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BLOCK_STATE, "getFluidState", "()" + fluidState, false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/level/material/FluidState", "createLegacyBlock", "()L" + BLOCK_STATE + ";", false);
                method.visitVarInsn(Opcodes.ASTORE, 4);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "mapper", mapper);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "me/cortex/voxy/common/world/other/Mapper",
                        "getIdForBlockState", "(L" + BLOCK_STATE + ";)I", false);
                method.visitVarInsn(Opcodes.ISTORE, 5);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ILOAD, 5);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_MODEL_FACTORY, "addEntry", "(I)Z", false);
                method.visitInsn(Opcodes.POP);

                method.visitLabel(enqueueCurrent);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_MODEL_FACTORY, "bakeQueue", queue);
                method.visitTypeInsn(Opcodes.NEW, blockBake);
                method.visitInsn(Opcodes.DUP);
                method.visitVarInsn(Opcodes.ILOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKESPECIAL, blockBake, "<init>", "(IL" + BLOCK_STATE + ";)V", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/concurrent/ConcurrentLinkedDeque", "add", "(Ljava/lang/Object;)Z", false);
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
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        var method = node.methods.stream()
                .filter(candidate -> candidate.name.equals("processTextureBakeResult")
                        && candidate.desc.equals(descriptor))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unsupported Voxy model flag method"));

        MethodInsnNode target = null;
        int matches = 0;
        for (AbstractInsnNode instruction : method.instructions) {
            if (!(instruction instanceof MethodInsnNode call)
                    || call.getOpcode() != Opcodes.INVOKESTATIC
                    || !call.owner.equals("org/lwjgl/system/MemoryUtil")
                    || !call.name.equals("memPutInt")
                    || !call.desc.equals("(JI)V")) continue;

            AbstractInsnNode flags = previousRealInstruction(call);
            AbstractInsnNode pointer = flags == null ? null : previousRealInstruction(flags);
            if (flags instanceof VarInsnNode flagsLoad
                    && flagsLoad.getOpcode() == Opcodes.ILOAD
                    && pointer instanceof VarInsnNode pointerLoad
                    && pointerLoad.getOpcode() == Opcodes.LLOAD
                    && isModelFlagsWriteSite(flagsLoad, pointerLoad)) {
                target = call;
                matches++;
            }
        }
        if (matches != 1 || target == null) {
            throw new IllegalStateException("Unsupported Voxy model flag write site");
        }

        InsnList patch = new InsnList();
        patch.add(new VarInsnNode(Opcodes.ALOAD, 2));
        patch.add(new InsnNode(Opcodes.SWAP));
        patch.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VOXY_ICE_MODEL_COMPAT, "addIceBackfaceFlag", "(Ljava/lang/Object;I)I", false));
        method.instructions.insertBefore(target, patch);

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean isModelFlagsWriteSite(VarInsnNode flagsLoad, VarInsnNode pointerLoad) {
        if (flagsLoad.var != 24 || pointerLoad.var != 15) return false;
        AbstractInsnNode instruction = previousRealInstruction(flagsLoad);
        int flagWrites = 0;
        boolean initialized = false;
        while (instruction != null) {
            if (instruction instanceof VarInsnNode store
                    && store.getOpcode() == Opcodes.ISTORE
                    && store.var == flagsLoad.var) {
                AbstractInsnNode producer = previousRealInstruction(store);
                if (producer == null) return false;
                if (producer.getOpcode() == Opcodes.ICONST_0) {
                    if (initialized || flagWrites != 4) return false;
                    initialized = true;
                } else if (producer.getOpcode() == Opcodes.IOR && !initialized && flagWrites < 4) {
                    AbstractInsnNode zero = previousRealInstruction(producer);
                    AbstractInsnNode jump = previousRealInstruction(zero);
                    AbstractInsnNode bit = previousRealInstruction(jump);
                    int expectedBit = 8 >> flagWrites;
                    int actualBit = bit instanceof IntInsnNode push && push.getOpcode() == Opcodes.BIPUSH
                            ? push.operand : bit == null ? -1 : bit.getOpcode() - Opcodes.ICONST_0;
                    if (zero == null || zero.getOpcode() != Opcodes.ICONST_0
                            || jump == null || jump.getOpcode() != Opcodes.GOTO || actualBit != expectedBit) return false;
                    flagWrites++;
                } else {
                    return false;
                }
            } else if (instruction instanceof VarInsnNode pointerStore
                    && pointerStore.getOpcode() == Opcodes.LSTORE && pointerStore.var == pointerLoad.var) {
                AbstractInsnNode add = previousRealInstruction(pointerStore);
                AbstractInsnNode amount = previousRealInstruction(add);
                AbstractInsnNode pointer = previousRealInstruction(amount);
                return initialized && flagWrites == 4 && add != null && add.getOpcode() == Opcodes.LADD
                        && amount instanceof LdcInsnNode constant
                        && constant.cst instanceof Long value && value == 24L
                        && pointer instanceof VarInsnNode pointerAdvance
                        && pointerAdvance.getOpcode() == Opcodes.LLOAD && pointerAdvance.var == pointerLoad.var;
            }
            instruction = instruction.getPrevious();
        }
        return false;
    }

    static AbstractInsnNode previousRealInstruction(AbstractInsnNode instruction) {
        if (instruction == null) return null;
        AbstractInsnNode previous = instruction.getPrevious();
        while (previous != null && previous.getOpcode() < 0) previous = previous.getPrevious();
        return previous;
    }

    static AbstractInsnNode nextRealInstruction(AbstractInsnNode instruction) {
        while (instruction != null && instruction.getOpcode() < 0) instruction = instruction.getNext();
        return instruction;
    }

    private static byte[] patchVoxyVertexConsumer(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_VERTEX_CONSUMER)) return input;

        String descriptor = "(L" + BAKED_QUAD + ";I)L" + VOXY_VERTEX_CONSUMER + ";";
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private final Set<String> methods = new HashSet<>();

            @Override
            public MethodVisitor visitMethod(int access, String name, String methodDescriptor,
                                             String signature, String[] exceptions) {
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
                method.visitMaxs(3, 3);
                method.visitEnd();
                return null;
            }

            @Override
            public void visitEnd() {
                String consumer = "Lcom/mojang/blaze3d/vertex/VertexConsumer;";
                addBridge("vertex", "(DDD)" + consumer, "addVertex", "(FFF)");
                addBridge("overlayCoords", "(II)" + consumer, "setUv1", "(II)");
                addBridge("defaultColor", "(IIII)V", "setColor", "(IIII)");
                for (String name : List.of("endVertex", "unsetDefaultColor")) {
                    if (methods.contains(name + "()V")) continue;
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, name, "()V", null, null);
                    method.visitCode();
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                super.visitEnd();
            }

            private void addBridge(String name, String descriptor, String target, String targetParameters) {
                if (methods.contains(name + descriptor)) return;

                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, name, descriptor, null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                int index = 1;
                for (Type argument : Type.getArgumentTypes(descriptor)) {
                    method.visitVarInsn(argument.getOpcode(Opcodes.ILOAD), index);
                    if (argument.equals(Type.DOUBLE_TYPE)) method.visitInsn(Opcodes.D2F);
                    index += argument.getSize();
                }
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VERTEX_CONSUMER, target,
                        targetParameters + "L" + VOXY_VERTEX_CONSUMER + ";", false);
                if (Type.getReturnType(descriptor).equals(Type.VOID_TYPE)) {
                    method.visitInsn(Opcodes.POP);
                    method.visitInsn(Opcodes.RETURN);
                } else {
                    method.visitInsn(Opcodes.ARETURN);
                }
                method.visitMaxs(0, 0);
                method.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }
}
