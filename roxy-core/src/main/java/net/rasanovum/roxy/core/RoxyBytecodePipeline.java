package net.rasanovum.roxy.core;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.AnnotationRemapper;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.FieldRemapper;
import org.objectweb.asm.commons.MethodRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.BasicVerifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

public final class RoxyBytecodePipeline {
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

    private static final String MINECRAFT = "net/minecraft/client/Minecraft";
    private static final String MINECRAFT_SCREEN = "Lnet/minecraft/client/gui/screens/Screen;";
    private static final String NEWER_DISCONNECT = "disconnect(" + MINECRAFT_SCREEN + "ZZ)V";
    private static final String MC_1_21_1_DISCONNECT = "disconnect(" + MINECRAFT_SCREEN + "Z)V";

    public static final String PIPELINE_VERSION = "phase2-1211-full-1";

    private static final String FABRIC_LOADER = "net/fabricmc/loader/api/FabricLoader";
    private static final String CONTAINER_ACCESS = "net/rasanovum/roxy/fabric/RoxyVoxyContainerAccess";
    private static final String VOXY_COMMON = "me/cortex/voxy/commonImpl/VoxyCommon";
    private static final String VOXY_SERIALIZATION = "me/cortex/voxy/common/config/Serialization";
    private static final String VOXY_WORLD_MIXIN = "me/cortex/voxy/commonImpl/mixin/minecraft/MixinWorld";
    private static final String VOXY_WORLD_CALLBACK = "voxy$injectIdentifier";
    private static final String VOXY_WORLD_CALLBACK_ORIGINAL = "roxy$voxyInjectIdentifier";
    private static final String VOXY_WORLD_CALLBACK_1_21_1 =
            "(Lnet/minecraft/world/level/storage/WritableLevelData;"
                    + "Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/core/RegistryAccess;"
                    + "Lnet/minecraft/core/Holder;"
                    + "Ljava/util/function/Supplier;ZZJILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    private static final String VOXY_WORLD_CALLBACK_1_21_11 =
            "(Lnet/minecraft/world/level/storage/WritableLevelData;"
                    + "Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/core/RegistryAccess;"
                    + "Lnet/minecraft/core/Holder;"
                    + "ZZJILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

    private final RoxyTargetProfile profile;
    private final RoxyMappings toMojmap;
    private final RoxyMappings toIntermediary;
    private final Map<String, String> classAliases;
    private final Map<String, List<UnaryOperator<byte[]>>> classPatches;
    private final List<UnaryOperator<byte[]>> globalMojmapPatches;

    private RoxyBytecodePipeline(
            RoxyTargetProfile profile,
            RoxyMappings mappings,
            Map<String, String> classAliases,
            Map<String, List<UnaryOperator<byte[]>>> classPatches,
            List<UnaryOperator<byte[]>> globalMojmapPatches
    ) {
        this.profile = profile;
        this.toMojmap = mappings.toMojmap();
        this.toIntermediary = mappings.toIntermediary();
        this.classAliases = Map.copyOf(classAliases);
        this.classPatches = copyPatchMap(classPatches);
        this.globalMojmapPatches = List.copyOf(globalMojmapPatches);
    }

    public static Builder builder(RoxyTargetProfile profile, RoxyMappings mappings) {
        return new Builder(profile, mappings);
    }

    public byte[] transform(byte[] input) {
        byte[] mojmapBytes = remapSinglePass(input, toMojmap, classAliases, true);
        ClassReader reader = new ClassReader(mojmapBytes);
        String mojmapClassName = reader.getClassName();

        byte[] patched = mojmapBytes;
        if (profile.requiresJava17Lowering()) {
            patched = lowerClassVersion(patched, profile.targetClassFileVersion());
        }
        if (mojmapClassName.equals(VOXY_COMMON) || mojmapClassName.equals(VOXY_SERIALIZATION)) {
            patched = patchVoxyModContainerLookup(patched);
        }
        if (mojmapClassName.equals(VOXY_WORLD_MIXIN)) {
            patched = patchVoxyWorldCallback(patched);
        }
        for (UnaryOperator<byte[]> globalPatch : globalMojmapPatches) {
            patched = globalPatch.apply(patched);
        }
        List<UnaryOperator<byte[]>> specific = classPatches.get(mojmapClassName);
        if (specific != null) {
            for (UnaryOperator<byte[]> patch : specific) {
                patched = patch.apply(patched);
            }
        }
        if (profile.outputsIntermediary()) {
            patched = remapSinglePass(patched, toIntermediary, Map.of(), false);
        }
        return patched;
    }

