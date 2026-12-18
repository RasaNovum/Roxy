package net.rasanovum.roxy.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

import static org.objectweb.asm.Opcodes.AALOAD;
import static org.objectweb.asm.Opcodes.ACC_FINAL;
import static org.objectweb.asm.Opcodes.ACC_PRIVATE;
import static org.objectweb.asm.Opcodes.ACC_STATIC;
import static org.objectweb.asm.Opcodes.ACC_SYNTHETIC;
import static org.objectweb.asm.Opcodes.ALOAD;
import static org.objectweb.asm.Opcodes.ARRAYLENGTH;
import static org.objectweb.asm.Opcodes.ASTORE;
import static org.objectweb.asm.Opcodes.F_NEW;
import static org.objectweb.asm.Opcodes.GETFIELD;
import static org.objectweb.asm.Opcodes.GOTO;
import static org.objectweb.asm.Opcodes.IADD;
import static org.objectweb.asm.Opcodes.ICONST_0;
import static org.objectweb.asm.Opcodes.IFGE;
import static org.objectweb.asm.Opcodes.IFLT;
import static org.objectweb.asm.Opcodes.IF_ICMPGE;
import static org.objectweb.asm.Opcodes.ILOAD;
import static org.objectweb.asm.Opcodes.INTEGER;
import static org.objectweb.asm.Opcodes.INVOKEINTERFACE;
import static org.objectweb.asm.Opcodes.INVOKESTATIC;
import static org.objectweb.asm.Opcodes.INVOKEVIRTUAL;
import static org.objectweb.asm.Opcodes.ISTORE;
import static org.objectweb.asm.Opcodes.RETURN;

public final class RoxyIrisSamplerPatch {
    public static final String PIPELINE_DATA = "me/cortex/voxy/client/iris/IrisVoxyRenderPipelineData";
    public static final String IRIS_UTIL = "me/cortex/voxy/client/core/util/IrisUtil";
    public static final String VOXY_RENDER_SYSTEM = "me/cortex/voxy/client/core/VoxyRenderSystem";

    private static final String TEXTURE_W_SAMPLER = PIPELINE_DATA + "$TextureWSampler";
    private static final String TEXTURE_W_SAMPLER_ARRAY = "[L" + TEXTURE_W_SAMPLER + ";";
    private static final String IMAGE_BINDER_DESCRIPTOR = "(" + TEXTURE_W_SAMPLER_ARRAY + "I)V";
    private static final String INT_SUPPLIER = "Ljava/util/function/IntSupplier;";
    private static final String IRIS_RENDER_SYSTEM = "net/irisshaders/iris/gl/IrisRenderSystem";
    private static final String IRIS_SAMPLER_LIMITS = "net/irisshaders/iris/gl/sampler/SamplerLimits";
    private static final String ABSTRACT_RENDER_PIPELINE = "me/cortex/voxy/client/core/AbstractRenderPipeline";
    private static final String VIEWPORT = "me/cortex/voxy/client/core/rendering/Viewport";
    private static final String RENDER_OPAQUE_DESCRIPTOR = "(L" + VIEWPORT + ";)V";

    private static final String PIPELINE_DATA_MARKER = "roxy$irisSamplerBindingsPatched";
    private static final String IRIS_UTIL_MARKER = "roxy$irisSamplerClearPatched";
    private static final String RENDER_SYSTEM_MARKER = "roxy$irisSamplerEntryPatched";

    private RoxyIrisSamplerPatch() {
    }

    public static byte[] patch(byte[] input) {
        ClassReader reader = new ClassReader(input);
        String className = reader.getClassName();
        if (className.equals(PIPELINE_DATA)) return patchPipelineData(reader, input);
        if (className.equals(IRIS_UTIL)) return patchIrisUtil(reader, input);
        if (className.equals(VOXY_RENDER_SYSTEM)) return patchRenderSystem(reader, input);
        return input;
    }

    private static byte[] patchPipelineData(ClassReader reader, byte[] input) {
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        if (hasField(node, PIPELINE_DATA_MARKER)) return input;

        List<MethodNode> candidates = node.methods.stream()
                .filter(method -> (method.access & ACC_STATIC) != 0 && method.desc.equals(IMAGE_BINDER_DESCRIPTOR))
                .toList();
        if (candidates.size() != 1) {
            throw new IllegalStateException("Roxy: unsupported Voxy Iris image sampler binder count " + candidates.size());
        }
        MethodNode method = candidates.get(0);
        boolean hasTextureBind = false;
        boolean hasSamplerBind = false;
        for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
            if (instruction instanceof MethodInsnNode call && call.getOpcode() == INVOKESTATIC) {
                if (call.owner.equals("org/lwjgl/opengl/ARBDirectStateAccess")
                        && call.name.equals("glBindTextureUnit")
                        && call.desc.equals("(II)V")) {
                    hasTextureBind = true;
                } else if (call.owner.equals("org/lwjgl/opengl/GL33C")
                        && call.name.equals("glBindSampler")
                        && call.desc.equals("(II)V")) {
                    hasSamplerBind = true;
                }
            }
        }
        if (!hasTextureBind || !hasSamplerBind) {
            throw new IllegalStateException("Roxy: unsupported Voxy Iris image sampler binder layout");
        }

