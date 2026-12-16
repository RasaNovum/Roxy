package net.rasanovum.roxy.loader;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class RoxyVertigoIngestPatch {
    public static final String VOXY_INGEST_SERVICE = "me/cortex/voxy/common/world/service/VoxelIngestService";
    private static final String VERTIGO_COMPAT = "net/rasanovum/roxy/compat/RoxyVertigoCompat";
    private static final String LEVEL_CHUNK_SECTION_MOJMAP = "net/minecraft/world/level/chunk/LevelChunkSection";
    private static final String LEVEL_CHUNK_SECTION_INTERMEDIARY = "net/minecraft/class_2826";
    private static final String SHOULD_INGEST_MOJMAP = "(L" + LEVEL_CHUNK_SECTION_MOJMAP + ";III)Z";
    private static final String SHOULD_INGEST_INTERMEDIARY = "(L" + LEVEL_CHUNK_SECTION_INTERMEDIARY + ";III)Z";

    private RoxyVertigoIngestPatch() {
    }

    public static byte[] patch(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!VOXY_INGEST_SERVICE.equals(reader.getClassName())) return input;

        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);

        MethodNode target = null;
        String sectionType = null;
        for (MethodNode method : node.methods) {
            if (!"shouldIngestSection".equals(method.name)) continue;
            if ((method.access & Opcodes.ACC_STATIC) == 0) continue;
            if (SHOULD_INGEST_MOJMAP.equals(method.desc)) {
                target = method;
                sectionType = LEVEL_CHUNK_SECTION_MOJMAP;
                break;
            }
            if (SHOULD_INGEST_INTERMEDIARY.equals(method.desc)) {
                target = method;
                sectionType = LEVEL_CHUNK_SECTION_INTERMEDIARY;
                break;
            }
        }
        if (target == null) return input;

        for (AbstractInsnNode insn = target.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKESTATIC
                    && VERTIGO_COMPAT.equals(call.owner)
                    && "shouldIngestSection".equals(call.name)) {
                return input;
            }
        }

        LabelNode proceed = new LabelNode();
        InsnList guard = new InsnList();
        guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
        guard.add(new VarInsnNode(Opcodes.ILOAD, 1));
        guard.add(new VarInsnNode(Opcodes.ILOAD, 2));
        guard.add(new VarInsnNode(Opcodes.ILOAD, 3));
        guard.add(new MethodInsnNode(
                Opcodes.INVOKESTATIC,
                VERTIGO_COMPAT,
                "shouldIngestSection",
                "(Ljava/lang/Object;III)Z",
                false
        ));
        guard.add(new JumpInsnNode(Opcodes.IFNE, proceed));
        guard.add(new InsnNode(Opcodes.ICONST_0));
        guard.add(new InsnNode(Opcodes.IRETURN));
        guard.add(proceed);
        guard.add(new FrameNode(
                Opcodes.F_NEW,
                4,
                new Object[]{sectionType, Opcodes.INTEGER, Opcodes.INTEGER, Opcodes.INTEGER},
                0,
                new Object[0]
        ));
        target.instructions.insert(guard);

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
