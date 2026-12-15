package net.rasanovum.roxy.loader;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public final class RoxyMacOSGraphicsPatch {
    public static final String VOXY_CLIENT = "me/cortex/voxy/client/VoxyClient";
    private static final String MACOS_GRAPHICS = "net/rasanovum/roxy/loader/RoxyMacOSGraphics";

    private RoxyMacOSGraphicsPatch() {
    }

    public static byte[] patchVoxyClient(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!VOXY_CLIENT.equals(reader.getClassName())) return input;
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        MethodNode method = node.methods.stream()
                .filter(m -> m.name.equals("initVoxyClient") && m.desc.equals("()V"))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unsupported Voxy client initialization"));
        for (var instruction : method.instructions.toArray()) {
            if (instruction instanceof MethodInsnNode call
                    && MACOS_GRAPHICS.equals(call.owner)
                    && "canInitializeVoxy".equals(call.name)) {
                return input;
            }
        }
        for (var instruction : method.instructions.toArray()) {
            if (instruction.getOpcode() == Opcodes.RETURN) {
                method.instructions.insertBefore(instruction, new MethodInsnNode(
                        Opcodes.INVOKESTATIC, MACOS_GRAPHICS, "onVoxyInitialized", "()V", false));
            }
        }
        LabelNode continuation = new LabelNode();
        InsnList guard = new InsnList();
        guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MACOS_GRAPHICS, "canInitializeVoxy", "()Z", false));
        guard.add(new JumpInsnNode(Opcodes.IFNE, continuation));
        guard.add(new InsnNode(Opcodes.RETURN));
        guard.add(continuation);
        guard.add(new FrameNode(Opcodes.F_NEW, 0, null, 0, null));
        method.instructions.insert(guard);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
