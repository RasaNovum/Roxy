package net.rasanovum.roxy.loader;

import net.rasanovum.roxy.core.RoxyInstanceLockPatch;
import net.rasanovum.roxy.core.RoxyIrisSamplerPatch;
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

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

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
    private static final String GL_TEXTURE = "com/mojang/blaze3d/opengl/GlTexture";
    private static final String GPU_COMPAT = "net/rasanovum/roxy/loader/RoxyGpuCompat";
    private static final String MINECRAFT = "net/minecraft/client/Minecraft";
    private static final String BLOCK = "net/minecraft/world/level/block/Block";
    private static final String BLOCK_COLOR = "net/minecraft/client/color/block/BlockColor";
    private static final String BLOCK_COLORS = "net/minecraft/client/color/block/BlockColors";
    private static final String VOXY_MODEL_FACTORY = "me/cortex/voxy/client/core/model/ModelFactory";
    private static final String COLOR_COMPAT = "net/rasanovum/roxy/bridge/RoxyColorBridge";

    private RoxyBytecodeRemapper() {
    }

    public static byte[] remap(byte[] input, RoxyMappings mappings) {
        ClassReader reader = new ClassReader(input);
        MixinMetadata metadata = MixinMetadata.read(reader);
        String sourceClass = reader.getClassName();
        RoxyRemapper remapper = new RoxyRemapper(mappings, sourceClass, metadata);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new RoxyClassRemapper(writer, remapper, metadata), 0);
        return RoxyIrisSamplerPatch.patch(RoxyInstanceLockPatch.patch(RoxyIntelPrefixSumPatch.patch(RoxyVertigoIngestPatch.patch(RoxyFramebufferResizePatch.patchNormalRenderPipeline(
                patchVoxyModelColorGetter(patchVoxyMissingStates(patchNeoForgeColorMapAccess(
                        patchMacOSGraphicsGuard(patchVoxyJomlMemoryAccess(
                                patchNeoForgeGpuTextureCasts(patchClasspathDirectoryScan(writer.toByteArray()))))
                )))
        )))));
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

    private static byte[] patchNeoForgeGpuTextureCasts(byte[] input) {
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
                    public void visitTypeInsn(int opcode, String type) {
                        if (opcode == Opcodes.CHECKCAST && type.equals(GL_TEXTURE)) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    GPU_COMPAT,
                                    "unwrapGlTexture",
                                    "(Ljava/lang/Object;)L" + GL_TEXTURE + ";",
                                    false
                            );
                        } else {
                            super.visitTypeInsn(opcode, type);
                        }
                    }
                };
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
                        && descriptor.equals("(L" + BLOCK + ";)L" + BLOCK_COLOR + ";")) {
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
                            "(L" + BLOCK_COLORS + ";L" + BLOCK + ";)L" + BLOCK_COLOR + ";",
                            false
                    );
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
                                    "(L" + BLOCK_COLORS + ";)Lnet/minecraft/core/IdMapper;",
                                    false
                            );
                        } else {
                            super.visitFieldInsn(opcode, owner, name, descriptor);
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
            return mappings.mapClass(internalName);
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
                return remapper.mappings.mapMemberReference(value, metadata.targetOwner());
            }
            if (descriptor.equals(AT) && name.equals("target")) {
                return remapper.mappings.mapMemberReference(value, metadata.targetOwner());
            }
            if ((descriptor.equals(ACCESSOR) || descriptor.equals(INVOKER)) && name.equals("value")) {
                return remapper.mappings.mapMemberReference(value, metadata.targetOwner());
            }
            return value;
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