    public static ClassWriter newClassWriter(ClassReader reader, int flags) {
        return new RoxyClassWriter(reader, flags);
    }

    public static void verifyBytecode(byte[] bytecode, String className) {
        ClassReader reader = new ClassReader(bytecode);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        for (MethodNode method : node.methods) {
            if ((method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) continue;
            Analyzer<BasicValue> analyzer = new Analyzer<>(new BasicVerifier());
            try {
                analyzer.analyze(node.name, method);
            } catch (AnalyzerException exception) {
                throw new IllegalStateException(
                        "Bytecode verification failed for " + className + "." + method.name + method.desc,
                        exception
                );
            }
        }
    }

    private byte[] remapSinglePass(
            byte[] input,
            RoxyMappings mappings,
            Map<String, String> aliases,
            boolean applyDisconnectAdapt
    ) {
        ClassReader reader = new ClassReader(input);
        MixinMetadata metadata = MixinMetadata.read(reader);
        String sourceClass = reader.getClassName();
        RoxyRemapper remapper = new RoxyRemapper(mappings, aliases, sourceClass, metadata);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new RoxyClassRemapper(writer, remapper, metadata, applyDisconnectAdapt), 0);
        return writer.toByteArray();
    }

    private static byte[] lowerClassVersion(byte[] input, int maxVersion) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                int major = version & 0xFFFF;
                int effective = major > maxVersion ? maxVersion : version;
                super.visit(effective, access, name, signature, superName, interfaces);
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyModContainerLookup(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, delegate) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String mName, String mDesc, boolean isInterface) {
                        if (opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals(FABRIC_LOADER)
                                && mName.equals("getModContainer")
                                && mDesc.equals("(Ljava/lang/String;)Ljava/util/Optional;")) {
                            super.visitMethodInsn(
                                    Opcodes.INVOKESTATIC,
                                    CONTAINER_ACCESS,
                                    "getModContainer",
                                    "(L" + FABRIC_LOADER + ";Ljava/lang/String;)Ljava/util/Optional;",
                                    false
                            );
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, mName, mDesc, isInterface);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static byte[] patchVoxyWorldCallback(byte[] input) {
        ClassReader reader = new ClassReader(input);
        if (!reader.getClassName().equals(VOXY_WORLD_MIXIN)) return input;
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            private int callbackAccess;
            private boolean callbackFound;

            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                if (!name.equals(VOXY_WORLD_CALLBACK)
                        || !descriptor.equals(VOXY_WORLD_CALLBACK_1_21_11)) {
                    return super.visitMethod(access, name, descriptor, signature, exceptions);
                }
                callbackFound = true;
                callbackAccess = access;
                MethodVisitor original = super.visitMethod(
                        access,
                        VOXY_WORLD_CALLBACK_ORIGINAL,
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
                if (callbackFound) {
                    MethodVisitor method = super.visitMethod(
                            callbackAccess,
                            VOXY_WORLD_CALLBACK,
                            VOXY_WORLD_CALLBACK_1_21_1,
                            null,
                            null
                    );
                    AnnotationVisitor inject = method.visitAnnotation(INJECT, true);
                    AnnotationVisitor methods = inject.visitArray("method");
                    methods.visit(null, "<init>");
                    methods.visitEnd();
                    AnnotationVisitor atArray = inject.visitArray("at");
                    AnnotationVisitor at = atArray.visitAnnotation(null, AT);
                    at.visit("value", "RETURN");
                    at.visitEnd();
                    atArray.visitEnd();
                    inject.visitEnd();

                    boolean isStatic = (callbackAccess & Opcodes.ACC_STATIC) != 0;
                    int firstArgument = isStatic ? 0 : 1;
                    int properties = firstArgument;
                    int key = properties + 1;
                    int registryManager = key + 1;
                    int dimensionEntry = registryManager + 1;
                    int isClient = dimensionEntry + 2;
                    int debugWorld = isClient + 1;
                    int seed = debugWorld + 1;
                    int maxChainedNeighborUpdates = seed + 2;
                    int callbackInfo = maxChainedNeighborUpdates + 1;

                    method.visitCode();
                    if (!isStatic) method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitVarInsn(Opcodes.ALOAD, properties);
                    method.visitVarInsn(Opcodes.ALOAD, key);
                    method.visitVarInsn(Opcodes.ALOAD, registryManager);
                    method.visitVarInsn(Opcodes.ALOAD, dimensionEntry);
                    method.visitVarInsn(Opcodes.ILOAD, isClient);
                    method.visitVarInsn(Opcodes.ILOAD, debugWorld);
                    method.visitVarInsn(Opcodes.LLOAD, seed);
                    method.visitVarInsn(Opcodes.ILOAD, maxChainedNeighborUpdates);
                    method.visitVarInsn(Opcodes.ALOAD, callbackInfo);
                    method.visitMethodInsn(
                            isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL,
                            VOXY_WORLD_MIXIN,
                            VOXY_WORLD_CALLBACK_ORIGINAL,
                            VOXY_WORLD_CALLBACK_1_21_11,
                            false
                    );
                    method.visitInsn(Opcodes.RETURN);
                    method.visitMaxs(isStatic ? 11 : 12, callbackInfo + 1);
                    method.visitEnd();
                }
                super.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }

    private static Map<String, List<UnaryOperator<byte[]>>> copyPatchMap(Map<String, List<UnaryOperator<byte[]>>> source) {
        Map<String, List<UnaryOperator<byte[]>>> copy = new HashMap<>(source.size());
        for (Map.Entry<String, List<UnaryOperator<byte[]>>> entry : source.entrySet()) {
            copy.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        return Map.copyOf(copy);
    }

    public static final class Builder {
        private final RoxyTargetProfile profile;
        private final RoxyMappings mappings;
        private final Map<String, String> classAliases = new HashMap<>();
        private final Map<String, List<UnaryOperator<byte[]>>> classPatches = new HashMap<>();
        private final List<UnaryOperator<byte[]>> globalMojmapPatches = new ArrayList<>();

        private Builder(RoxyTargetProfile profile, RoxyMappings mappings) {
            this.profile = profile;
            this.mappings = mappings;
        }

        public Builder aliasClass(String fromInternal, String toInternal) {
            classAliases.put(fromInternal, toInternal);
            return this;
        }

        public Builder addClassPatch(String mojmapClassName, UnaryOperator<byte[]> patch) {
            classPatches.computeIfAbsent(mojmapClassName, ignored -> new ArrayList<>()).add(patch);
            return this;
        }

        public Builder addGlobalMojmapPatch(UnaryOperator<byte[]> patch) {
            globalMojmapPatches.add(patch);
            return this;
        }

        public RoxyBytecodePipeline build() {
            return new RoxyBytecodePipeline(profile, mappings, classAliases, classPatches, globalMojmapPatches);
        }
    }

    private static final class RoxyClassRemapper extends ClassRemapper {
        private final RoxyRemapper remapper;
        private final MixinMetadata metadata;
        private final boolean applyDisconnectAdapt;

        private RoxyClassRemapper(
                ClassVisitor visitor,
                RoxyRemapper remapper,
                MixinMetadata metadata,
                boolean applyDisconnectAdapt
        ) {
            super(Opcodes.ASM9, visitor, remapper);
            this.remapper = remapper;
            this.metadata = metadata;
            this.applyDisconnectAdapt = applyDisconnectAdapt;
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(descriptor, visitor, remapper, metadata, applyDisconnectAdapt);
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(null, visitor, remapper, metadata, applyDisconnectAdapt);
        }

        @Override
        protected FieldVisitor createFieldRemapper(FieldVisitor visitor) {
            return new RoxyFieldRemapper(visitor, remapper, metadata, applyDisconnectAdapt);
        }

        @Override
        protected MethodVisitor createMethodRemapper(MethodVisitor visitor) {
            return new RoxyMethodRemapper(visitor, remapper, metadata, applyDisconnectAdapt);
        }
    }

    private static final class RoxyFieldRemapper extends FieldRemapper {
        private final RoxyRemapper remapper;
        private final MixinMetadata metadata;
        private final boolean applyDisconnectAdapt;

        private RoxyFieldRemapper(
                FieldVisitor visitor,
                RoxyRemapper remapper,
                MixinMetadata metadata,
                boolean applyDisconnectAdapt
        ) {
            super(Opcodes.ASM9, visitor, remapper);
            this.remapper = remapper;
            this.metadata = metadata;
            this.applyDisconnectAdapt = applyDisconnectAdapt;
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(descriptor, visitor, remapper, metadata, applyDisconnectAdapt);
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(null, visitor, remapper, metadata, applyDisconnectAdapt);
        }
    }

    private static final class RoxyMethodRemapper extends MethodRemapper {
        private final RoxyRemapper remapper;
        private final MixinMetadata metadata;
        private final boolean applyDisconnectAdapt;

        private RoxyMethodRemapper(
                MethodVisitor visitor,
                RoxyRemapper remapper,
                MixinMetadata metadata,
                boolean applyDisconnectAdapt
        ) {
            super(Opcodes.ASM9, visitor, remapper);
            this.remapper = remapper;
            this.metadata = metadata;
            this.applyDisconnectAdapt = applyDisconnectAdapt;
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(descriptor, visitor, remapper, metadata, applyDisconnectAdapt);
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(AnnotationVisitor visitor) {
            return new RoxyAnnotationRemapper(null, visitor, remapper, metadata, applyDisconnectAdapt);
        }
    }

    private static final class RoxyRemapper extends Remapper {
        private final RoxyMappings mappings;
        private final Map<String, String> aliases;
        private final String mixinClass;
        private final MixinMetadata metadata;

        private RoxyRemapper(
                RoxyMappings mappings,
                Map<String, String> aliases,
                String mixinClass,
                MixinMetadata metadata
        ) {
            this.mappings = mappings;
            this.aliases = aliases;
            this.mixinClass = mixinClass;
            this.metadata = metadata;
        }

        @Override
        public String map(String internalName) {
            String mapped = mappings.mapClass(internalName);
            String aliased = aliases.get(mapped);
            return aliased != null ? aliased : mapped;
        }

        @Override
        public String mapFieldName(String owner, String name, String descriptor) {
            if (owner.equals(mixinClass)) {
                MixinMember shadow = metadata.fields.get(new MemberKey(name, descriptor));
                if (shadow == null) shadow = metadata.fieldsByName.get(name);
                if (shadow != null) {
                    boolean hasPrefix = !shadow.prefix.isEmpty() && name.startsWith(shadow.prefix);
                    String targetName = hasPrefix ? name.substring(shadow.prefix.length()) : name;
                    String mapped = mappings.mapFieldName(metadata.targetOwner(), targetName, shadow.descriptor);
                    return hasPrefix ? shadow.prefix + mapped : mapped;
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
                    boolean hasPrefix = !shadow.prefix.isEmpty() && name.startsWith(shadow.prefix);
                    String targetName = hasPrefix ? name.substring(shadow.prefix.length()) : name;
                    String mapped = mappings.mapMethodName(metadata.targetOwner(), targetName, shadow.descriptor);
                    return hasPrefix ? shadow.prefix + mapped : mapped;
                }
            }
            return mappings.mapMethodName(owner, name, descriptor);
        }
    }

    private static final class RoxyClassWriter extends ClassWriter {
        private static final Map<String, Class<?>> LOADED_CACHE = new ConcurrentHashMap<>();
        private final ClassLoader contextClassLoader;
        private final Set<String> missingCache = new HashSet<>();

        private RoxyClassWriter(ClassReader reader, int flags) {
            super(reader, flags);
            this.contextClassLoader = Thread.currentThread().getContextClassLoader();
        }

        @Override
        protected String getCommonSuperClass(String type1, String type2) {
            if (type1.equals(type2)) return type1;
            try {
                Class<?> first = loadClass(type1);
                Class<?> second = loadClass(type2);
                if (first == null || second == null) return "java/lang/Object";
                if (first.isAssignableFrom(second)) return first.getName().replace('.', '/');
                if (second.isAssignableFrom(first)) return second.getName().replace('.', '/');
                if (first.isInterface() || second.isInterface()) return "java/lang/Object";
                do {
                    first = first.getSuperclass();
                } while (first != null && !first.isAssignableFrom(second));
                return first == null ? "java/lang/Object" : first.getName().replace('.', '/');
            } catch (LinkageError | SecurityException ignored) {
                return "java/lang/Object";
            }
        }

        private Class<?> loadClass(String internalName) {
            Class<?> cached = LOADED_CACHE.get(internalName);
            if (cached != null) return cached;
            if (missingCache.contains(internalName)) return null;
            String binaryName = internalName.replace('/', '.');
            ClassLoader ownClassLoader = RoxyBytecodePipeline.class.getClassLoader();
            ClassLoader systemClassLoader = ClassLoader.getSystemClassLoader();
            Class<?> loaded = tryLoad(binaryName, contextClassLoader);
            if (loaded == null && ownClassLoader != contextClassLoader) {
                loaded = tryLoad(binaryName, ownClassLoader);
            }
            if (loaded == null && systemClassLoader != contextClassLoader && systemClassLoader != ownClassLoader) {
                loaded = tryLoad(binaryName, systemClassLoader);
            }
            if (loaded == null) {
                loaded = tryLoad(binaryName, null);
            }
            if (loaded != null) {
                LOADED_CACHE.putIfAbsent(internalName, loaded);
            } else {
                missingCache.add(internalName);
            }
            return loaded;
        }

        private static Class<?> tryLoad(String binaryName, ClassLoader classLoader) {
            try {
                return Class.forName(binaryName, false, classLoader);
            } catch (ClassNotFoundException | LinkageError | SecurityException ignored) {
                return null;
            }
        }
    }

    private static final class RoxyAnnotationRemapper extends AnnotationRemapper {
        private final String descriptor;
        private final RoxyRemapper remapper;
        private final MixinMetadata metadata;
        private final boolean applyDisconnectAdapt;

        private RoxyAnnotationRemapper(
                String descriptor,
                AnnotationVisitor visitor,
                RoxyRemapper remapper,
                MixinMetadata metadata,
                boolean applyDisconnectAdapt
        ) {
            super(Opcodes.ASM9, descriptor, visitor, remapper);
            this.descriptor = descriptor;
            this.remapper = remapper;
            this.metadata = metadata;
            this.applyDisconnectAdapt = applyDisconnectAdapt;
        }

        @Override
        protected AnnotationVisitor createAnnotationRemapper(String descriptor, AnnotationVisitor annotationVisitor) {
            return new RoxyAnnotationRemapper(descriptor, annotationVisitor, remapper, metadata, applyDisconnectAdapt);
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
                    return nested == null ? null : new RoxyAnnotationRemapper(nestedDescriptor, nested, remapper, metadata, applyDisconnectAdapt);
                }

                @Override
                public AnnotationVisitor visitArray(String ignored) {
                    AnnotationVisitor nested = delegate.visitArray(ignored);
                    return nested == null ? null : new RoxyAnnotationRemapper(null, nested, remapper, metadata, applyDisconnectAdapt);
                }
            };
        }

        private String mapString(String name, String value) {
            if (descriptor == null) return value;
            if (descriptor.equals(MIXIN) && name.equals("targets")) {
                return remapper.mappings.mapClassString(value);
            }
            if (name.equals("method") && isInjectionAnnotation(descriptor)) {
                String mapped = remapper.mappings.mapMemberReference(value, metadata.targetOwner());
                return applyDisconnectAdapt ? adaptMinecraftDisconnect(mapped) : mapped;
            }
            if (descriptor.equals(AT) && name.equals("target")) {
                return remapper.mappings.mapMemberReference(value, metadata.targetOwner());
            }
            if ((descriptor.equals(ACCESSOR) || descriptor.equals(INVOKER)) && name.equals("value")) {
                return remapper.mappings.mapMemberReference(value, metadata.targetOwner());
            }
            return value;
        }

        private String adaptMinecraftDisconnect(String reference) {
            String mappedTarget = remapper.mappings.mapClass(metadata.targetOwner());
            if (MINECRAFT.equals(mappedTarget) && NEWER_DISCONNECT.equals(reference)) {
                return MC_1_21_1_DISCONNECT;
            }
            return reference;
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
                        public AnnotationVisitor visitAnnotation(String annDescriptor, boolean visible) {
                            if (annDescriptor.equals(SHADOW)) {
                                MixinMember member = new MixinMember(false, descriptor, "shadow$");
                                return shadowVisitor(member, () -> {
                                    metadata.fields.put(new MemberKey(name, descriptor), member);
                                    metadata.fieldsByName.put(name, member);
                                });
                            }
                            return null;
                        }
                    };
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitAnnotation(String annDescriptor, boolean visible) {
                            if (annDescriptor.equals(SHADOW)) {
                                MixinMember member = new MixinMember(true, descriptor, "shadow$");
                                return shadowVisitor(member, () -> {
                                    metadata.methods.put(new MemberKey(name, descriptor), member);
                                    metadata.methodsByName.put(name, member);
                                });
                            }
                            if (annDescriptor.equals(OVERWRITE)) {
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
