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

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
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

    public static final String PIPELINE_VERSION = "phase4-1211-full-3";

    private static final ThreadLocal<RoxyBytecodePipeline> ACTIVE_PIPELINE = new ThreadLocal<>();

    private static final String FABRIC_LOADER = "net/fabricmc/loader/api/FabricLoader";
    private static final String CONTAINER_ACCESS = "net/rasanovum/roxy/fabric/RoxyVoxyContainerAccess";
    private static final String VOXY_COMMON = "me/cortex/voxy/commonImpl/VoxyCommon";
    private static final String VOXY_SERIALIZATION = "me/cortex/voxy/common/config/Serialization";
    private static final String VOXY_DEFAULT_BIOME_PROVIDER = "me/cortex/voxy/commonImpl/importers/WorldImporter$1";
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
    private final Map<ClassResource, ClassHeader> classHeaders = new ConcurrentHashMap<>();
    private final Map<String, String> classAliases;
    private final Map<String, List<UnaryOperator<byte[]>>> classPatches;
    private final List<UnaryOperator<byte[]>> globalMojmapPatches;
    private final List<UnaryOperator<byte[]>> postClassMojmapPatches;

    private RoxyBytecodePipeline(
            RoxyTargetProfile profile,
            RoxyMappings mappings,
            Map<String, String> classAliases,
            Map<String, List<UnaryOperator<byte[]>>> classPatches,
            List<UnaryOperator<byte[]>> globalMojmapPatches,
            List<UnaryOperator<byte[]>> postClassMojmapPatches
    ) {
        this.profile = profile;
        this.toMojmap = mappings.toMojmap();
        this.toIntermediary = mappings.toIntermediary();
        this.classAliases = Map.copyOf(classAliases);
        this.classPatches = copyPatchMap(classPatches);
        this.globalMojmapPatches = List.copyOf(globalMojmapPatches);
        this.postClassMojmapPatches = List.copyOf(postClassMojmapPatches);
    }

    public static Builder builder(RoxyTargetProfile profile, RoxyMappings mappings) {
        return new Builder(profile, mappings);
    }

    public byte[] transform(byte[] input) {
        RoxyBytecodePipeline previous = ACTIVE_PIPELINE.get();
        ACTIVE_PIPELINE.set(this);
        try {
            return transformClass(input);
        } finally {
            if (previous == null) {
                ACTIVE_PIPELINE.remove();
            } else {
                ACTIVE_PIPELINE.set(previous);
            }
        }
    }

    private byte[] transformClass(byte[] input) {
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
        if (mojmapClassName.equals(VOXY_DEFAULT_BIOME_PROVIDER)) {
            patched = patchDefaultBiomeProviderPack(patched);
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
        for (UnaryOperator<byte[]> postPatch : postClassMojmapPatches) {
            patched = postPatch.apply(patched);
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
        Map<MemberKey, String> overrides = applyDisconnectAdapt ? Map.of() : mapOverrides(reader, mappings);
        RoxyRemapper remapper = new RoxyRemapper(mappings, aliases, sourceClass, metadata, overrides);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new RoxyClassRemapper(writer, remapper, metadata, applyDisconnectAdapt), 0);
        return writer.toByteArray();
    }

    private static Map<MemberKey, String> mapOverrides(ClassReader reader, RoxyMappings mappings) {
        String superName = reader.getSuperName();
        String[] interfaces = reader.getInterfaces();
        Map<MemberKey, String> overrides = new HashMap<>();
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if ((access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) != 0
                        && (access & Opcodes.ACC_STATIC) == 0 && !name.startsWith("<")) {
                    String mapped = mappings.mapInheritedMethodName(superName, interfaces, name, descriptor);
                    if (mapped != null) overrides.put(new MemberKey(name, descriptor), mapped);
                }
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return overrides;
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

    private static byte[] patchDefaultBiomeProviderPack(byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);

        String packedData = "net/minecraft/world/level/chunk/PalettedContainerRO$PackedData";
        String oldDescriptor = "(Lnet/minecraft/class_6563;)L" + packedData + ";";
        String descriptor = "(Lnet/minecraft/core/IdMap;Lnet/minecraft/world/level/chunk/PalettedContainer$Strategy;)L"
                + packedData + ";";
        if (!node.methods.removeIf(method -> method.name.equals("pack") && method.desc.equals(oldDescriptor))) {
            return input;
        }
        if (node.methods.stream().noneMatch(method -> method.name.equals("pack") && method.desc.equals(descriptor))) {
            MethodNode pack = new MethodNode(Opcodes.ACC_PUBLIC, "pack", descriptor, null, null);
            pack.visitCode();
            pack.visitTypeInsn(Opcodes.NEW, packedData);
            pack.visitInsn(Opcodes.DUP);
            pack.visitVarInsn(Opcodes.ALOAD, 0);
            pack.visitFieldInsn(Opcodes.GETFIELD, node.name, "val$defaultBiome", "Lnet/minecraft/core/Holder$Reference;");
            pack.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/List", "of", "(Ljava/lang/Object;)Ljava/util/List;", true);
            pack.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Optional", "empty", "()Ljava/util/Optional;", false);
            pack.visitMethodInsn(Opcodes.INVOKESPECIAL, packedData, "<init>", "(Ljava/util/List;Ljava/util/Optional;)V", false);
            pack.visitInsn(Opcodes.ARETURN);
            pack.visitMaxs(4, 3);
            pack.visitEnd();
            node.methods.add(pack);
        }

        ClassWriter writer = new ClassWriter(reader, 0);
        node.accept(writer);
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
        private final List<UnaryOperator<byte[]>> postClassMojmapPatches = new ArrayList<>();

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

        public Builder addPostClassMojmapPatch(UnaryOperator<byte[]> patch) {
            postClassMojmapPatches.add(patch);
            return this;
        }

        public RoxyBytecodePipeline build() {
            return new RoxyBytecodePipeline(profile, mappings, classAliases, classPatches, globalMojmapPatches, postClassMojmapPatches);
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
        private final Map<MemberKey, String> overrides;

        private RoxyRemapper(
                RoxyMappings mappings,
                Map<String, String> aliases,
                String mixinClass,
                MixinMetadata metadata,
                Map<MemberKey, String> overrides
        ) {
            this.mappings = mappings;
            this.aliases = aliases;
            this.mixinClass = mixinClass;
            this.metadata = metadata;
            this.overrides = overrides;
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
                String override = overrides.get(new MemberKey(name, descriptor));
                if (override != null) return override;
            }
            return mappings.mapMethodName(owner, name, descriptor);
        }
    }

    static final class RoxyClassWriter extends ClassWriter {
        private static final String OBJECT = "java/lang/Object";

        private final RoxyBytecodePipeline pipeline = ACTIVE_PIPELINE.get();
        private final ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
        private final ClassLoader ownClassLoader = RoxyBytecodePipeline.class.getClassLoader();
        private final ClassLoader systemClassLoader = ClassLoader.getSystemClassLoader();
        private final Map<ClassResource, ClassHeader> classHeaders;
        private final String currentClass;
        private final ClassHeader currentHeader;
        private final Set<String> missingCache = new HashSet<>();

        private RoxyClassWriter(ClassReader reader, int flags) {
            super(reader, flags);
            classHeaders = pipeline == null ? new ConcurrentHashMap<>() : pipeline.classHeaders;
            currentClass = reader.getClassName();
            currentHeader = new ClassHeader(reader.getAccess(), reader.getSuperName(), List.of(reader.getInterfaces()));
        }

        @Override
        protected String getCommonSuperClass(String type1, String type2) {
            if (type1.equals(type2)) return type1;
            if (OBJECT.equals(type1) || OBJECT.equals(type2)) return OBJECT;
            if (isAssignableFrom(type1, type2)) return type1;
            if (isAssignableFrom(type2, type1)) return type2;

            ClassHeader first = findHeader(type1);
            ClassHeader second = findHeader(type2);
            if (first == null || second == null || first.isInterface() || second.isInterface()) return OBJECT;

            Set<String> visited = new HashSet<>();
            visited.add(type1);
            for (String parent = first.superName(); parent != null && visited.add(parent); ) {
                if (isAssignableFrom(parent, type2)) return parent;
                ClassHeader header = findHeader(parent);
                parent = header == null ? null : header.superName();
            }
            return OBJECT;
        }

        private boolean isAssignableFrom(String target, String source) {
            if (OBJECT.equals(target)) return true;
            Set<String> visited = new HashSet<>();
            Deque<String> pending = new ArrayDeque<>();
            pending.add(source);
            while (!pending.isEmpty()) {
                String type = pending.removeFirst();
                if (!visited.add(type)) continue;
                if (target.equals(type)) return true;
                ClassHeader header = findHeader(type);
                if (header != null) {
                    if (header.superName() != null) pending.addLast(header.superName());
                    pending.addAll(header.interfaces());
                } else if (pipeline != null) {
                    List<String> parents = pipeline.toIntermediary.directParents(type);
                    if (parents != null) pending.addAll(parents);
                }
            }
            return false;
        }

        private ClassHeader findHeader(String internalName) {
            if (currentClass.equals(internalName)) return currentHeader;
            if (missingCache.contains(internalName)) return null;
            ClassResource key = new ClassResource(contextClassLoader, internalName);
            ClassHeader header = classHeaders.computeIfAbsent(key, resource -> readHeader(resource.internalName()));
            if (header == null) missingCache.add(internalName);
            return header;
        }

        private ClassHeader readHeader(String internalName) {
            ClassHeader header = readResource(internalName);
            if (header != null || pipeline == null) return header;
            String intermediary = pipeline.toIntermediary.mapClass(internalName);
            if (intermediary.equals(internalName)) return null;

            header = readResource(intermediary);
            if (header == null) return null;
            return new ClassHeader(
                    header.access(),
                    pipeline.toMojmap.mapClass(header.superName()),
                    header.interfaces().stream().map(pipeline.toMojmap::mapClass).toList()
            );
        }

        private ClassHeader readResource(String internalName) {
            String resource = internalName + ".class";
            try (InputStream stream = openClassResource(resource)) {
                if (stream == null) return null;
                ClassHeader[] header = new ClassHeader[1];
                new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                        header[0] = new ClassHeader(access, superName, List.of(interfaces));
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                return header[0];
            } catch (IOException | IllegalArgumentException | SecurityException ignored) {
                return null;
            }
        }

        private InputStream openClassResource(String resource) {
            if (contextClassLoader != null) {
                InputStream stream = contextClassLoader.getResourceAsStream(resource);
                if (stream != null) return stream;
            }
            if (ownClassLoader != null && ownClassLoader != contextClassLoader) {
                InputStream stream = ownClassLoader.getResourceAsStream(resource);
                if (stream != null) return stream;
            }
            if (systemClassLoader != null && systemClassLoader != contextClassLoader && systemClassLoader != ownClassLoader) {
                InputStream stream = systemClassLoader.getResourceAsStream(resource);
                if (stream != null) return stream;
            }
            return Object.class.getResourceAsStream("/" + resource);
        }
    }

    private record ClassResource(ClassLoader loader, String internalName) {
    }

    private record ClassHeader(int access, String superName, List<String> interfaces) {
        private boolean isInterface() {
            return (access & Opcodes.ACC_INTERFACE) != 0;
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
                String mapped = remapper.mappings.mapMemberReference(value, metadata.targetOwner(), true);
                return applyDisconnectAdapt ? adaptMinecraftDisconnect(mapped) : mapped;
            }
            if (descriptor.equals(AT) && name.equals("target")) {
                return remapper.mappings.mapMemberReference(value, metadata.targetOwner(), true);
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