        InsnList body = new InsnList();
        LabelNode loop = new LabelNode();
        LabelNode nonNegative = new LabelNode();
        LabelNode bindRaw = new LabelNode();
        LabelNode done = new LabelNode();

        body.add(new MethodInsnNode(INVOKESTATIC, IRIS_SAMPLER_LIMITS, "get", "()L" + IRIS_SAMPLER_LIMITS + ";", false));
        body.add(new MethodInsnNode(INVOKEVIRTUAL, IRIS_SAMPLER_LIMITS, "getMaxTextureUnits", "()I", false));
        body.add(new VarInsnNode(ISTORE, 2));
        body.add(new InsnNode(ICONST_0));
        body.add(new VarInsnNode(ISTORE, 3));

        body.add(loop);
        body.add(new FrameNode(F_NEW, 4, new Object[]{TEXTURE_W_SAMPLER_ARRAY, INTEGER, INTEGER, INTEGER}, 0, new Object[0]));
        body.add(new VarInsnNode(ILOAD, 3));
        body.add(new VarInsnNode(ALOAD, 0));
        body.add(new InsnNode(ARRAYLENGTH));
        body.add(new JumpInsnNode(IF_ICMPGE, done));

        body.add(new VarInsnNode(ILOAD, 3));
        body.add(new VarInsnNode(ILOAD, 1));
        body.add(new InsnNode(IADD));
        body.add(new VarInsnNode(ISTORE, 4));

        body.add(new VarInsnNode(ALOAD, 0));
        body.add(new VarInsnNode(ILOAD, 3));
        body.add(new InsnNode(AALOAD));
        body.add(new VarInsnNode(ASTORE, 5));

        body.add(new VarInsnNode(ILOAD, 4));
        body.add(new VarInsnNode(ALOAD, 5));
        body.add(new FieldInsnNode(GETFIELD, TEXTURE_W_SAMPLER, "texture", INT_SUPPLIER));
        body.add(new MethodInsnNode(INVOKEINTERFACE, "java/util/function/IntSupplier", "getAsInt", "()I", true));
        body.add(new MethodInsnNode(INVOKESTATIC, "org/lwjgl/opengl/ARBDirectStateAccess", "glBindTextureUnit", "(II)V", false));

        body.add(new VarInsnNode(ALOAD, 5));
        body.add(new FieldInsnNode(GETFIELD, TEXTURE_W_SAMPLER, "sampler", INT_SUPPLIER));
        body.add(new MethodInsnNode(INVOKEINTERFACE, "java/util/function/IntSupplier", "getAsInt", "()I", true));
        body.add(new VarInsnNode(ISTORE, 6));

        body.add(new VarInsnNode(ILOAD, 6));
        body.add(new JumpInsnNode(IFGE, nonNegative));
        body.add(new InsnNode(ICONST_0));
        body.add(new VarInsnNode(ISTORE, 6));

        body.add(nonNegative);
        body.add(new FrameNode(F_NEW, 7, new Object[]{TEXTURE_W_SAMPLER_ARRAY, INTEGER, INTEGER, INTEGER, INTEGER, TEXTURE_W_SAMPLER, INTEGER}, 0, new Object[0]));
        body.add(new VarInsnNode(ILOAD, 4));
        body.add(new JumpInsnNode(IFLT, bindRaw));
        body.add(new VarInsnNode(ILOAD, 4));
        body.add(new VarInsnNode(ILOAD, 2));
        body.add(new JumpInsnNode(IF_ICMPGE, bindRaw));
        body.add(new VarInsnNode(ILOAD, 4));
        body.add(new VarInsnNode(ILOAD, 6));
        body.add(new MethodInsnNode(INVOKESTATIC, IRIS_RENDER_SYSTEM, "bindSamplerToUnit", "(II)V", false));

        body.add(bindRaw);
        body.add(new FrameNode(F_NEW, 7, new Object[]{TEXTURE_W_SAMPLER_ARRAY, INTEGER, INTEGER, INTEGER, INTEGER, TEXTURE_W_SAMPLER, INTEGER}, 0, new Object[0]));
        body.add(new VarInsnNode(ILOAD, 4));
        body.add(new VarInsnNode(ILOAD, 6));
        body.add(new MethodInsnNode(INVOKESTATIC, "org/lwjgl/opengl/GL33C", "glBindSampler", "(II)V", false));
        body.add(new IincInsnNode(3, 1));
        body.add(new JumpInsnNode(GOTO, loop));

