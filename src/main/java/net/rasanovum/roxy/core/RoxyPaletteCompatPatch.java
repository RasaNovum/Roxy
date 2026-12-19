package net.rasanovum.roxy.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public final class RoxyPaletteCompatPatch {
    public static final String WORLD_CONVERSION_FACTORY = "me/cortex/voxy/common/voxelization/WorldConversionFactory";

    private RoxyPaletteCompatPatch() {
    }

    public static byte[] patch(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(WORLD_CONVERSION_FACTORY)) return input;
        ClassWriter writer = new ClassWriter(reader, 0);
        int[] matches = new int[2];
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (name.equals("setupLocalPalette")) {
                    return new MethodVisitor(Opcodes.ASM9, delegate) {
                        @Override
                        public void visitFieldInsn(int opcode, String owner, String field, String desc) {
                            if (opcode == Opcodes.GETSTATIC
                                    && owner.equals(WORLD_CONVERSION_FACTORY)
                                    && field.equals("LITHIUM_INSTALLED")
                                    && desc.equals("Z")) {
                                super.visitInsn(Opcodes.ICONST_1);
                                matches[0]++;
                                return;
                            }
                            super.visitFieldInsn(opcode, owner, field, desc);
                        }
                    };
                }
                if (name.equals("setupLithiumLocalPallet")) {
                    return new MethodVisitor(Opcodes.ASM9, delegate) {
                        @Override
                        public void visitTypeInsn(int opcode, String type) {
                            if (opcode == Opcodes.INSTANCEOF && type.endsWith("/LithiumHashPalette")) {
                                super.visitInsn(Opcodes.POP);
                                super.visitInsn(Opcodes.ICONST_1);
                                matches[1]++;
                                return;
                            }
                            super.visitTypeInsn(opcode, type);
                        }
                    };
                }
                return delegate;
            }
        }, 0);
        if (matches[0] != 1 || matches[1] != 1) {
            throw new IllegalStateException("Unsupported Voxy palette conversion layout");
        }
        return writer.toByteArray();
    }
}
