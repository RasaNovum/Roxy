package net.rasanovum.roxy.loader;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class RoxyFramebufferResizePatch {
    public static final String NORMAL_RENDER_PIPELINE = "me/cortex/voxy/client/core/NormalRenderPipeline";
    private static final String SETUP_DESC = "(Lme/cortex/voxy/client/core/rendering/Viewport;III)I";
    private static final String DEPTH_FRAMEBUFFER = "me/cortex/voxy/client/core/rendering/util/DepthFramebuffer";
    private static final String GL_FRAMEBUFFER = "me/cortex/voxy/client/core/gl/GlFramebuffer";
    private static final String GL_TEXTURE = "me/cortex/voxy/client/core/gl/GlTexture";
    private static final String GL45C = "org/lwjgl/opengl/GL45C";
    private static final int GL_COLOR_ATTACHMENT0 = 36064;

    private RoxyFramebufferResizePatch() {
    }

    public static byte[] patchNormalRenderPipeline(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!NORMAL_RENDER_PIPELINE.equals(reader.getClassName())) return input;

        ClassNode node = new ClassNode();
        reader.accept(node, 0);

        MethodNode setup = null;
        for (MethodNode method : node.methods) {
            if ("setup".equals(method.name) && SETUP_DESC.equals(method.desc)) {
                setup = method;
                break;
            }
        }
        if (setup == null) return input;

        AbstractInsnNode resizeCall = null;
        AbstractInsnNode colourFreeStart = null;
        int colourFreeMatches = 0;

        for (AbstractInsnNode insn = setup.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call) {
                if (call.getOpcode() == Opcodes.INVOKEVIRTUAL
                        && DEPTH_FRAMEBUFFER.equals(call.owner)
                        && "resize".equals(call.name)
                        && "(II)Z".equals(call.desc)) {
                    resizeCall = call;
                    break;
                }
                if (call.getOpcode() == Opcodes.INVOKESTATIC
                        && GL45C.equals(call.owner)
                        && "glNamedFramebufferTexture".equals(call.name)
                        && "(IIII)V".equals(call.desc)) {
                    return input;
                }
                if (call.getOpcode() == Opcodes.INVOKEVIRTUAL
                        && GL_TEXTURE.equals(call.owner)
                        && "free".equals(call.name)
                        && "()V".equals(call.desc)) {
                    AbstractInsnNode fieldLoad = previousRealInstruction(call);
                    if (fieldLoad instanceof FieldInsnNode getField
                            && getField.getOpcode() == Opcodes.GETFIELD
                            && NORMAL_RENDER_PIPELINE.equals(getField.owner)
                            && "colourTex".equals(getField.name)
                            && ("L" + GL_TEXTURE + ";").equals(getField.desc)) {
                        AbstractInsnNode receiver = previousRealInstruction(getField);
                        if (receiver instanceof VarInsnNode aload
                                && aload.getOpcode() == Opcodes.ALOAD
                                && aload.var == 0) {
                            colourFreeStart = aload;
                            colourFreeMatches++;
                        }
                    }
                }
            }
        }

        if (resizeCall == null || colourFreeMatches == 0) return input;
        if (colourFreeMatches != 1) {
            throw new IllegalStateException("Ambiguous Voxy NormalRenderPipeline.setup colourTex free site");
        }

        setup.instructions.insertBefore(colourFreeStart, buildDetachInstructions());

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode previousRealInstruction(AbstractInsnNode insn) {
        AbstractInsnNode prev = insn.getPrevious();
        while (prev != null && prev.getOpcode() < 0) {
            prev = prev.getPrevious();
        }
        return prev;
    }

    private static InsnList buildDetachInstructions() {
        InsnList insns = new InsnList();

        pushMainFbId(insns);
        insns.add(new LdcInsnNode(GL_COLOR_ATTACHMENT0));
        insns.add(new InsnNode(Opcodes.ICONST_0));
        insns.add(new InsnNode(Opcodes.ICONST_0));
        insns.add(new MethodInsnNode(Opcodes.INVOKESTATIC, GL45C, "glNamedFramebufferTexture", "(IIII)V", false));

        pushMainFbId(insns);
        pushDepthAttachmentType(insns);
        insns.add(new InsnNode(Opcodes.ICONST_0));
        insns.add(new InsnNode(Opcodes.ICONST_0));
        insns.add(new MethodInsnNode(Opcodes.INVOKESTATIC, GL45C, "glNamedFramebufferTexture", "(IIII)V", false));

        pushSsaoFbId(insns);
        insns.add(new LdcInsnNode(GL_COLOR_ATTACHMENT0));
        insns.add(new InsnNode(Opcodes.ICONST_0));
        insns.add(new InsnNode(Opcodes.ICONST_0));
        insns.add(new MethodInsnNode(Opcodes.INVOKESTATIC, GL45C, "glNamedFramebufferTexture", "(IIII)V", false));

        pushSsaoFbId(insns);
        pushDepthAttachmentType(insns);
        insns.add(new InsnNode(Opcodes.ICONST_0));
        insns.add(new InsnNode(Opcodes.ICONST_0));
        insns.add(new MethodInsnNode(Opcodes.INVOKESTATIC, GL45C, "glNamedFramebufferTexture", "(IIII)V", false));

        return insns;
    }

    private static void pushMainFbId(InsnList insns) {
        insns.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insns.add(new FieldInsnNode(Opcodes.GETFIELD, NORMAL_RENDER_PIPELINE, "fb", "L" + DEPTH_FRAMEBUFFER + ";"));
        insns.add(new FieldInsnNode(Opcodes.GETFIELD, DEPTH_FRAMEBUFFER, "framebuffer", "L" + GL_FRAMEBUFFER + ";"));
        insns.add(new FieldInsnNode(Opcodes.GETFIELD, GL_FRAMEBUFFER, "id", "I"));
    }

    private static void pushSsaoFbId(InsnList insns) {
        insns.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insns.add(new FieldInsnNode(Opcodes.GETFIELD, NORMAL_RENDER_PIPELINE, "fbSSAO", "L" + GL_FRAMEBUFFER + ";"));
        insns.add(new FieldInsnNode(Opcodes.GETFIELD, GL_FRAMEBUFFER, "id", "I"));
    }

    private static void pushDepthAttachmentType(InsnList insns) {
        insns.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insns.add(new FieldInsnNode(Opcodes.GETFIELD, NORMAL_RENDER_PIPELINE, "fb", "L" + DEPTH_FRAMEBUFFER + ";"));
        insns.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, DEPTH_FRAMEBUFFER, "getDepthAttachmentType", "()I", false));
    }
}