        body.add(done);
        body.add(new FrameNode(F_NEW, 4, new Object[]{TEXTURE_W_SAMPLER_ARRAY, INTEGER, INTEGER, INTEGER}, 0, new Object[0]));
        body.add(new InsnNode(RETURN));

        method.instructions = body;
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.maxLocals = 7;

        addMarker(node, PIPELINE_DATA_MARKER);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchIrisUtil(ClassReader reader, byte[] input) {
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        if (hasField(node, IRIS_UTIL_MARKER)) return input;

        MethodNode method = node.methods.stream()
                .filter(candidate -> (candidate.access & ACC_STATIC) != 0
                        && candidate.name.equals("clearIrisSamplers0")
                        && candidate.desc.equals("()V"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Roxy: Voxy IrisUtil.clearIrisSamplers0 is missing"));

        boolean bindsSampler = false;
        for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
            if (instruction instanceof MethodInsnNode call
                    && call.getOpcode() == INVOKESTATIC
                    && call.owner.equals(IRIS_RENDER_SYSTEM)
                    && call.name.equals("bindSamplerToUnit")
                    && call.desc.equals("(II)V")) {
                bindsSampler = true;
                break;
            }
        }
        if (!bindsSampler) {
            throw new IllegalStateException("Roxy: unsupported Voxy IrisUtil.clearIrisSamplers0 layout");
        }

        InsnList body = new InsnList();
        body.add(new MethodInsnNode(INVOKESTATIC, IRIS_RENDER_SYSTEM, "unbindAllSamplers", "()V", false));
        body.add(new InsnNode(RETURN));

        method.instructions = body;
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.maxLocals = 0;

        addMarker(node, IRIS_UTIL_MARKER);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] patchRenderSystem(ClassReader reader, byte[] input) {
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        if (hasField(node, RENDER_SYSTEM_MARKER)) return input;

        MethodNode method = node.methods.stream()
                .filter(candidate -> candidate.name.equals("renderOpaque") && candidate.desc.equals(RENDER_OPAQUE_DESCRIPTOR))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Roxy: VoxyRenderSystem.renderOpaque is missing"));

        AbstractInsnNode target = null;
        for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
            if (instruction instanceof MethodInsnNode call
                    && call.getOpcode() == INVOKEVIRTUAL
                    && call.owner.equals(ABSTRACT_RENDER_PIPELINE)
                    && call.name.equals("preSetup")
                    && call.desc.equals(RENDER_OPAQUE_DESCRIPTOR)) {
                AbstractInsnNode viewportLoad = previousCode(call);
                AbstractInsnNode pipelineField = previousCode(viewportLoad);
                AbstractInsnNode ownerLoad = previousCode(pipelineField);
                if (target != null
                        || !(viewportLoad instanceof VarInsnNode viewportVar) || viewportVar.getOpcode() != ALOAD || viewportVar.var != 1
                        || !(pipelineField instanceof FieldInsnNode field) || field.getOpcode() != GETFIELD
                        || !field.owner.equals(VOXY_RENDER_SYSTEM) || !field.name.equals("pipeline")
                        || !field.desc.equals("L" + ABSTRACT_RENDER_PIPELINE + ";")
                        || !(ownerLoad instanceof VarInsnNode ownerVar) || ownerVar.getOpcode() != ALOAD || ownerVar.var != 0) {
                    throw new IllegalStateException("Roxy: unsupported VoxyRenderSystem.renderOpaque preSetup layout");
                }
                target = ownerLoad;
            }
        }
        if (target == null) {
            throw new IllegalStateException("Roxy: VoxyRenderSystem.renderOpaque preSetup call is missing");
        }

        method.instructions.insertBefore(
                target,
                new MethodInsnNode(INVOKESTATIC, IRIS_UTIL, "clearIrisSamplers", "()V", false)
        );
        addMarker(node, RENDER_SYSTEM_MARKER);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean hasField(ClassNode node, String name) {
        return node.fields.stream().anyMatch(field -> field.name.equals(name));
    }

    private static void addMarker(ClassNode node, String name) {
        node.fields.add(new FieldNode(ACC_PRIVATE | ACC_STATIC | ACC_FINAL | ACC_SYNTHETIC, name, "Z", null, 1));
    }

    private static AbstractInsnNode previousCode(AbstractInsnNode instruction) {
        if (instruction == null) return null;
        do instruction = instruction.getPrevious(); while (instruction != null && instruction.getOpcode() < 0);
        return instruction;
    }
}
