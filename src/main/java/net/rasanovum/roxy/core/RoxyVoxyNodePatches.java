package net.rasanovum.roxy.core;

import net.rasanovum.roxy.loader.RoxyIntelPrefixSumPatch;
import net.rasanovum.roxy.loader.RoxyVertigoIngestPatch;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class RoxyVoxyNodePatches {
    private static final String AT = "Lorg/spongepowered/asm/mixin/injection/At;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String MINECRAFT = "net/minecraft/client/Minecraft";
    private static final String MINECRAFT_LEVEL_RENDERER = "net/minecraft/client/renderer/LevelRenderer";
    private static final String VOXY_COMMANDS = "me/cortex/voxy/client/VoxyCommands";
    private static final String VOXY_VIEWPORT = "me/cortex/voxy/client/core/rendering/Viewport";
    private static final String SODIUM_FOG_PARAMETERS = "net/rasanovum/roxy/fog/RoxyFogParameters";

    private static final String VOXY_RENDER_DATA_FACTORY =
            "me/cortex/voxy/client/core/rendering/building/RenderDataFactory";
    private static final String VOXY_RENDER_GENERATION_SERVICE =
            "me/cortex/voxy/client/core/rendering/building/RenderGenerationService";
    private static final String VOXY_RENDER_COMPAT = "net/rasanovum/roxy/patch/RoxyVoxyRenderPatch";
    private static final String VOXY_REQUEST_COMPAT = "net/rasanovum/roxy/patch/RoxyVoxyRequestPatch";
    private static final String VOXY_IMPORT_COMPAT = "net/rasanovum/roxy/compat/RoxyVoxyImportCompat";
    private static final String VOXY_COPYCATS_COMPAT = "net/rasanovum/roxy/compat/RoxyCopycatsCompat";
    private static final String VOXY_INGEST_SERVICE = "me/cortex/voxy/common/world/service/VoxelIngestService";
    private static final String LEVEL_CHUNK = "net/minecraft/world/level/chunk/LevelChunk";
    private static final String LEVEL_CHUNK_SECTION = "net/minecraft/world/level/chunk/LevelChunkSection";
    private static final String DATA_LAYER = "net/minecraft/world/level/chunk/DataLayer";
    private static final String ROXY_VOXY_RENDER_RELOAD_COMPAT =
            "net/rasanovum/roxy/compat/RoxyVoxyRendererReloadCompat";
    private static final String VOXY_RENDER_SYSTEM_BRIDGE = "me/cortex/voxy/client/core/IGetVoxyRenderSystem";
    private static final String VOXY_RENDER_SYSTEM = "me/cortex/voxy/client/core/VoxyRenderSystem";
    private static final String VOXY_RENDER_PROPERTIES = "me/cortex/voxy/client/core/RenderProperties";
    private static final String VOXY_MODEL_BAKERY = "me/cortex/voxy/client/core/model/ModelBakerySubsystem";
    private static final String VOXY_MODEL_STORE = "me/cortex/voxy/client/core/model/ModelStore";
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
    private static final String VOXY_SECTION_WATCHER = "me/cortex/voxy/client/core/rendering/ISectionWatcher";
    private static final String VOXY_HIERARCHICAL_BIT_SET = "me/cortex/voxy/common/util/HierarchicalBitSet";
    private static final String FASTUTIL_LONG_INT_MAP = "it/unimi/dsi/fastutil/longs/Long2IntOpenHashMap";
    private static final String VOXY_WORLD_IMPORTER = "me/cortex/voxy/commonImpl/importers/WorldImporter";
    private static final String VOXY_DEFAULT_BIOME_PROVIDER = VOXY_WORLD_IMPORTER + "$1";
    private static final String VOXY_PALETTED_CONTAINER_FACTORY = "net/minecraft/class_11897";
    private static final String VOXY_PALETTED_CONTAINER_FACTORY_COMPAT =
            "net/rasanovum/roxyhost/RoxyPalettedContainerFactory";
    private static final String VOXY_CLIENT_LEVEL_MIXIN = "me/cortex/voxy/client/mixin/minecraft/MixinClientLevel";
    private static final String VOXY_CLIENT_LEVEL_CALLBACK = "voxy$getBottom";
    private static final String VOXY_CLIENT_LEVEL_CALLBACK_ORIGINAL = "roxy$voxyGetBottom";
    private static final String VOXY_CLIENT_LEVEL_CALLBACK_1_21_11 =
            "(Lnet/minecraft/client/multiplayer/ClientPacketListener;"
                    + "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;"
                    + "Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/core/Holder;IILnet/minecraft/client/renderer/LevelRenderer;ZJIL"
                    + "org/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String VOXY_CLIENT_LEVEL_CALLBACK_LEGACY =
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
    private static final String VOXY_DEFAULT_CHUNK_RENDERER =
            "me/cortex/voxy/client/mixin/sodium/MixinDefaultChunkRenderer";
    private static final String VOXY_NVIDIUM_RENDER_PIPELINE =
            "me/cortex/voxy/client/mixin/nvidium/MixinRenderPipeline";
    private static final String SODIUM_VIEWPORT = "net/caffeinemc/mods/sodium/client/render/viewport/Viewport";
    private static final String ACEDIUM_COMPAT = "net/rasanovum/roxy/compat/RoxyAcediumCompat";
    private static final String SODIUM_CHUNK_RENDER_MATRICES =
            "net/caffeinemc/mods/sodium/client/render/chunk/ChunkRenderMatrices";
    private static final String SODIUM_TERRAIN_RENDER_PASS =
            "net/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass";
    private static final String SODIUM_CAMERA_TRANSFORM =
            "net/caffeinemc/mods/sodium/client/render/viewport/CameraTransform";
    private static final String VOXY_SETUP_VIEWPORT_LEGACY =
            "(L" + SODIUM_CHUNK_RENDER_MATRICES + ";DDD)L" + VOXY_VIEWPORT + ";";

    private RoxyVoxyNodePatches() {
    }

    public static void register(RoxyBytecodePipeline.Builder builder, boolean hasSodiumRenderFlag) {
        builder.addClassPatch(VOXY_NODE_STORE, RoxyVoxyNodePatches::patchVoxyNodeStore);
        builder.addClassPatch(VOXY_ALLOCATION_LIST, RoxyVoxyNodePatches::patchVoxyAllocationList);
        builder.addClassPatch(VOXY_ASYNC_NODE_MANAGER, RoxyVoxyNodePatches::patchVoxyAsyncNodeManager);
        builder.addClassPatch(VOXY_HIERARCHICAL_OCCLUSION_TRAVERSER, RoxyVoxyNodePatches::patchVoxyTraversalRequestSubmission);
        builder.addClassPatch(VOXY_NODE_MANAGER, RoxyVoxyNodePatches::patchVoxyNodeManagerRequests);
        builder.addClassPatch(VOXY_CLIENT_LEVEL_MIXIN, RoxyVoxyNodePatches::patchVoxyClientLevelCallback);
        builder.addClassPatch(VOXY_RENDER_GENERATION_SERVICE, RoxyVoxyNodePatches::patchVoxyRenderGenerationService);
        builder.addClassPatch(VOXY_RENDER_SYSTEM_MIXIN, RoxyVoxyNodePatches::patchVoxyRenderSystemCallback);
        builder.addClassPatch(VOXY_RENDER_SYSTEM, RoxyVoxyNodePatches::patchVoxyRenderSystemShutdown);
        builder.addClassPatch(VOXY_RENDER_SYSTEM, RoxyVoxyNodePatches::patchVoxyRenderSystemWorkDrain);
        builder.addClassPatch(VOXY_CHUNK_BOUND_RENDERER, RoxyVoxyNodePatches::patchVoxyChunkBoundReset);
        builder.addClassPatch(VOXY_CHUNK_BOUND_RENDERER, RoxyVoxyNodePatches::patchVoxyVisibleChunkBounds);
        builder.addClassPatch("me/cortex/voxy/client/core/AbstractRenderPipeline", RoxyVoxyNodePatches::patchVoxyDepthClearState);
        builder.addClassPatch(VOXY_LEVEL_RENDERER_MIXIN, RoxyVoxyNodePatches::patchVoxyLevelRendererLifecycle);
        builder.addClassPatch(VOXY_COMMANDS, RoxyVoxyNodePatches::patchVoxyCommandsReload);
        builder.addClassPatch(VOXY_RENDER_SYSTEM, RoxyVoxyNodePatches::patchVoxyRenderSystemViewport);
        builder.addClassPatch(VOXY_DEFAULT_CHUNK_RENDERER, input -> patchVoxyDefaultChunkRenderer(input, hasSodiumRenderFlag));
        builder.addClassPatch(VOXY_NVIDIUM_RENDER_PIPELINE, RoxyVoxyNodePatches::patchVoxyNvidiumRenderPipeline);
        builder.addClassPatch(VOXY_MODEL_BAKERY, RoxyVoxyNodePatches::patchVoxyModelBakeryConstructorCleanup);
        builder.addClassPatch(VOXY_RENDER_SYSTEM, RoxyVoxyNodePatches::patchVoxyRenderSystemConstructorCleanup);
        builder.addClassPatch(VOXY_WORLD_IMPORTER, RoxyVoxyNodePatches::patchVoxyPalettedContainerFactory);
        builder.addClassPatch(VOXY_WORLD_IMPORTER, RoxyVoxyNodePatches::patchVoxyWorldImporterDefaultBiomeProvider);
        builder.addClassPatch(VOXY_INGEST_SERVICE, RoxyVoxyNodePatches::patchVoxyIngestSnapshot);
        builder.addClassPatch(RoxyVertigoIngestPatch.VOXY_INGEST_SERVICE, RoxyVertigoIngestPatch::patch);
        builder.addClassPatch(RoxyIntelPrefixSumPatch.MDIC_SECTION_RENDERER, RoxyIntelPrefixSumPatch::patch);
        builder.addClassPatch("me/cortex/voxy/common/world/other/Mapper$StateEntry", RoxyVoxyNodePatches::patchVoxyStoredStateDataFix);
        builder.addClassPatch(RoxyIrisSamplerPatch.PIPELINE_DATA, RoxyIrisSamplerPatch::patch);
        builder.addClassPatch(RoxyIrisSamplerPatch.IRIS_UTIL, RoxyIrisSamplerPatch::patch);
        builder.addClassPatch(RoxyIrisSamplerPatch.VOXY_RENDER_SYSTEM, RoxyIrisSamplerPatch::patch);
        builder.addClassPatch(RoxyPaletteCompatPatch.WORLD_CONVERSION_FACTORY, RoxyPaletteCompatPatch::patch);
    }

    private static byte[] patchVoxyRenderSystemShutdown(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_SYSTEM)) return input;

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("<init>")
                        && descriptor.equals("(Lme/cortex/voxy/common/world/WorldEngine;Lme/cortex/voxy/common/thread/ServiceManager;)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT, "observeEngine", "(Ljava/lang/Object;)V", false);
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT, "registerRenderer", "(Ljava/lang/Object;)V", false);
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
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT, "retireRenderer", "(Ljava/lang/Object;)V", false);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyModelBakeryConstructorCleanup(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_MODEL_BAKERY)) return input;

        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("<init>")
                    || !method.desc.equals("(Lme/cortex/voxy/common/world/other/Mapper;)V")) continue;

            LabelNode start = null;
            MethodInsnNode factoryConstructor = null;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction instanceof TypeInsnNode type
                        && type.getOpcode() == Opcodes.NEW
                        && type.desc.equals("me/cortex/voxy/client/core/model/ModelFactory")) {
                    if (start != null) throw new IllegalStateException("Duplicate Voxy model factory allocation");
                    start = new LabelNode();
                    method.instructions.insertBefore(instruction, start);
                }
                if (instruction instanceof MethodInsnNode invocation
                        && invocation.getOpcode() == Opcodes.INVOKESPECIAL
                        && invocation.owner.equals("me/cortex/voxy/client/core/model/ModelFactory")
                        && invocation.name.equals("<init>")
                        && invocation.desc.equals("(Lme/cortex/voxy/common/world/other/Mapper;L" + VOXY_MODEL_STORE + ";)V")) {
                    if (factoryConstructor != null) throw new IllegalStateException("Duplicate Voxy model factory constructor");
                    factoryConstructor = invocation;
                }
            }

            if (start == null || factoryConstructor == null) {
                throw new IllegalStateException("Unsupported Voxy model bakery constructor");
            }

            AbstractInsnNode factoryStore = factoryConstructor.getNext();
            while (factoryStore != null && factoryStore.getOpcode() < 0) factoryStore = factoryStore.getNext();
            if (!(factoryStore instanceof FieldInsnNode field)
                    || field.getOpcode() != Opcodes.PUTFIELD
                    || !field.owner.equals(VOXY_MODEL_BAKERY)
                    || !field.name.equals("factory")
                    || !field.desc.equals("Lme/cortex/voxy/client/core/model/ModelFactory;")) {
                throw new IllegalStateException("Unsupported Voxy model factory assignment");
            }

            LabelNode end = new LabelNode();
            method.instructions.insert(factoryStore, end);
            int primaryLocal = method.maxLocals;
            int cleanupLocal = primaryLocal + 1;
            method.maxLocals += 2;

            InsnList handler = new InsnList();
            LabelNode handlerStart = new LabelNode();
            handler.add(handlerStart);
            handler.add(new VarInsnNode(Opcodes.ASTORE, primaryLocal));
            InsnList freeStore = new InsnList();
            freeStore.add(new VarInsnNode(Opcodes.ALOAD, 0));
            freeStore.add(new FieldInsnNode(Opcodes.GETFIELD, VOXY_MODEL_BAKERY, "storage", "L" + VOXY_MODEL_STORE + ";"));
            freeStore.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, VOXY_MODEL_STORE, "free", "()V", false));
            appendSuppressedCleanup(method, handler, primaryLocal, cleanupLocal, freeStore);
            handler.add(new VarInsnNode(Opcodes.ALOAD, primaryLocal));
            handler.add(new InsnNode(Opcodes.ATHROW));
            method.instructions.add(handler);
            method.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handlerStart, "java/lang/Throwable"));
            patched++;
        }
        if (patched != 1) throw new IllegalStateException("Unsupported Voxy model bakery constructor count: " + patched);

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyRenderSystemConstructorCleanup(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_SYSTEM)) return input;

        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("<init>")
                    || !method.desc.equals("(Lme/cortex/voxy/common/world/WorldEngine;Lme/cortex/voxy/common/thread/ServiceManager;)V")) {
                continue;
            }

            TryCatchBlockNode constructorFailure = null;
            int originalLocal = -1;
            VarInsnNode worldLoad = null;
            MethodInsnNode releaseRef = null;
            for (TryCatchBlockNode block : method.tryCatchBlocks) {
                if (!"java/lang/RuntimeException".equals(block.type)) continue;
                boolean hasRelease = false;
                for (AbstractInsnNode instruction = block.handler.getNext();
                     instruction != null;
                     instruction = instruction.getNext()) {
                    if (instruction.getOpcode() < 0) continue;
                    if (instruction instanceof VarInsnNode variable
                            && variable.getOpcode() == Opcodes.ASTORE && originalLocal < 0) {
                        originalLocal = variable.var;
                    }
                    if (instruction instanceof MethodInsnNode invocation
                            && invocation.getOpcode() == Opcodes.INVOKEVIRTUAL
                            && invocation.owner.equals("me/cortex/voxy/common/world/WorldEngine")
                            && invocation.name.equals("releaseRef") && invocation.desc.equals("()V")) {
                        AbstractInsnNode load = previousRealInstruction(invocation);
                        if (!(load instanceof VarInsnNode variable)
                                || variable.getOpcode() != Opcodes.ALOAD || variable.var != 1) {
                            throw new IllegalStateException("Unsupported Voxy world reference release shape");
                        }
                        worldLoad = variable;
                        releaseRef = invocation;
                        hasRelease = true;
                        break;
                    }
                    if (instruction instanceof InsnNode insn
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

            InsnList restoreBindings = new InsnList();
            LabelNode loop = new LabelNode();
            LabelNode done = new LabelNode();
            restoreBindings.add(new InsnNode(Opcodes.ICONST_0));
            restoreBindings.add(new VarInsnNode(Opcodes.ISTORE, indexLocal));
            restoreBindings.add(loop);
            restoreBindings.add(new VarInsnNode(Opcodes.ILOAD, indexLocal));
            restoreBindings.add(new VarInsnNode(Opcodes.ALOAD, 3));
            restoreBindings.add(new InsnNode(Opcodes.ARRAYLENGTH));
            restoreBindings.add(new JumpInsnNode(Opcodes.IF_ICMPGE, done));
            restoreBindings.add(new LdcInsnNode(37074));
            restoreBindings.add(new VarInsnNode(Opcodes.ILOAD, indexLocal));
            restoreBindings.add(new VarInsnNode(Opcodes.ALOAD, 3));
            restoreBindings.add(new VarInsnNode(Opcodes.ILOAD, indexLocal));
            restoreBindings.add(new InsnNode(Opcodes.IALOAD));
            restoreBindings.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL30C", "glBindBufferBase", "(III)V", false));
            restoreBindings.add(new IincInsnNode(indexLocal, 1));
            restoreBindings.add(new JumpInsnNode(Opcodes.GOTO, loop));
            restoreBindings.add(done);
            InsnList beforeRelease = new InsnList();
            appendSuppressedCleanup(method, beforeRelease, originalLocal, cleanupLocal, restoreBindings);
            method.instructions.insertBefore(worldLoad, beforeRelease);

            InsnList release = new InsnList();
            release.add(new VarInsnNode(Opcodes.ALOAD, 1));
            release.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "me/cortex/voxy/common/world/WorldEngine", "releaseRef", "()V", false));
            InsnList beforeRethrow = new InsnList();
            appendSuppressedCleanup(method, beforeRethrow, originalLocal, cleanupLocal, release);
            method.instructions.insertBefore(worldLoad, beforeRethrow);
            method.instructions.remove(worldLoad);
            method.instructions.remove(releaseRef);

            patched++;
        }
        if (patched != 1) throw new IllegalStateException("Unsupported Voxy renderer constructor count: " + patched);

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void appendSuppressedCleanup(
            MethodNode method,
            InsnList destination,
            int primaryLocal,
            int cleanupLocal,
            InsnList cleanup
    ) {
        LabelNode start = new LabelNode();
        LabelNode end = new LabelNode();
        LabelNode handler = new LabelNode();
        LabelNode done = new LabelNode();
        LabelNode sameThrowable = new LabelNode();
        destination.add(start);
        destination.add(cleanup);
        destination.add(end);
        destination.add(new JumpInsnNode(Opcodes.GOTO, done));
        destination.add(handler);
        destination.add(new VarInsnNode(Opcodes.ASTORE, cleanupLocal));
        destination.add(new VarInsnNode(Opcodes.ALOAD, cleanupLocal));
        destination.add(new VarInsnNode(Opcodes.ALOAD, primaryLocal));
        destination.add(new JumpInsnNode(Opcodes.IF_ACMPEQ, sameThrowable));
        destination.add(new VarInsnNode(Opcodes.ALOAD, primaryLocal));
        destination.add(new VarInsnNode(Opcodes.ALOAD, cleanupLocal));
        destination.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/Throwable", "addSuppressed", "(Ljava/lang/Throwable;)V", false));
        destination.add(sameThrowable);
        destination.add(done);
        method.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handler, "java/lang/Throwable"));
    }

    private static byte[] patchVoxyRenderSystemWorkDrain(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_RENDER_SYSTEM)) return input;

        int[] patched = new int[1];
        int[] renderEntries = new int[1];
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                            super.visitFieldInsn(Opcodes.GETFIELD, VOXY_RENDER_SYSTEM, "nodeManager", "L" + VOXY_ASYNC_NODE_MANAGER + ";");
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/core/util/IrisUtil", "irisShaderPackEnabled", "()Z", false);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/core/util/IrisUtil", "irisShadowActive", "()Z", false);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/render/RoxyVoxyWorkDrain", "beginRender", "(Ljava/lang/Object;ZZ)V", false);
                        }
                    };
                }
                if (!name.equals("frexStillHasWork") || !descriptor.equals("()Z")) return method;
                patched[0]++;
                Label noWork = new Label();
                method.visitCode();
                method.visitFieldInsn(Opcodes.GETSTATIC, "me/cortex/voxy/client/core/rendering/util/DownloadStream",
                        "INSTANCE", "Lme/cortex/voxy/client/core/rendering/util/DownloadStream;");
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "me/cortex/voxy/client/core/rendering/util/DownloadStream", "tick", "()V", false);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_RENDER_SYSTEM, "nodeManager", "L" + VOXY_ASYNC_NODE_MANAGER + ";");
                method.visitInsn(Opcodes.DUP);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_ASYNC_NODE_MANAGER, "hasWork", "()Z", false);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/render/RoxyVoxyWorkDrain", "shouldRun", "(Ljava/lang/Object;Z)Z", false);
                method.visitJumpInsn(Opcodes.IFEQ, noWork);
                method.visitFieldInsn(Opcodes.GETSTATIC, "me/cortex/voxy/client/core/rendering/util/UploadStream",
                        "INSTANCE", "Lme/cortex/voxy/client/core/rendering/util/UploadStream;");
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "me/cortex/voxy/client/core/rendering/util/UploadStream", "tick", "()V", false);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11", "glFlush", "()V", false);
                method.visitInsn(Opcodes.ICONST_1);
                method.visitInsn(Opcodes.IRETURN);
                method.visitLabel(noWork);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitInsn(Opcodes.IRETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
                return null;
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
                    @Override
                    public void visitCode() {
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
                if (name.equals("<init>")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitInsn(int opcode) {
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
                }
                if (name.equals("render") && descriptor.equals("(L" + VOXY_VIEWPORT + ";)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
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
                }
                return method;
            }

            @Override
            public void visitEnd() {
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
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("removeSection") && descriptor.equals("(J)V")) {
                    removeMatches[0]++;
                    Label checkMap = new Label();
                    Label done = new Label();
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitFieldInsn(Opcodes.GETFIELD, VOXY_CHUNK_BOUND_RENDERER, "addQueue", "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;");
                    method.visitVarInsn(Opcodes.LLOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "it/unimi/dsi/fastutil/longs/LongOpenHashSet", "remove", "(J)Z", false);
                    method.visitJumpInsn(Opcodes.IFEQ, checkMap);
                    method.visitInsn(Opcodes.RETURN);
                    method.visitLabel(checkMap);
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitFieldInsn(Opcodes.GETFIELD, VOXY_CHUNK_BOUND_RENDERER, "chunk2idx", "Lit/unimi/dsi/fastutil/longs/Long2IntOpenHashMap;");
                    method.visitVarInsn(Opcodes.LLOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "it/unimi/dsi/fastutil/longs/Long2IntOpenHashMap", "containsKey", "(J)Z", false);
                    method.visitJumpInsn(Opcodes.IFEQ, done);
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitFieldInsn(Opcodes.GETFIELD, VOXY_CHUNK_BOUND_RENDERER, "remQueue", "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;");
                    method.visitVarInsn(Opcodes.LLOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "it/unimi/dsi/fastutil/longs/LongOpenHashSet", "add", "(J)Z", false);
                    method.visitInsn(Opcodes.POP);
                    method.visitLabel(done);
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                    return null;
                }
                if (!name.equals("reset") || !descriptor.equals("()V")) return method;
                methodMatches[0]++;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                        super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals("it/unimi/dsi/fastutil/longs/Long2IntOpenHashMap")
                                && methodName.equals("clear")
                                && methodDescriptor.equals("()V")) {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(Opcodes.GETFIELD, VOXY_CHUNK_BOUND_RENDERER, "remQueue", "Lit/unimi/dsi/fastutil/longs/LongOpenHashSet;");
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "it/unimi/dsi/fastutil/longs/LongOpenHashSet", "clear", "()V", false);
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
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, ROXY_VOXY_RENDER_RELOAD_COMPAT,
                                    "shouldCreateVoxyRenderer", "(Ljava/lang/Object;)Z", false);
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
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, ROXY_VOXY_RENDER_RELOAD_COMPAT,
                                    "deferVoxyReload", "(Ljava/lang/Object;)Z", false);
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
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, ROXY_VOXY_RENDER_RELOAD_COMPAT,
                                "observeWorldIfPrimary", "(Ljava/lang/Object;Ljava/lang/Object;)V", false);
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

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("reloadInstance") || !descriptor.endsWith(")I")) return method;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    private boolean prepared;
                    private boolean immediateReloadPatched;

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                        if (!immediateReloadPatched
                                && opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(MINECRAFT_LEVEL_RENDERER)
                                && methodName.equals("allChanged")
                                && methodDescriptor.equals("()V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, ROXY_VOXY_RENDER_RELOAD_COMPAT,
                                    "invokeImmediateVoxyReload", "(Ljava/lang/Object;)V", false);
                            immediateReloadPatched = true;
                            return;
                        }
                        if (!prepared
                                && opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals(VOXY_RENDER_SYSTEM_BRIDGE)
                                && methodName.equals("voxy$shutdownRenderer")
                                && methodDescriptor.equals("()V")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT,
                                    "prepareFullInstanceReload", "()V", false);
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

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visitEnd() {
                MethodVisitor method = visitMethod(Opcodes.ACC_PUBLIC, "setupViewport", VOXY_SETUP_VIEWPORT_LEGACY, null, null);
                addCompatibleSetupViewport(method);
                super.visitEnd();
            }

            private void addCompatibleSetupViewport(MethodVisitor method) {
                String viewportDescriptor = "()L" + VOXY_VIEWPORT + ";";
                String matrixDescriptor = "()Lorg/joml/Matrix4fc;";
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
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_RENDER_SYSTEM, "properties", "L" + VOXY_RENDER_PROPERTIES + ";");
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, SODIUM_CHUNK_RENDER_MATRICES, "projection", matrixDescriptor, false);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_RENDER_SYSTEM, "computeProjectionMat",
                        "(L" + VOXY_RENDER_PROPERTIES + ";Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", false);
                method.visitVarInsn(Opcodes.ASTORE, 9);

                method.visitInsn(Opcodes.ICONST_4);
                method.visitIntInsn(Opcodes.NEWARRAY, Opcodes.T_INT);
                method.visitVarInsn(Opcodes.ASTORE, 10);
                method.visitIntInsn(Opcodes.SIPUSH, 2978);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11", "glGetIntegerv", "(I[I)V", false);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitInsn(Opcodes.ICONST_2);
                method.visitInsn(Opcodes.IALOAD);
                method.visitVarInsn(Opcodes.ISTORE, 11);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitInsn(Opcodes.ICONST_3);
                method.visitInsn(Opcodes.IALOAD);
                method.visitVarInsn(Opcodes.ISTORE, 12);

                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitFieldInsn(Opcodes.GETFIELD, VOXY_RENDER_SYSTEM, "pipeline", "Lme/cortex/voxy/client/core/AbstractRenderPipeline;");
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "me/cortex/voxy/client/core/AbstractRenderPipeline", "getRenderScalingFactor", "()[F", false);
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
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, SODIUM_CHUNK_RENDER_MATRICES, "projection", matrixDescriptor, false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VIEWPORT, "setVanillaProjection", "(Lorg/joml/Matrix4fc;)L" + VOXY_VIEWPORT + ";", false);
                method.visitVarInsn(Opcodes.ALOAD, 9);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VIEWPORT, "setProjection", "(Lorg/joml/Matrix4f;)L" + VOXY_VIEWPORT + ";", false);
                method.visitVarInsn(Opcodes.ALOAD, 8);
                method.visitTypeInsn(Opcodes.NEW, "org/joml/Matrix4f");
                method.visitInsn(Opcodes.DUP);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, SODIUM_CHUNK_RENDER_MATRICES, "modelView", matrixDescriptor, false);
                method.visitMethodInsn(Opcodes.INVOKESPECIAL, "org/joml/Matrix4f", "<init>", "(Lorg/joml/Matrix4fc;)V", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VIEWPORT, "setModelView", "(Lorg/joml/Matrix4fc;)L" + VOXY_VIEWPORT + ";", false);
                method.visitVarInsn(Opcodes.DLOAD, 2);
                method.visitVarInsn(Opcodes.DLOAD, 4);
                method.visitVarInsn(Opcodes.DLOAD, 6);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VIEWPORT, "setCamera", "(DDD)L" + VOXY_VIEWPORT + ";", false);
                method.visitVarInsn(Opcodes.ILOAD, 11);
                method.visitVarInsn(Opcodes.ILOAD, 12);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VIEWPORT, "setScreenSize", "(II)L" + VOXY_VIEWPORT + ";", false);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, SODIUM_FOG_PARAMETERS, "current", "()L" + SODIUM_FOG_PARAMETERS + ";", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VIEWPORT, "setFogParameters", "(L" + SODIUM_FOG_PARAMETERS + ";)L" + VOXY_VIEWPORT + ";", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_VIEWPORT, "update", viewportDescriptor, false);
                method.visitInsn(Opcodes.POP);

                method.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/VoxyClient", "getOcclusionDebugState", "()I", false);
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

    private static byte[] patchVoxyDefaultChunkRenderer(byte[] input, boolean hasSodiumRenderFlag) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_DEFAULT_CHUNK_RENDERER)) return input;

        String matrices = "L" + SODIUM_CHUNK_RENDER_MATRICES + ";";
        String commandList = "Lnet/caffeinemc/mods/sodium/client/gl/device/CommandList;";
        String renderLists = "Lnet/caffeinemc/mods/sodium/client/render/chunk/lists/ChunkRenderListIterable;";
        String renderPass = "L" + SODIUM_TERRAIN_RENDER_PASS + ";";
        String camera = "L" + SODIUM_CAMERA_TRANSFORM + ";";
        String callbackInfo = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
        String handlerDescriptor = "(" + matrices + commandList + renderLists + renderPass + camera + (hasSodiumRenderFlag ? "Z" : "") + callbackInfo + ")V";
        String doRenderDescriptor = "(" + matrices + renderPass + camera + ")V";
        int callbackLocal = hasSodiumRenderFlag ? 7 : 6;

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                if (name.equals("voxy$cancelThingie") && descriptor.contains("FogParameters")) {
                    MethodVisitor method = super.visitMethod(access, name, handlerDescriptor, null, exceptions);
                    addCancelHandler(method);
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

            private void addCancelHandler(MethodVisitor method) {
                addHeadInjectAnnotation(method, true);
                Label done = new Label();
                method.visitCode();
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/core/util/IrisUtil", "irisShadowActive", "()Z", false);
                method.visitJumpInsn(Opcodes.IFNE, done);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/VoxyClient", "disableSodiumChunkRender", "()Z", false);
                method.visitJumpInsn(Opcodes.IFEQ, done);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(Opcodes.INVOKESPECIAL, "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer", "begin", "(" + renderPass + ")V", false);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_DEFAULT_CHUNK_RENDERER, "doRender", doRenderDescriptor, false);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(Opcodes.INVOKESPECIAL, "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer", "end", "(" + renderPass + ")V", false);
                method.visitVarInsn(Opcodes.ALOAD, callbackLocal);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "org/spongepowered/asm/mixin/injection/callback/CallbackInfo", "cancel", "()V", false);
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
                method.visitFieldInsn(Opcodes.GETSTATIC,
                        "net/caffeinemc/mods/sodium/client/render/chunk/terrain/DefaultTerrainRenderPasses", "CUTOUT", renderPass);
                method.visitJumpInsn(Opcodes.IF_ACMPNE, done);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/core/util/IrisUtil", "irisShadowActive", "()Z", false);
                method.visitJumpInsn(Opcodes.IFNE, done);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";", false);
                method.visitFieldInsn(Opcodes.GETFIELD, MINECRAFT, "levelRenderer", "Lnet/minecraft/client/renderer/LevelRenderer;");
                method.visitTypeInsn(Opcodes.CHECKCAST, VOXY_RENDER_SYSTEM_BRIDGE);
                method.visitMethodInsn(Opcodes.INVOKEINTERFACE, VOXY_RENDER_SYSTEM_BRIDGE, "voxy$getRenderSystem", "()L" + VOXY_RENDER_SYSTEM + ";", true);
                method.visitVarInsn(Opcodes.ASTORE, 4);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitJumpInsn(Opcodes.IFNULL, done);
                method.visitInsn(Opcodes.ACONST_NULL);
                method.visitVarInsn(Opcodes.ASTORE, 5);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/compat/RoxyIrisViewportCompat", "consumeCapturedViewport", "()Z", false);
                method.visitJumpInsn(Opcodes.IFEQ, useCurrentViewport);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_RENDER_SYSTEM, "getViewport", "()L" + VOXY_VIEWPORT + ";", false);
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
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_RENDER_SYSTEM, "setupViewport", VOXY_SETUP_VIEWPORT_LEGACY, false);
                method.visitVarInsn(Opcodes.ASTORE, 5);
                method.visitLabel(render);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitJumpInsn(Opcodes.IFNULL, done);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyFramebufferBridge", "prepareVoxySource", "()J", false);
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
                method.visitMethodInsn(Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MINECRAFT, "getMainRenderTarget", "()Lcom/mojang/blaze3d/pipeline/RenderTarget;", false);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "com/mojang/blaze3d/pipeline/RenderTarget", "bindWrite", "(Z)V", false);
                method.visitLabel(sourceReady);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyFramebufferBridge", "useMainColorAttachment", "()V", false);
                method.visitVarInsn(Opcodes.ALOAD, 4);
                method.visitVarInsn(Opcodes.ALOAD, 5);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_RENDER_SYSTEM, "renderOpaque", "(L" + VOXY_VIEWPORT + ";)V", false);
                method.visitLabel(renderEnd);
                method.visitVarInsn(Opcodes.LLOAD, 6);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyFramebufferBridge", "restoreFramebuffer", "(J)V", false);
                method.visitJumpInsn(Opcodes.GOTO, renderDone);
                method.visitLabel(renderFailed);
                method.visitVarInsn(Opcodes.ASTORE, 8);
                method.visitVarInsn(Opcodes.LLOAD, 6);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyFramebufferBridge", "restoreFramebuffer", "(J)V", false);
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
                at.visit("target", "Lnet/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer;end"
                        + "(Lnet/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass;)V");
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

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/core/util/IrisUtil", "irisShadowActive", "()Z", false);
                method.visitJumpInsn(Opcodes.IFNE, done);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, ACEDIUM_COMPAT, "isSecondaryRenderContextActive", "(Ljava/lang/Object;)Z", false);
                method.visitJumpInsn(Opcodes.IFNE, done);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";", false);
                method.visitFieldInsn(Opcodes.GETFIELD, MINECRAFT, "levelRenderer", "L" + MINECRAFT_LEVEL_RENDERER + ";");
                method.visitTypeInsn(Opcodes.CHECKCAST, VOXY_RENDER_SYSTEM_BRIDGE);
                method.visitMethodInsn(Opcodes.INVOKEINTERFACE, VOXY_RENDER_SYSTEM_BRIDGE, "voxy$getRenderSystem", "()L" + VOXY_RENDER_SYSTEM + ";", true);
                method.visitVarInsn(Opcodes.ASTORE, 10);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitJumpInsn(Opcodes.IFNULL, done);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitVarInsn(Opcodes.DLOAD, 3);
                method.visitVarInsn(Opcodes.DLOAD, 5);
                method.visitVarInsn(Opcodes.DLOAD, 7);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_RENDER_SYSTEM, "setupViewport", VOXY_SETUP_VIEWPORT_LEGACY, false);
                method.visitVarInsn(Opcodes.ASTORE, 11);
                method.visitVarInsn(Opcodes.ALOAD, 11);
                method.visitJumpInsn(Opcodes.IFNULL, done);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyFramebufferBridge", "prepareVoxySource", "()J", false);
                method.visitVarInsn(Opcodes.LSTORE, 12);
                method.visitTryCatchBlock(renderStart, renderEnd, renderFailed, null);
                method.visitLabel(renderStart);
                method.visitVarInsn(Opcodes.LLOAD, 12);
                method.visitInsn(Opcodes.L2I);
                method.visitJumpInsn(Opcodes.IFNE, sourceReady);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MINECRAFT, "getMainRenderTarget", "()Lcom/mojang/blaze3d/pipeline/RenderTarget;", false);
                method.visitInsn(Opcodes.ICONST_0);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "com/mojang/blaze3d/pipeline/RenderTarget", "bindWrite", "(Z)V", false);
                method.visitLabel(sourceReady);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyFramebufferBridge", "useMainColorAttachment", "()V", false);
                method.visitVarInsn(Opcodes.ALOAD, 10);
                method.visitVarInsn(Opcodes.ALOAD, 11);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_RENDER_SYSTEM, "renderOpaque", "(L" + VOXY_VIEWPORT + ";)V", false);
                method.visitLabel(renderEnd);
                method.visitVarInsn(Opcodes.LLOAD, 12);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyFramebufferBridge", "restoreFramebuffer", "(J)V", false);
                method.visitJumpInsn(Opcodes.GOTO, done);
                method.visitLabel(renderFailed);
                method.visitVarInsn(Opcodes.ASTORE, 14);
                method.visitVarInsn(Opcodes.LLOAD, 12);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/bridge/RoxyFramebufferBridge", "restoreFramebuffer", "(J)V", false);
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                        if (opcode == Opcodes.INVOKESTATIC
                                && owner.equals(VOXY_PALETTED_CONTAINER_FACTORY)
                                && methodName.equals("method_74159")
                                && methodDescriptor.equals("(Lnet/minecraft/core/RegistryAccess;)L" + VOXY_PALETTED_CONTAINER_FACTORY + ";")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_PALETTED_CONTAINER_FACTORY_COMPAT, "create",
                                    "(Lnet/minecraft/core/RegistryAccess;)L" + VOXY_PALETTED_CONTAINER_FACTORY_COMPAT + ";", false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(VOXY_PALETTED_CONTAINER_FACTORY)
                                && methodName.equals("comp_4790")
                                && methodDescriptor.equals("()Lcom/mojang/serialization/Codec;")) {
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_PALETTED_CONTAINER_FACTORY_COMPAT,
                                    "biomeContainerCodec", methodDescriptor, false);
                        } else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(VOXY_PALETTED_CONTAINER_FACTORY)
                                && methodName.equals("comp_4787")
                                && methodDescriptor.equals("()Lcom/mojang/serialization/Codec;")) {
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_PALETTED_CONTAINER_FACTORY_COMPAT,
                                    "blockStatesContainerCodec", methodDescriptor, false);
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
                    public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEINTERFACE && owner.equals("com/mojang/datafixers/DataFixer")
                                && called.equals("update")
                                && desc.equals("(Lcom/mojang/datafixers/DSL$TypeReference;Lcom/mojang/serialization/Dynamic;II)Lcom/mojang/serialization/Dynamic;")) {
                            super.visitInsn(Opcodes.SWAP);
                            super.visitIntInsn(Opcodes.BIPUSH, 100);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Math", "max", "(II)I", false);
                            super.visitInsn(Opcodes.SWAP);
                            patched[0]++;
                        }
                        super.visitMethodInsn(opcode, owner, called, desc, isInterface);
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

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                        if (providerConstructionStage == 2 && opcode == Opcodes.ALOAD && variable == 0) {
                            providerConstructionStage = 3;
                            return;
                        }
                        super.visitVarInsn(opcode, variable);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                        if (providerConstructionStage == 3
                                && opcode == Opcodes.INVOKESPECIAL
                                && owner.equals(VOXY_DEFAULT_BIOME_PROVIDER)
                                && methodName.equals("<init>")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_IMPORT_COMPAT, "createDefaultBiomeProvider",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false);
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

    private static byte[] patchVoxyNodeStore(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_NODE_STORE)) return input;

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                    method.visitCode();
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                    return null;
                }
                if (name.equals("unmarkRequestInFlight") && descriptor.equals("(I)V")) {
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitVarInsn(Opcodes.ILOAD, 1);
                    method.visitLdcInsn((1 << 19) - 1);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_NODE_STORE, "setNodeRequest", "(II)V", false);
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                    return null;
                }
                if (name.equals("isNodeRequestInFlight") && descriptor.equals("(I)Z")) {
                    Label clear = new Label();
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitVarInsn(Opcodes.ILOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_NODE_STORE, "getNodeRequest", "(I)I", false);
                    method.visitLdcInsn((1 << 19) - 1);
                    method.visitJumpInsn(Opcodes.IF_ICMPEQ, clear);
                    method.visitInsn(Opcodes.ICONST_1);
                    method.visitInsn(Opcodes.IRETURN);
                    method.visitLabel(clear);
                    method.visitInsn(Opcodes.ICONST_0);
                    method.visitInsn(Opcodes.IRETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                    return null;
                }
                return method;
            }
        }, 0);
        return writer.toByteArray();
    }

    private static void emitNodeStoreRequestMirror(MethodVisitor method) {
        Label clear = new Label();
        Label write = new Label();
        method.visitVarInsn(Opcodes.ILOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_NODE_STORE, "id2idx", "(I)I", false);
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

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private boolean hasGetOrNull;

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                if (name.equals("getOrNull") && descriptor.equals("(I)Ljava/lang/Object;")) {
                    hasGetOrNull = true;
                }
                return super.visitMethod(access, name, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (!hasGetOrNull) {
                    MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC, "getOrNull", "(I)Ljava/lang/Object;", null, null);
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
                    method.visitFieldInsn(Opcodes.GETFIELD, VOXY_ALLOCATION_LIST, "bitSet", "L" + VOXY_HIERARCHICAL_BIT_SET + ";");
                    method.visitVarInsn(Opcodes.ILOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_HIERARCHICAL_BIT_SET, "isSet", "(I)Z", false);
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
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                        public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                            if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals(VOXY_NODE_MANAGER)
                                    && methodName.equals("processRequest") && methodDescriptor.equals("(J)V")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "processGpuRequest", "(Ljava/lang/Object;J)V", false);
                                gpuRequestCalls[0]++;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            if (!injected && opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("java/util/concurrent/atomic/AtomicInteger")
                                    && methodName.equals("get") && methodDescriptor.equals("()I")) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "workOrMaintenance", "(Ljava/lang/Object;I)I", false);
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
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/render/RoxyVoxyWorkDrain", "endProduction", "(Ljava/lang/Object;)V", false);
                            }
                            super.visitInsn(opcode);
                        }

                        @Override
                        public void visitVarInsn(int opcode, int variable) {
                            super.visitVarInsn(opcode, variable);
                            if (!injected && sawZero && opcode == Opcodes.ISTORE && variable == 1) {
                                injected = true;
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "processAsync", "(Ljava/lang/Object;)V", false);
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
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "shouldPublish", "(Ljava/lang/Object;I)Z", false);
                            }
                            if (publicationPending && opcode == Opcodes.IFNE) {
                                publicationPending = false;
                                publicationSuccess = label;
                                clearOnCasFailure = true;
                            }
                            super.visitJumpInsn(opcode, label);
                            if (clearOnCasFailure) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/render/RoxyVoxyWorkDrain", "endProduction", "(Ljava/lang/Object;)V", false);
                            }
                        }

                        @Override
                        public void visitLabel(Label label) {
                            super.visitLabel(label);
                            if (label == productionStart) {
                                productionStart = null;
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/render/RoxyVoxyWorkDrain", "beginProduction", "(Ljava/lang/Object;)V", false);
                                productionSignals[0]++;
                            }
                            if (label != publicationSuccess) return;
                            publicationSuccess = null;
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/render/RoxyVoxyWorkDrain", "publishResult", "(Ljava/lang/Object;)V", false);
                            publicationSignals[0]++;
                        }

                        @Override
                        public void visitEnd() {
                            if (!injected) throw new IllegalStateException("Unsupported Voxy AsyncNodeManager.run bytecode");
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
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!name.equals("forwardDownloadResult") || !descriptor.equals("(JJ)V")) return method;
                methodMatches[0]++;
                return new MethodVisitor(Opcodes.ASM9, method) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                        super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(VOXY_ASYNC_NODE_MANAGER)
                                && methodName.equals("submitRequestBatch")
                                && methodDescriptor.equals("(Lme/cortex/voxy/common/util/MemoryBuffer;)V")) {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(Opcodes.GETFIELD, VOXY_HIERARCHICAL_OCCLUSION_TRAVERSER, "nodeManager", "L" + VOXY_ASYNC_NODE_MANAGER + ";");
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "net/rasanovum/roxy/render/RoxyVoxyWorkDrain", "signalRequest", "(Ljava/lang/Object;)V", false);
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

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("processRequest") && descriptor.equals("(J)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        private boolean afterInFlightCheck;
                        private boolean mapGetPending;
                        private boolean requestMappingHooked;

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            if (opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals(FASTUTIL_LONG_INT_MAP)
                                    && methodName.equals("get")
                                    && methodDescriptor.equals("(J)I")
                                    && !requestMappingHooked) {
                                mapGetPending = true;
                            }
                            if (methodName.equals("isNodeRequestInFlight") && methodDescriptor.equals("(I)Z")) {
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
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "isRequestEntry", "(I)Z", false);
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
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "repairInFlightRequest", "(Ljava/lang/Object;JI)Z", false);
                                super.visitJumpInsn(Opcodes.IFEQ, label);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.LLOAD, 1);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "defer", "(Ljava/lang/Object;J)V", false);
                                super.visitInsn(Opcodes.RETURN);
                                return;
                            }
                            super.visitJumpInsn(opcode, label);
                        }
                    };
                }
                if (name.equals("finishRequest") && descriptor.equals("(L" + VOXY_SINGLE_NODE_REQUEST + ";)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_SINGLE_NODE_REQUEST, "getPosition", "()J", false);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "retry", "(Ljava/lang/Object;J)V", false);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (name.equals("finishRequest") && descriptor.equals("(IL" + VOXY_NODE_CHILD_REQUEST + ";)V")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.ALOAD, 2);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, VOXY_NODE_CHILD_REQUEST, "getPosition", "()J", false);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "retry", "(Ljava/lang/Object;J)V", false);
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

                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitTryCatchBlock(start, end, handler, null);
                            super.visitLabel(start);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                            flushChildMapPut();
                            if (owner.equals(VOXY_ALLOCATION_LIST) && methodName.equals("put") && methodDescriptor.equals("(Ljava/lang/Object;)I")) {
                                super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                                requestPutPending = true;
                                return;
                            }
                            if (owner.equals(FASTUTIL_LONG_INT_MAP) && methodName.equals("put") && methodDescriptor.equals("(JI)I")) {
                                childMapPutPending = true;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        }

                        @Override
                        public void visitVarInsn(int opcode, int variable) {
                            boolean flushedChildPut = flushChildMapPut();
                            super.visitVarInsn(opcode, variable);
                            if (opcode == Opcodes.ISTORE && requestPutPending) {
                                requestPutPending = false;
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.LLOAD, 2);
                                super.visitVarInsn(Opcodes.ILOAD, 1);
                                super.visitVarInsn(Opcodes.ILOAD, variable);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "beginLeafRequest", "(Ljava/lang/Object;JII)V", false);
                            }
                            if (opcode == Opcodes.ISTORE && flushedChildPut) {
                                Label noRestore = new Label();
                                super.visitVarInsn(Opcodes.ILOAD, variable);
                                super.visitInsn(Opcodes.ICONST_M1);
                                super.visitJumpInsn(Opcodes.IF_ICMPEQ, noRestore);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, VOXY_NODE_MANAGER, "activeSectionMap", "L" + FASTUTIL_LONG_INT_MAP + ";");
                                super.visitVarInsn(Opcodes.LLOAD, 8);
                                super.visitVarInsn(Opcodes.ILOAD, variable);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, FASTUTIL_LONG_INT_MAP, "put", "(JI)I", false);
                                super.visitInsn(Opcodes.POP);
                                super.visitLabel(noRestore);
                            }
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            flushChildMapPut();
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "completeLeafRequest", "(Ljava/lang/Object;)V", false);
                            }
                            super.visitInsn(opcode);
                        }

                        @Override
                        public void visitIntInsn(int opcode, int operand) {
                            flushChildMapPut();
                            super.visitIntInsn(opcode, operand);
                        }

                        @Override
                        public void visitTypeInsn(int opcode, String type) {
                            flushChildMapPut();
                            super.visitTypeInsn(opcode, type);
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                            flushChildMapPut();
                            super.visitFieldInsn(opcode, owner, fieldName, fieldDescriptor);
                        }

                        @Override
                        public void visitInvokeDynamicInsn(String indyName, String indyDescriptor, Handle bootstrapMethodHandle, Object... bootstrapMethodArguments) {
                            flushChildMapPut();
                            super.visitInvokeDynamicInsn(indyName, indyDescriptor, bootstrapMethodHandle, bootstrapMethodArguments);
                        }

                        @Override
                        public void visitJumpInsn(int opcode, Label label) {
                            flushChildMapPut();
                            super.visitJumpInsn(opcode, label);
                        }

                        @Override
                        public void visitLabel(Label label) {
                            flushChildMapPut();
                            super.visitLabel(label);
                        }

                        @Override
                        public void visitLdcInsn(Object value) {
                            flushChildMapPut();
                            super.visitLdcInsn(value);
                        }

                        @Override
                        public void visitIincInsn(int varIndex, int increment) {
                            flushChildMapPut();
                            super.visitIincInsn(varIndex, increment);
                        }

                        @Override
                        public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
                            flushChildMapPut();
                            super.visitTableSwitchInsn(min, max, dflt, labels);
                        }

                        @Override
                        public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
                            flushChildMapPut();
                            super.visitLookupSwitchInsn(dflt, keys, labels);
                        }

                        @Override
                        public void visitMultiANewArrayInsn(String arrayDescriptor, int numDimensions) {
                            flushChildMapPut();
                            super.visitMultiANewArrayInsn(arrayDescriptor, numDimensions);
                        }

                        private boolean flushChildMapPut() {
                            if (!childMapPutPending) return false;
                            childMapPutPending = false;
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, FASTUTIL_LONG_INT_MAP, "put", "(JI)I", false);
                            return true;
                        }

                        @Override
                        public void visitMaxs(int maxStack, int maxLocals) {
                            flushChildMapPut();
                            super.visitLabel(end);
                            super.visitLabel(handler);
                            super.visitVarInsn(Opcodes.ASTORE, 12);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ILOAD, 1);
                            super.visitVarInsn(Opcodes.ALOAD, 12);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "abortLeafRequest", "(Ljava/lang/Object;ILjava/lang/Throwable;)V", false);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitMaxs(0, 0);
                        }
                    };
                }
                if (name.equals("updateChildSectionsInner")) {
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        private boolean childMapPutPending;

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                            flushChildMapPut();
                            if (owner.equals(FASTUTIL_LONG_INT_MAP) && methodName.equals("put") && methodDescriptor.equals("(JI)I")) {
                                childMapPutPending = true;
                                return;
                            }
                            if (owner.equals(VOXY_SECTION_WATCHER) && methodName.equals("watch") && methodDescriptor.equals("(JI)Z")) {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "watchChild", "(Ljava/lang/Object;JI)Z", false);
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                        }

                        @Override
                        public void visitInsn(int opcode) {
                            if (childMapPutPending && opcode == Opcodes.ICONST_M1) {
                                childMapPutPending = false;
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "putChildMapping", "(Ljava/lang/Object;JI)I", false);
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
                        public void visitIntInsn(int opcode, int operand) {
                            flushChildMapPut();
                            super.visitIntInsn(opcode, operand);
                        }

                        @Override
                        public void visitTypeInsn(int opcode, String type) {
                            flushChildMapPut();
                            super.visitTypeInsn(opcode, type);
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                            flushChildMapPut();
                            super.visitFieldInsn(opcode, owner, fieldName, fieldDescriptor);
                        }

                        @Override
                        public void visitInvokeDynamicInsn(String indyName, String indyDescriptor, Handle bootstrapMethodHandle, Object... bootstrapMethodArguments) {
                            flushChildMapPut();
                            super.visitInvokeDynamicInsn(indyName, indyDescriptor, bootstrapMethodHandle, bootstrapMethodArguments);
                        }

                        @Override
                        public void visitJumpInsn(int opcode, Label label) {
                            flushChildMapPut();
                            super.visitJumpInsn(opcode, label);
                        }

                        @Override
                        public void visitLabel(Label label) {
                            flushChildMapPut();
                            super.visitLabel(label);
                        }

                        @Override
                        public void visitLdcInsn(Object value) {
                            flushChildMapPut();
                            super.visitLdcInsn(value);
                        }

                        @Override
                        public void visitIincInsn(int varIndex, int increment) {
                            flushChildMapPut();
                            super.visitIincInsn(varIndex, increment);
                        }

                        @Override
                        public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
                            flushChildMapPut();
                            super.visitTableSwitchInsn(min, max, dflt, labels);
                        }

                        @Override
                        public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
                            flushChildMapPut();
                            super.visitLookupSwitchInsn(dflt, keys, labels);
                        }

                        @Override
                        public void visitMultiANewArrayInsn(String arrayDescriptor, int numDimensions) {
                            flushChildMapPut();
                            super.visitMultiANewArrayInsn(arrayDescriptor, numDimensions);
                        }

                        @Override
                        public void visitEnd() {
                            flushChildMapPut();
                            super.visitEnd();
                        }

                        private void flushChildMapPut() {
                            if (!childMapPutPending) return;
                            childMapPutPending = false;
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, FASTUTIL_LONG_INT_MAP, "put", "(JI)I", false);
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
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_REQUEST_COMPAT, "verifyNodeState", "(Ljava/lang/Object;J)V", false);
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

        String processDescriptor = "(L" + VOXY_RENDER_DATA_FACTORY + ";Lit/unimi/dsi/fastutil/ints/IntOpenHashSet;)V";
        int[] enqueueMatched = new int[1];
        int[] liveHookInjected = new int[1];
        int[] computeMatched = new int[1];
        int[] creationHookInjected = new int[1];
        int[] resultConsumerSetterMatched = new int[1];
        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("setResultConsumer") && descriptor.equals("(Ljava/util/function/Consumer;)V")) {
                    resultConsumerSetterMatched[0]++;
                    return new MethodVisitor(Opcodes.ASM9, method) {
                        @Override
                        public void visitCode() {
                            super.visitCode();
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT, "wrapResultConsumer",
                                    "(Ljava/util/function/Consumer;)Ljava/util/function/Consumer;", false);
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
                        public void visitMethodInsn(int opcode, String owner, String methodName, String methodDescriptor, boolean isInterface) {
                            super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                            liveCheckPending = opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("me/cortex/voxy/common/thread/Service")
                                    && methodName.equals("isLive")
                                    && methodDescriptor.equals("()Z");
                            if (opcode == Opcodes.INVOKEVIRTUAL
                                    && owner.equals("it/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap")
                                    && methodName.equals("computeIfAbsent")
                                    && methodDescriptor.equals("(JLit/unimi/dsi/fastutil/longs/Long2ObjectFunction;)Ljava/lang/Object;")) {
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
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT, "recordRenderTaskCreation",
                                        "(Ljava/lang/Object;JLjava/lang/Object;Z)V", false);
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
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT, "deferRenderTaskIfInFlight",
                                    "(Ljava/lang/Object;J)Z", false);
                            super.visitJumpInsn(Opcodes.IFEQ, continueEnqueue);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(continueEnqueue);
                            liveHookInjected[0]++;
                        }
                    };
                }
                if (!name.equals("processJob") || !descriptor.equals(processDescriptor)) return method;
                return new MethodNode(Opcodes.ASM9, access, name, descriptor, signature, exceptions) {
                    @Override
                    public void visitEnd() {
                        boolean retryQueueAddPending = false;
                        for (AbstractInsnNode insn = instructions.getFirst(); insn != null; ) {
                            AbstractInsnNode next = insn.getNext();
                            if (insn instanceof MethodInsnNode call) {
                                if (call.getOpcode() == Opcodes.INVOKEVIRTUAL
                                        && call.owner.equals("java/util/concurrent/PriorityBlockingQueue")
                                        && call.name.equals("poll")
                                        && call.desc.equals("()Ljava/lang/Object;")) {
                                    InsnList hook = new InsnList();
                                    hook.add(new InsnNode(Opcodes.DUP));
                                    hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                                    hook.add(new InsnNode(Opcodes.SWAP));
                                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT,
                                            "beginRenderTask", "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
                                    instructions.insert(call, hook);
                                } else if (call.getOpcode() == Opcodes.INVOKEVIRTUAL
                                        && call.owner.equals("java/util/concurrent/PriorityBlockingQueue")
                                        && call.name.equals("add")
                                        && call.desc.equals("(Ljava/lang/Object;)Z")) {
                                    retryQueueAddPending = true;
                                }
                            } else if (insn.getOpcode() == Opcodes.POP && retryQueueAddPending) {
                                retryQueueAddPending = false;
                                InsnList hook = new InsnList();
                                hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                                hook.add(new VarInsnNode(Opcodes.ALOAD, 3));
                                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT,
                                        "recordRenderTaskRetry", "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
                                instructions.insert(insn, hook);
                            } else if (insn.getOpcode() == Opcodes.RETURN) {
                                InsnList hook = new InsnList();
                                hook.add(new InsnNode(Opcodes.ICONST_0));
                                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT,
                                        "finishRenderTask", "(Z)V", false));
                                instructions.insertBefore(insn, hook);
                            }
                            insn = next;
                        }
                        if (instructions.size() > 0) {
                            LabelNode tryStart = new LabelNode();
                            LabelNode tryEnd = new LabelNode();
                            LabelNode catchHandler = new LabelNode();
                            instructions.insert(tryStart);
                            instructions.add(tryEnd);
                            instructions.add(catchHandler);
                            instructions.add(new InsnNode(Opcodes.ICONST_1));
                            instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, VOXY_RENDER_COMPAT,
                                    "finishRenderTask", "(Z)V", false));
                            instructions.add(new InsnNode(Opcodes.ATHROW));
                            tryCatchBlocks.add(new TryCatchBlockNode(tryStart, tryEnd, catchHandler, null));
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                        VOXY_CLIENT_LEVEL_CALLBACK_LEGACY,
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
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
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
                    method.visitMethodInsn(Opcodes.INVOKESTATIC, "me/cortex/voxy/client/VoxyClient", "initVoxyClient", "()V", false);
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

    private static byte[] patchVoxyIngestSnapshot(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_INGEST_SERVICE)) return input;

        String enqueueDesc = "(Lme/cortex/voxy/common/world/WorldEngine;L" + LEVEL_CHUNK + ";)Z";
        String shouldIngestDesc = "(L" + LEVEL_CHUNK_SECTION + ";III)Z";
        String rawIngestDesc = "(Lme/cortex/voxy/common/world/WorldEngine;L" + LEVEL_CHUNK_SECTION
                + ";IIIL" + DATA_LAYER + ";L" + DATA_LAYER + ";)Z";
        int[] enqueuePatched = new int[1];
        int[] sectionHooks = new int[1];
        int[] rawPatched = new int[1];

        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        for (MethodNode method : node.methods) {
            if (method.name.equals("enqueueIngest") && method.desc.equals(enqueueDesc)) {
                enqueuePatched[0]++;
                int callOrdinal = 0;
                for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; ) {
                    AbstractInsnNode next = insn.getNext();
                    if (insn instanceof MethodInsnNode call
                            && call.getOpcode() == Opcodes.INVOKESTATIC
                            && call.owner.equals(VOXY_INGEST_SERVICE)
                            && call.name.equals("shouldIngestSection")
                            && call.desc.equals(shouldIngestDesc)) {
                        int ordinal = callOrdinal++;
                        if (ordinal == 1 || ordinal == 2) {
                            AbstractInsnNode ifne = nextRealInstruction(call);
                            AbstractInsnNode skipGoto = nextRealInstruction(ifne);
                            if (!(ifne instanceof JumpInsnNode proceedJump) || proceedJump.getOpcode() != Opcodes.IFNE
                                    || !(skipGoto instanceof JumpInsnNode skipJump) || skipJump.getOpcode() != Opcodes.GOTO) {
                                throw new IllegalStateException("Unsupported Voxy VoxelIngestService.enqueueIngest branch layout");
                            }
                            AbstractInsnNode getZField = previousRealInstruction(call);
                            AbstractInsnNode getPosZ = previousRealInstruction(getZField);
                            AbstractInsnNode loadChunkZ = previousRealInstruction(getPosZ);
                            AbstractInsnNode loadSectionY = previousRealInstruction(loadChunkZ);
                            AbstractInsnNode getXField = previousRealInstruction(loadSectionY);
                            AbstractInsnNode getPosX = previousRealInstruction(getXField);
                            AbstractInsnNode loadChunkX = previousRealInstruction(getPosX);
                            AbstractInsnNode loadSection = previousRealInstruction(loadChunkX);
                            if (!(loadSectionY instanceof VarInsnNode yVar) || yVar.getOpcode() != Opcodes.ILOAD
                                    || !(loadSection instanceof VarInsnNode sVar) || sVar.getOpcode() != Opcodes.ALOAD) {
                                throw new IllegalStateException("Unsupported Voxy VoxelIngestService.enqueueIngest local layout");
                            }
                            InsnList snapshot = new InsnList();
                            snapshot.add(new VarInsnNode(Opcodes.ALOAD, sVar.var));
                            snapshot.add(new VarInsnNode(Opcodes.ALOAD, 2));
                            snapshot.add(new VarInsnNode(Opcodes.ILOAD, yVar.var));
                            snapshot.add(new MethodInsnNode(
                                    Opcodes.INVOKESTATIC,
                                    VOXY_COPYCATS_COMPAT,
                                    "snapshotSection",
                                    "(Ljava/lang/Object;Ljava/lang/Object;I)Ljava/lang/Object;",
                                    false
                            ));
                            snapshot.add(new TypeInsnNode(Opcodes.CHECKCAST, LEVEL_CHUNK_SECTION));
                            snapshot.add(new InsnNode(Opcodes.DUP));
                            snapshot.add(new VarInsnNode(Opcodes.ASTORE, sVar.var));
                            snapshot.add(new JumpInsnNode(Opcodes.IFNULL, skipJump.label));
                            method.instructions.insert(proceedJump.label, snapshot);
                            sectionHooks[0]++;
                        }
                    } else if (insn.getOpcode() == Opcodes.IRETURN) {
                        method.instructions.insertBefore(insn, new MethodInsnNode(
                                Opcodes.INVOKESTATIC, VOXY_COPYCATS_COMPAT, "endChunkIngest", "()V", false));
                    }
                    insn = next;
                }
                LabelNode tryStart = new LabelNode();
                LabelNode tryEnd = new LabelNode();
                LabelNode catchHandler = new LabelNode();
                InsnList begin = new InsnList();
                begin.add(new VarInsnNode(Opcodes.ALOAD, 2));
                begin.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC, VOXY_COPYCATS_COMPAT, "beginChunkIngest", "(Ljava/lang/Object;)V", false));
                begin.add(tryStart);
                method.instructions.insert(begin);
                method.instructions.add(tryEnd);
                method.instructions.add(catchHandler);
                method.instructions.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC, VOXY_COPYCATS_COMPAT, "endChunkIngest", "()V", false));
                method.instructions.add(new InsnNode(Opcodes.ATHROW));
                method.tryCatchBlocks.add(new TryCatchBlockNode(tryStart, tryEnd, catchHandler, null));
            } else if (method.name.equals("rawIngest0") && method.desc.equals(rawIngestDesc)) {
                rawPatched[0]++;
                LabelNode ready = new LabelNode();
                InsnList prefix = new InsnList();
                prefix.add(new VarInsnNode(Opcodes.ALOAD, 2));
                prefix.add(new VarInsnNode(Opcodes.ILOAD, 3));
                prefix.add(new VarInsnNode(Opcodes.ILOAD, 4));
                prefix.add(new VarInsnNode(Opcodes.ILOAD, 5));
                prefix.add(new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        VOXY_COPYCATS_COMPAT,
                        "snapshotRawSection",
                        "(Ljava/lang/Object;III)Ljava/lang/Object;",
                        false
                ));
                prefix.add(new TypeInsnNode(Opcodes.CHECKCAST, LEVEL_CHUNK_SECTION));
                prefix.add(new InsnNode(Opcodes.DUP));
                prefix.add(new VarInsnNode(Opcodes.ASTORE, 2));
                prefix.add(new JumpInsnNode(Opcodes.IFNONNULL, ready));
                prefix.add(new InsnNode(Opcodes.ICONST_0));
                prefix.add(new InsnNode(Opcodes.IRETURN));
                prefix.add(ready);
                method.instructions.insert(prefix);
            }
        }
        if (enqueuePatched[0] != 1 || sectionHooks[0] != 2 || rawPatched[0] != 1) {
            throw new IllegalStateException("Unsupported Voxy VoxelIngestService layout: enqueue="
                    + enqueuePatched[0] + ", sections=" + sectionHooks[0] + ", raw=" + rawPatched[0]);
        }

        ClassWriter writer = RoxyBytecodePipeline.newClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode nextRealInstruction(AbstractInsnNode instruction) {
        for (AbstractInsnNode current = instruction == null ? null : instruction.getNext();
             current != null;
             current = current.getNext()) {
            if (current.getOpcode() >= 0) return current;
        }
        return null;
    }

    private static AbstractInsnNode previousRealInstruction(AbstractInsnNode instruction) {
        for (AbstractInsnNode current = instruction == null ? null : instruction.getPrevious();
             current != null;
             current = current.getPrevious()) {
            if (current.getOpcode() >= 0) return current;
        }
        return null;
    }
}
