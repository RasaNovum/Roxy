package net.rasanovum.roxy.loader;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

public final class RoxyIntelPrefixSumPatch {
    public static final String MDIC_SECTION_RENDERER =
            "me/cortex/voxy/client/core/rendering/section/backend/mdic/MDICSectionRenderer";
    private static final String CAPABILITIES = "me/cortex/voxy/client/core/gl/Capabilities";
    private static final String CAPABILITIES_DESC = "L" + CAPABILITIES + ";";
    private static final String SUBGROUP_SHADER = "voxy:util/prefixsum/inital3.comp";
    private static final String SIMPLE_SHADER = "voxy:util/prefixsum/simple.comp";

    private RoxyIntelPrefixSumPatch() {
    }

    public static byte[] patch(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!MDIC_SECTION_RENDERER.equals(reader.getClassName())) return input;

        ClassNode node = new ClassNode();
        reader.accept(node, 0);

        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) continue;

            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof JumpInsnNode jump) || jump.getOpcode() != Opcodes.IFEQ) continue;

                AbstractInsnNode getSubgroup = previousRealInstruction(jump);
                if (!isCapabilitiesBooleanField(getSubgroup, "subgroup")) continue;

                AbstractInsnNode getInstance = previousRealInstruction(getSubgroup);
                if (!isCapabilitiesInstance(getInstance)) continue;

                AbstractInsnNode next = nextRealInstruction(jump);
                if (isIntelGuard(next, jump.label)) {
                    return input;
                }
                if (!(next instanceof LdcInsnNode subgroupLdc) || !SUBGROUP_SHADER.equals(subgroupLdc.cst)) continue;

                AbstractInsnNode fallback = nextRealInstruction(jump.label);
                if (!(fallback instanceof LdcInsnNode simpleLdc) || !SIMPLE_SHADER.equals(simpleLdc.cst)) continue;

                InsnList guard = new InsnList();
                guard.add(new FieldInsnNode(Opcodes.GETSTATIC, CAPABILITIES, "INSTANCE", CAPABILITIES_DESC));
                guard.add(new FieldInsnNode(Opcodes.GETFIELD, CAPABILITIES, "isIntel", "Z"));
                guard.add(new JumpInsnNode(Opcodes.IFNE, jump.label));
                method.instructions.insert(jump, guard);
                changed = true;
                break;
            }
        }

        if (!changed) return input;

        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean isIntelGuard(AbstractInsnNode first, AbstractInsnNode targetLabel) {
        if (!isCapabilitiesInstance(first)) return false;
        AbstractInsnNode second = nextRealInstruction(first);
        if (!isCapabilitiesBooleanField(second, "isIntel")) return false;
        AbstractInsnNode third = nextRealInstruction(second);
        return third instanceof JumpInsnNode jump
                && jump.getOpcode() == Opcodes.IFNE
                && jump.label == targetLabel;
    }

    private static boolean isCapabilitiesInstance(AbstractInsnNode insn) {
        return insn instanceof FieldInsnNode field
                && field.getOpcode() == Opcodes.GETSTATIC
                && CAPABILITIES.equals(field.owner)
                && "INSTANCE".equals(field.name)
                && CAPABILITIES_DESC.equals(field.desc);
    }

    private static boolean isCapabilitiesBooleanField(AbstractInsnNode insn, String name) {
        return insn instanceof FieldInsnNode field
                && field.getOpcode() == Opcodes.GETFIELD
                && CAPABILITIES.equals(field.owner)
                && name.equals(field.name)
                && "Z".equals(field.desc);
    }

    private static AbstractInsnNode previousRealInstruction(AbstractInsnNode insn) {
        if (insn == null) return null;
        AbstractInsnNode prev = insn.getPrevious();
        while (prev != null && prev.getOpcode() < 0) {
            prev = prev.getPrevious();
        }
        return prev;
    }

    private static AbstractInsnNode nextRealInstruction(AbstractInsnNode insn) {
        if (insn == null) return null;
        AbstractInsnNode next = insn.getNext();
        while (next != null && next.getOpcode() < 0) {
            next = next.getNext();
        }
        return next;
    }
}
