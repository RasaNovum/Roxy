package net.rasanovum.roxy.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

import static org.objectweb.asm.Opcodes.ACC_FINAL;
import static org.objectweb.asm.Opcodes.ACC_PRIVATE;
import static org.objectweb.asm.Opcodes.ACC_STATIC;
import static org.objectweb.asm.Opcodes.ACC_SYNTHETIC;
import static org.objectweb.asm.Opcodes.ALOAD;
import static org.objectweb.asm.Opcodes.ASTORE;
import static org.objectweb.asm.Opcodes.ATHROW;
import static org.objectweb.asm.Opcodes.F_NEW;
import static org.objectweb.asm.Opcodes.GETFIELD;
import static org.objectweb.asm.Opcodes.IFNE;
import static org.objectweb.asm.Opcodes.INTEGER;
import static org.objectweb.asm.Opcodes.INVOKEVIRTUAL;
import static org.objectweb.asm.Opcodes.LLOAD;
import static org.objectweb.asm.Opcodes.LONG;
import static org.objectweb.asm.Opcodes.LSTORE;

public final class RoxyInstanceLockPatch {
    private static final String OWNER = "me/cortex/voxy/commonImpl/VoxyInstance";
    private static final String LOCK = "java/util/concurrent/locks/StampedLock";
    private static final String MARKER = "roxy$unlockWorldLockOnFailure";
    private static final String DESCRIPTOR =
            "(Lme/cortex/voxy/commonImpl/WorldIdentifier;Z)Lme/cortex/voxy/common/world/WorldEngine;";

    private RoxyInstanceLockPatch() {
    }

    public static byte[] patch(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(OWNER)) return input;
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.EXPAND_FRAMES);
        if (node.fields.stream().anyMatch(field -> field.name.equals(MARKER))) return input;

        MethodNode method = node.methods.stream()
                .filter(candidate -> candidate.name.equals("getOrCreate") && candidate.desc.equals(DESCRIPTOR))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Roxy: Voxy world lock method is missing"));
        if (!method.tryCatchBlocks.isEmpty()) {
            throw new IllegalStateException("Roxy: unexpected Voxy world lock handlers");
        }

        VarInsnNode store = null;
        JumpInsnNode running = null;
        List<AbstractInsnNode> unlockStarts = new ArrayList<>();
        for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
            if (instruction instanceof MethodInsnNode call
                    && call.owner.equals(LOCK)
                    && call.name.equals("writeLock")
                    && call.desc.equals("()J")) {
                AbstractInsnNode next = nextCode(instruction);
                if (store != null || !(next instanceof VarInsnNode variable) || variable.getOpcode() != LSTORE || variable.var != 4) {
                    throw new IllegalStateException("Roxy: unexpected Voxy world write lock layout");
                }
                store = variable;
            } else if (store != null && running == null && instruction instanceof JumpInsnNode jump && jump.getOpcode() == IFNE) {
                running = jump;
            } else if (instruction instanceof MethodInsnNode call
                    && call.owner.equals(LOCK)
                    && call.name.equals("unlockWrite")
                    && call.desc.equals("(J)V")) {
                AbstractInsnNode stamp = previousCode(instruction);
                AbstractInsnNode lockField = previousCode(stamp);
                AbstractInsnNode owner = previousCode(lockField);
                if (!(stamp instanceof VarInsnNode var) || var.getOpcode() != LLOAD || var.var != 4
                        || !(lockField instanceof FieldInsnNode field) || field.getOpcode() != GETFIELD
                        || !field.owner.equals(OWNER) || !field.name.equals("activeWorldLock") || !field.desc.equals("L" + LOCK + ";")
                        || !(owner instanceof VarInsnNode object) || object.getOpcode() != ALOAD || object.var != 0) {
                    throw new IllegalStateException("Roxy: unexpected Voxy world unlock layout");
                }
                unlockStarts.add(owner);
            }
        }
        if (store == null || running == null || unlockStarts.size() != 2
                || method.instructions.indexOf(running.label) <= method.instructions.indexOf(unlockStarts.get(0))
                || method.instructions.indexOf(running.label) >= method.instructions.indexOf(unlockStarts.get(1))) {
            throw new IllegalStateException("Roxy: unsupported Voxy world lock control flow");
        }
        LabelNode start = new LabelNode();
        LabelNode firstEnd = new LabelNode();
        LabelNode secondEnd = new LabelNode();
        LabelNode handler = new LabelNode();
        method.instructions.insert(store, start);
        method.instructions.insertBefore(unlockStarts.get(0), firstEnd);
        method.instructions.insertBefore(unlockStarts.get(1), secondEnd);
        int exceptionLocal = method.maxLocals;
        method.maxLocals++;
        InsnList cleanup = new InsnList();
        cleanup.add(handler);
        cleanup.add(new FrameNode(
                F_NEW,
                5,
                new Object[]{OWNER, "me/cortex/voxy/commonImpl/WorldIdentifier", INTEGER, "me/cortex/voxy/common/world/WorldEngine", LONG},
                1,
                new Object[]{"java/lang/Throwable"}
        ));
        cleanup.add(new VarInsnNode(ASTORE, exceptionLocal));
        cleanup.add(new VarInsnNode(ALOAD, 0));
        cleanup.add(new FieldInsnNode(GETFIELD, OWNER, "activeWorldLock", "L" + LOCK + ";"));
        cleanup.add(new VarInsnNode(LLOAD, 4));
        cleanup.add(new MethodInsnNode(INVOKEVIRTUAL, LOCK, "unlockWrite", "(J)V", false));
        cleanup.add(new VarInsnNode(ALOAD, exceptionLocal));
        cleanup.add(new InsnNode(ATHROW));
        method.instructions.add(cleanup);
        method.tryCatchBlocks.add(new TryCatchBlockNode(start, firstEnd, handler, "java/lang/Throwable"));
        method.tryCatchBlocks.add(new TryCatchBlockNode(running.label, secondEnd, handler, "java/lang/Throwable"));
        node.fields.add(new FieldNode(ACC_PRIVATE | ACC_STATIC | ACC_FINAL | ACC_SYNTHETIC, MARKER, "Z", null, 1));
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static AbstractInsnNode nextCode(AbstractInsnNode instruction) {
        do instruction = instruction.getNext(); while (instruction != null && instruction.getOpcode() < 0);
        return instruction;
    }

    private static AbstractInsnNode previousCode(AbstractInsnNode instruction) {
        if (instruction == null) return null;
        do instruction = instruction.getPrevious(); while (instruction != null && instruction.getOpcode() < 0);
        return instruction;
    }
}
