package net.rasanovum.roxy.loader;

//? if forge {
/*import net.minecraftforge.fml.loading.FMLEnvironment;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
*///?} else {
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
//?}

public final class RoxyMappings {
    //? if <=1.19.2 {
    /*static final String MINECRAFT_VERSION = "1.19.2";
    *///?} else if <=1.20.1 {
    /*static final String MINECRAFT_VERSION = "1.20.1";
    *///?} else if <=1.21.1 {
    static final String MINECRAFT_VERSION = "1.21.1";
    //?} else {
    /*static final String MINECRAFT_VERSION = "1.21.11";
    *///?}

    //? if forge {
    /*    private static final String INTERMEDIARY_RESOURCE = "roxy/mappings/intermediary-" + MINECRAFT_VERSION + ".tiny";
    private static final String MOJMAP_RESOURCE = "roxy/mappings/client-" + MINECRAFT_VERSION + ".txt";

    private static final String SRG_RESOURCE = "roxy/mappings/joined-" + MINECRAFT_VERSION + ".tsrg";
    private static final String HIERARCHY_RESOURCE = "roxy/mappings/hierarchy-" + MINECRAFT_VERSION + ".txt";
    private RoxyMappings runtimeMappings;
    private boolean runtimeMode;
    private Map<String, List<String>> hierarchy = Map.of();
    private Map<OwnerName, List<MemberKey>> reflectionFields = Map.of();
    private Map<OwnerName, List<MemberKey>> reflectionMethods = Map.of();
    private static volatile RoxyMappings activeRuntime;
    private static final ClassValue<java.util.concurrent.ConcurrentMap<ReflectionKey, String>> REFLECTION_NAMES = new ClassValue<>() {
        @Override protected java.util.concurrent.ConcurrentMap<ReflectionKey, String> computeValue(Class<?> type) {
            return new java.util.concurrent.ConcurrentHashMap<>();
        }
    };
    private record ReflectionKey(String name, String parameters, boolean method) {}

    private final Map<String, String> classes;
    private final Map<MemberKey, String> fields;
    private final Map<MemberKey, String> methods;
    private final Map<OwnerName, Set<String>> fieldNames;
    private final Map<OwnerName, Set<String>> methodNames;
    private final Map<String, Set<String>> globalFieldNames;
    private final Map<String, Set<String>> globalMethodNames;
    private final Map<String, Set<String>> runtimeFieldSignatures;
    private final Map<String, Set<String>> runtimeMethodSignatures;

    private RoxyMappings(
            Map<String, String> classes,
            Map<MemberKey, String> fields,
            Map<MemberKey, String> methods
    ) {
        this.classes = Map.copyOf(classes);
        this.fields = Map.copyOf(fields);
        this.methods = Map.copyOf(methods);
        this.fieldNames = indexNames(fields);
        this.methodNames = indexNames(methods);
        this.globalFieldNames = indexGlobalNames(fields);
        this.globalMethodNames = indexGlobalNames(methods);
        this.runtimeFieldSignatures = indexSignatures(fields);
        this.runtimeMethodSignatures = indexSignatures(methods);
    }

    public static RoxyMappings load() throws IOException {
        Path neoFormMappings = explicitNeoFormMapping();
        MojmapMappings mojmap = neoFormMappings == null
                ? readBundledMojmap()
                : MojmapMappings.read(neoFormMappings);
        Path intermediaryPath = findIntermediaryMapping();
        if (intermediaryPath != null) {
            try (InputStream input = Files.newInputStream(intermediaryPath)) {
                return attachRuntime(parseTiny(input, mojmap), mojmap);
            }
        }

        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        InputStream resource = loader.getResourceAsStream(INTERMEDIARY_RESOURCE);
        if (resource == null) {
            resource = RoxyMappings.class.getClassLoader().getResourceAsStream(INTERMEDIARY_RESOURCE);
        }
        if (resource == null) {
            throw new IOException("Roxy: missing Fabric intermediary mapping " + INTERMEDIARY_RESOURCE);
        }
        try (InputStream mappingResource = resource) {
            return attachRuntime(parseTiny(mappingResource, mojmap), mojmap);
        }
    }

    private static RoxyMappings attachRuntime(RoxyMappings mappings, MojmapMappings mojmap) throws IOException {
        InputStream input = RoxyMappings.class.getResourceAsStream("/" + SRG_RESOURCE);
        if (input == null) throw new IOException("Roxy: missing Forge runtime mapping " + SRG_RESOURCE);
        Map<MemberKey, String> fields = new HashMap<>();
        Map<MemberKey, String> methods = new HashMap<>();
        Map<OwnerName, String> officialFields = new HashMap<>();
        Map<MemberKey, String> officialMethods = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String owner = null;
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("tsrg2 ")) continue;
                if (!line.startsWith("\t")) {
                    String[] parts = line.split(" ");
                    owner = parts[0];
                } else if (!line.startsWith("\t\t") && owner != null) {
                    String[] parts = line.strip().split(" ");
                    if (parts.length < 2) continue;
                    if (parts[1].startsWith("(")) {
                        if (parts.length >= 3) officialMethods.put(new MemberKey(owner, parts[0], parts[1]), parts[2]);
                    } else {
                        officialFields.put(new OwnerName(owner, parts[0]), parts[1]);
                    }
                }
            }
        }
        for (Map.Entry<MemberKey, String> entry : mojmap.members.entrySet()) {
            MemberKey official = entry.getKey();
            String srg = official.descriptor().startsWith("(")
                    ? officialMethods.get(official)
                    : officialFields.get(new OwnerName(official.owner(), official.name()));
            if (srg == null) continue;
            String owner = mojmap.officialToMojmap.getOrDefault(official.owner(), official.owner());
            String desc = mapDescriptorWith(official.descriptor(), mojmap.officialToMojmap);
            MemberKey named = new MemberKey(owner, entry.getValue(), desc);
            (desc.startsWith("(") ? methods : fields).put(named, srg);
        }
        mappings.runtimeMappings = new RoxyMappings(Map.of(), fields, methods);
        mappings.runtimeMappings.runtimeMode = true;
        mappings.runtimeMappings.reflectionFields = indexReflection(fields);
        mappings.runtimeMappings.reflectionMethods = indexReflection(methods);
        mappings.runtimeMappings.hierarchy = readHierarchy();
        activeRuntime = mappings.runtimeMappings;
        return mappings;
    }

    private static Map<OwnerName, List<MemberKey>> indexReflection(Map<MemberKey, String> members) {
        Map<OwnerName, List<MemberKey>> result = new HashMap<>();
        for (MemberKey key : members.keySet()) {
            result.computeIfAbsent(new OwnerName(key.owner(), key.name()), ignored -> new ArrayList<>()).add(key);
        }
        return result;
    }

    private static Map<String, List<String>> readHierarchy() throws IOException {
        InputStream input = RoxyMappings.class.getResourceAsStream("/" + HIERARCHY_RESOURCE);
        if (input == null) throw new IOException("Roxy: missing Minecraft hierarchy " + HIERARCHY_RESOURCE);
        Map<String, List<String>> result = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\t");
                if (parts.length == 0) continue;
                List<String> parents = new ArrayList<>();
                for (int i = 1; i < parts.length; i++) if (!parts[i].isEmpty()) parents.add(parts[i]);
                result.put(parts[0], List.copyOf(parents));
            }
        }
        return Map.copyOf(result);
    }

    public byte[] remapRuntime(byte[] bytes) {
        if (!FMLEnvironment.production) return "1.19.2".equals(MINECRAFT_VERSION) ? relocateJoml(bytes) : bytes;
        RoxyMappings runtime = runtimeMappings;
        if (runtime == null) throw new IllegalStateException("Roxy: Forge runtime mappings not loaded");
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String target = mixinTarget(node.visibleAnnotations);
        if (target == null) target = mixinTarget(node.invisibleAnnotations);
        Map<String, String> shadows = new HashMap<>();
        for (MethodNode method : node.methods) {
            if (node.superName != null && isMinecraftClass(node.superName)) {
                String mapped = runtime.mapRuntimeMember(runtime.methods, node.superName, method.name, method.desc);
                if (!mapped.equals(method.name)) shadows.put("M" + method.name + method.desc, mapped);
            }
            for (String iface : node.interfaces) {
                if (!isMinecraftClass(iface)) continue;
                String mapped = runtime.mapRuntimeMember(runtime.methods, iface, method.name, method.desc);
                if (!mapped.equals(method.name)) shadows.put("M" + method.name + method.desc, mapped);
            }
        }
        if (target != null && isMinecraftClass(target)) {
            for (FieldNode field : node.fields) {
                if (hasMixinMember(field.visibleAnnotations) || hasMixinMember(field.invisibleAnnotations)) {
                    String prefix = shadowPrefix(field.visibleAnnotations, field.invisibleAnnotations, field.name);
                    String name = field.name.substring(prefix.length());
                    shadows.put("F" + field.name + field.desc, prefix + runtime.mapFieldName(target, name, field.desc));
                }
            }
            for (MethodNode method : node.methods) {
                if (hasMixinMember(method.visibleAnnotations) || hasMixinMember(method.invisibleAnnotations)) {
                    String prefix = shadowPrefix(method.visibleAnnotations, method.invisibleAnnotations, method.name);
                    String name = method.name.substring(prefix.length());
                    shadows.put("M" + method.name + method.desc, prefix + runtime.mapMethodName(target, name, method.desc));
                }
            }
        }
        if (target != null) {
            for (MethodNode method : node.methods) {
                mapAnnotations(method.visibleAnnotations, runtime, target, method.desc);
                mapAnnotations(method.invisibleAnnotations, runtime, target, method.desc);
            }
            for (FieldNode field : node.fields) {
                mapAnnotations(field.visibleAnnotations, runtime, target, null);
                mapAnnotations(field.invisibleAnnotations, runtime, target, null);
            }
        }
        patchReflection(node);
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (!(instruction instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode call)
                        || !call.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")
                        || call.bsmArgs.length == 0 || !(call.bsmArgs[0] instanceof Type signature)) continue;
                Type result = Type.getReturnType(call.desc);
                if (result.getSort() == Type.OBJECT && isMinecraftClass(result.getInternalName())) {
                    call.name = runtime.mapRuntimeMember(runtime.methods, result.getInternalName(), call.name, signature.getDescriptor());
                }
            }
        }
        String className = node.name;
        String inheritedOwner = target != null && isMinecraftClass(target) ? target : node.superName;
        Set<String> declaredFields = new HashSet<>();
        Set<String> declaredMethods = new HashSet<>();
        for (FieldNode field : node.fields) declaredFields.add("F" + field.name + field.desc);
        for (MethodNode method : node.methods) declaredMethods.add("M" + method.name + method.desc);
        ClassWriter writer = new ClassWriter(0);
        node.accept(new ClassRemapper(writer, new Remapper() {
            @Override public String mapFieldName(String owner, String name, String desc) {
                if (owner.equals(className)) {
                    String key = "F" + name + desc;
                    if (declaredFields.contains(key)) return shadows.getOrDefault(key, name);
                    if (inheritedOwner != null && isMinecraftClass(inheritedOwner)) owner = inheritedOwner;
                }
                return isMinecraftClass(owner) ? runtime.mapRuntimeMember(runtime.fields, owner, name, desc) : name;
            }
            @Override public String mapMethodName(String owner, String name, String desc) {
                if (owner.equals(className)) {
                    String key = "M" + name + desc;
                    if (declaredMethods.contains(key)) return shadows.getOrDefault(key, name);
                    if (inheritedOwner != null && isMinecraftClass(inheritedOwner)) owner = inheritedOwner;
                }
                return isMinecraftClass(owner) ? runtime.mapRuntimeMember(runtime.methods, owner, name, desc) : name;
            }
        }));
        return "1.19.2".equals(MINECRAFT_VERSION) ? relocateJoml(writer.toByteArray()) : writer.toByteArray();
    }

    private static byte[] relocateJoml(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassRemapper(writer, new Remapper() {
            @Override public String map(String name) {
                return name.startsWith("org/joml/") ? "net/rasanovum/roxyjoml/" + name.substring(9) : name;
            }
            @Override public Object mapValue(Object value) {
                if (value instanceof String text) {
                    return text.replace("org/joml/", "net/rasanovum/roxyjoml/")
                            .replace("org.joml.", "net.rasanovum.roxyjoml.");
                }
                return super.mapValue(value);
            }
        }), 0);
        return writer.toByteArray();
    }

    private static void writeShadedJoml(Path source, Path output) throws IOException {
        Files.createDirectories(output.toAbsolutePath().getParent());
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(source.toFile());
             var writer = new java.util.zip.ZipOutputStream(Files.newOutputStream(output))) {
            var entries = zip.stream().filter(entry -> !entry.isDirectory() && entry.getName().startsWith("org/joml/")
                    && entry.getName().endsWith(".class")).sorted(java.util.Comparator.comparing(java.util.zip.ZipEntry::getName)).toList();
            for (var entry : entries) {
                writer.putNextEntry(new java.util.zip.ZipEntry("net/rasanovum/roxyjoml/" + entry.getName().substring(9)));
                try (InputStream input = zip.getInputStream(entry)) { writer.write(relocateJoml(input.readAllBytes())); }
                writer.closeEntry();
            }
        }
    }

    public static byte[] patchRuntimeReflection(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.name.equals("net/rasanovum/roxy/loader/RoxyMappings")
                || node.name.startsWith("net/rasanovum/roxy/loader/RoxyMappings$")) return bytes;
        if (!patchReflection(node)) return bytes;
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 3 && args[0].equals("--shade-joml")) {
            writeShadedJoml(Paths.get(args[1]), Paths.get(args[2]));
            return;
        }
        if (args.length == 3 && args[0].equals("--hierarchy")) {
            writeHierarchy(Paths.get(args[1]), Paths.get(args[2]));
            return;
        }
        if (args.length != 1) throw new IllegalArgumentException("Expected a class output directory");
        Path directory = Paths.get(args[0]);
        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".class")).toList()) {
                byte[] original = Files.readAllBytes(path);
                byte[] patched = patchRuntimeReflection(original);
                String name = new ClassReader(patched).getClassName();
                if ("1.19.2".equals(MINECRAFT_VERSION)
                        && !name.equals("net/rasanovum/roxy/loader/RoxyMappings")
                        && !name.startsWith("net/rasanovum/roxy/loader/RoxyMappings$")
                        && !name.equals("net/rasanovum/roxy/loader/RoxyBytecodeRemapper")
                        && !name.startsWith("net/rasanovum/roxy/loader/RoxyBytecodeRemapper$")) {
                    patched = relocateJoml(patched);
                }
                if (patched != original) Files.write(path, patched);
            }
        }
    }

    private static void writeHierarchy(Path jar, Path output) throws IOException {
        Files.createDirectories(output.toAbsolutePath().getParent());
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile());
             var writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            var entries = zip.stream().filter(entry -> !entry.isDirectory() && entry.getName().endsWith(".class"))
                    .sorted(java.util.Comparator.comparing(java.util.zip.ZipEntry::getName)).toList();
            for (var entry : entries) {
                try (InputStream input = zip.getInputStream(entry)) {
                    ClassReader reader = new ClassReader(input);
                    writer.write(reader.getClassName());
                    if (reader.getSuperName() != null) { writer.write('\t'); writer.write(reader.getSuperName()); }
                    for (String iface : reader.getInterfaces()) { writer.write('\t'); writer.write(iface); }
                    writer.newLine();
                }
            }
        }
    }

    private static boolean isMinecraftClass(String owner) {
        return owner != null && (owner.startsWith("net/minecraft/")
                || owner.startsWith("com/mojang/blaze3d/") || owner.startsWith("com/mojang/math/")
                || owner.startsWith("com/mojang/realmsclient/"));
    }

    private static boolean patchReflection(ClassNode node) {
        boolean changed = false;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode call) || (call.getOpcode() != Opcodes.INVOKEVIRTUAL && call.getOpcode() != Opcodes.INVOKESTATIC)
                        || !call.owner.equals("java/lang/Class")) continue;
                boolean receiver = call.getOpcode() == Opcodes.INVOKEVIRTUAL;
                String helper = switch (call.name + call.desc) {
                    case "forName(Ljava/lang/String;)Ljava/lang/Class;",
                            "forName(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;" -> "runtimeClassForName";
                    case "getMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;" -> "runtimeGetMethod";
                    case "getDeclaredMethod(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;" -> "runtimeGetDeclaredMethod";
                    case "getField(Ljava/lang/String;)Ljava/lang/reflect/Field;" -> "runtimeGetField";
                    case "getDeclaredField(Ljava/lang/String;)Ljava/lang/reflect/Field;" -> "runtimeGetDeclaredField";
                    default -> null;
                };
                if (helper == null) continue;
                call.setOpcode(Opcodes.INVOKESTATIC);
                call.owner = "net/rasanovum/roxy/loader/RoxyMappings";
                call.name = helper;
                if (receiver) call.desc = "(Ljava/lang/Class;" + call.desc.substring(1);
                call.itf = false;
                changed = true;
            }
        }
        return changed;
    }

    public static Class<?> runtimeClassForName(String name) throws ClassNotFoundException {
        return runtimeClassForName(name, true, RoxyMappings.class.getClassLoader());
    }

    public static Class<?> runtimeClassForName(String name, boolean initialize, ClassLoader loader) throws ClassNotFoundException {
        try {
            return Class.forName(name, initialize, loader);
        } catch (ClassNotFoundException exception) {
            ClassLoader context = Thread.currentThread().getContextClassLoader();
            if (context == loader) throw exception;
            return Class.forName(name, initialize, context);
        }
    }

    public static java.lang.reflect.Method runtimeGetMethod(Class<?> type, String name, Class<?>... parameters) throws NoSuchMethodException {
        return type.getMethod(runtimeReflectName(type, name, parameters, true), parameters);
    }

    public static java.lang.reflect.Method runtimeGetDeclaredMethod(Class<?> type, String name, Class<?>... parameters) throws NoSuchMethodException {
        return type.getDeclaredMethod(runtimeReflectName(type, name, parameters, true), parameters);
    }

    public static java.lang.reflect.Field runtimeGetField(Class<?> type, String name) throws NoSuchFieldException {
        return type.getField(runtimeReflectName(type, name, null, false));
    }

    public static java.lang.reflect.Field runtimeGetDeclaredField(Class<?> type, String name) throws NoSuchFieldException {
        return type.getDeclaredField(runtimeReflectName(type, name, null, false));
    }

    private static String runtimeReflectName(Class<?> type, String name, Class<?>[] parameters, boolean method) {
        if (!FMLEnvironment.production) return name;
        RoxyMappings runtime = activeRuntime;
        if (runtime == null) {
            synchronized (RoxyMappings.class) {
                runtime = activeRuntime;
                if (runtime == null) {
                    try {
                        runtime = load().runtimeMappings;
                    } catch (IOException e) {
                        throw new IllegalStateException("Roxy: cannot load Forge reflection mappings", e);
                    }
                }
            }
        }
        StringBuilder descriptor = new StringBuilder("(");
        if (parameters != null) for (Class<?> parameter : parameters) descriptor.append(Type.getDescriptor(parameter));
        descriptor.append(')');
        ReflectionKey key = new ReflectionKey(name, descriptor.toString(), method);
        RoxyMappings resolved = runtime;
        return REFLECTION_NAMES.get(type).computeIfAbsent(key,
                ignored -> resolved.resolveReflectionName(type, name, descriptor.toString(), method));
    }

    public static boolean runtimeMethodMatches(java.lang.reflect.Method method, String name) {
        return method.getName().equals(name)
                || method.getName().equals(runtimeReflectName(method.getDeclaringClass(), name, method.getParameterTypes(), true));
    }

    private String resolveReflectionName(Class<?> type, String name, String parameterDescriptor, boolean method) {
        Set<Class<?>> visited = new HashSet<>();
        List<Class<?>> pending = new ArrayList<>();
        pending.add(type);
        for (int i = 0; i < pending.size(); i++) {
            Class<?> current = pending.get(i);
            if (!visited.add(current)) continue;
            if (current.getSuperclass() != null) pending.add(current.getSuperclass());
            for (Class<?> iface : current.getInterfaces()) pending.add(iface);
            String owner = current.getName().replace('.', '/');
            if (!isMinecraftClass(owner)) continue;
            Map<MemberKey, String> members = method ? methods : fields;
            Map<OwnerName, List<MemberKey>> index = method ? reflectionMethods : reflectionFields;
            Set<String> matches = new HashSet<>();
            for (MemberKey key : index.getOrDefault(new OwnerName(owner, name), List.of())) {
                if (!method || key.descriptor().startsWith(parameterDescriptor)) matches.add(members.get(key));
            }
            if (!matches.isEmpty()) return matches.size() == 1 ? matches.iterator().next() : name;
        }
        return name;
    }

    private String mapRuntimeMember(Map<MemberKey, String> members, String owner, String name, String desc) {
        String exact = findInheritedMember(members, owner, name, desc, new HashSet<>());
        if (exact != null) return exact;
        Map<String, Set<String>> signatures = members == fields ? runtimeFieldSignatures : runtimeMethodSignatures;
        Set<String> matches = signatures.get(name + "\0" + desc);
        return matches != null && matches.size() == 1 ? matches.iterator().next() : name;
    }

    private String findInheritedMember(Map<MemberKey, String> members, String owner, String name, String desc, Set<String> visited) {
        if (owner == null || !visited.add(owner)) return null;
        String exact = members.get(new MemberKey(owner, name, desc));
        if (exact != null) return exact;
        for (String parent : hierarchy.getOrDefault(owner, List.of())) {
            String inherited = findInheritedMember(members, parent, name, desc, visited);
            if (inherited != null) return inherited;
        }
        return null;
    }

    private static String mixinTarget(List<AnnotationNode> annotations) {
        if (annotations == null) return null;
        for (AnnotationNode annotation : annotations) {
            if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || annotation.values == null) continue;
            for (int i = 0; i < annotation.values.size(); i += 2) {
                Object key = annotation.values.get(i), value = annotation.values.get(i + 1);
                if (!(value instanceof List<?> list) || list.size() != 1) continue;
                Object item = list.get(0);
                if (key.equals("value") && item instanceof Type type) return type.getInternalName();
                if (key.equals("targets") && item instanceof String text) return text.replace('.', '/');
            }
        }
        return null;
    }

    private static boolean hasMixinMember(List<AnnotationNode> annotations) {
        if (annotations == null) return false;
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc.equals("Lorg/spongepowered/asm/mixin/Shadow;")
                    || annotation.desc.equals("Lorg/spongepowered/asm/mixin/Overwrite;")) return true;
        }
        return false;
    }

    private static String shadowPrefix(List<AnnotationNode> visible, List<AnnotationNode> invisible, String name) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(visible, invisible)) {
            if (list == null) continue;
            for (AnnotationNode annotation : list) {
                if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Shadow;")) continue;
                String prefix = "shadow$";
                if (annotation.values != null) {
                    for (int i = 0; i < annotation.values.size(); i += 2) {
                        if (annotation.values.get(i).equals("prefix")) prefix = (String) annotation.values.get(i + 1);
                    }
                }
                return name.startsWith(prefix) ? prefix : "";
            }
        }
        return "";
    }

    private static void mapAnnotations(List<AnnotationNode> annotations, RoxyMappings mappings, String owner, String methodDesc) {
        if (annotations == null) return;
        for (AnnotationNode annotation : annotations) mapAnnotation(annotation, mappings, owner, methodDesc);
    }

    private static void mapAnnotation(AnnotationNode annotation, RoxyMappings mappings, String owner, String methodDesc) {
        if (annotation.values == null) return;
        for (int i = 0; i < annotation.values.size(); i += 2) {
            String key = (String) annotation.values.get(i);
            Object value = annotation.values.get(i + 1);
            boolean accessor = key.equals("value") && annotation.desc.equals("Lorg/spongepowered/asm/mixin/gen/Accessor;");
            boolean invoker = key.equals("value") && annotation.desc.equals("Lorg/spongepowered/asm/mixin/gen/Invoker;");
            boolean selector = (key.equals("method") && annotation.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/"))
                    || (key.equals("target") && annotation.desc.equals("Lorg/spongepowered/asm/mixin/injection/At;"))
                    || accessor || invoker;
            if (selector && value instanceof String text) {
                String mapped = mappings.mapMemberReference(text, owner);
                if ((accessor || invoker) && methodDesc != null && isMinecraftClass(owner)
                        && !text.isEmpty() && text.indexOf('(') < 0 && text.indexOf(':') < 0) {
                    if (invoker) mapped = mappings.mapMethodName(owner, text, methodDesc);
                    else {
                        Type returnType = Type.getReturnType(methodDesc);
                        Type[] parameters = Type.getArgumentTypes(methodDesc);
                        String fieldDesc = returnType.getSort() != Type.VOID ? returnType.getDescriptor()
                                : parameters.length == 1 ? parameters[0].getDescriptor() : null;
                        if (fieldDesc != null) mapped = mappings.mapFieldName(owner, text, fieldDesc);
                    }
                }
                annotation.values.set(i + 1, mapped);
            }
            if (value instanceof AnnotationNode nested) mapAnnotation(nested, mappings, owner, methodDesc);
            if (value instanceof List<?> list) {
                for (int j = 0; j < list.size(); j++) {
                    Object item = list.get(j);
                    if (item instanceof AnnotationNode nested) mapAnnotation(nested, mappings, owner, methodDesc);
                    else if (selector && item instanceof String text) {
                        @SuppressWarnings("unchecked") List<Object> mutable = (List<Object>) list;
                        mutable.set(j, mappings.mapMemberReference(text, owner));
                    }
                }
            }
        }
    }

    private static MojmapMappings readBundledMojmap() throws IOException {
        InputStream input = RoxyMappings.class.getResourceAsStream("/" + MOJMAP_RESOURCE);
        if (input == null) throw new IOException("Roxy: missing bundled Forge " + MINECRAFT_VERSION + " runtime mappings");
        try (InputStream resource = input) {
            return MojmapMappings.read(resource);
        }
    }

    private static RoxyMappings parseTiny(InputStream input, MojmapMappings mojmap) throws IOException {
        Map<String, String> classes = new HashMap<>();
        Map<String, String> officialToIntermediary = new HashMap<>();
        Map<String, String> targetToIntermediary = new HashMap<>();
        Map<MemberKey, String> fields = new HashMap<>();
        Map<MemberKey, String> methods = new HashMap<>();
        List<TinyMember> members = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            String officialOwner = null;
            String intermediaryOwner = null;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\t", -1);
                if (parts.length == 0) continue;
                if ((parts[0].equals("c") || parts[0].equals("CLASS")) && parts.length >= 3) {
                    officialOwner = parts[1];
                    intermediaryOwner = parts[2];
                    String targetOwner = mojmap == null
                            ? officialOwner
                            : mojmap.officialToMojmap.getOrDefault(officialOwner, officialOwner);
                    classes.put(intermediaryOwner, targetOwner);
                    officialToIntermediary.put(officialOwner, intermediaryOwner);
                    targetToIntermediary.put(targetOwner, intermediaryOwner);
                } else if (parts.length >= 5 && parts[0].isEmpty() && (parts[1].equals("f") || parts[1].equals("m"))) {
                    if (officialOwner != null && intermediaryOwner != null) {
                        members.add(new TinyMember(
                                parts[1].equals("f"),
                                officialOwner,
                                intermediaryOwner,
                                parts[2],
                                parts[3],
                            parts[4]
                        ));
                    }
                } else if (parts.length >= 5 && (parts[0].equals("FIELD") || parts[0].equals("METHOD"))) {
                    String owner = parts[1];
                    String officialOwnerForMember = owner;
                    String intermediaryOwnerForMember = officialToIntermediary.get(owner);
                    if (intermediaryOwnerForMember == null) {
                        intermediaryOwnerForMember = targetToIntermediary.get(owner);
                    }
                    if (intermediaryOwnerForMember == null && mojmap != null) {
                        officialOwnerForMember = mojmap.mojToOfficial.getOrDefault(
                                owner.replace('/', '.'), owner
                        );
                        intermediaryOwnerForMember = officialToIntermediary.get(officialOwnerForMember);
                    }
                    if (intermediaryOwnerForMember != null || mojmap != null) {
                        members.add(new TinyMember(
                                parts[0].equals("FIELD"),
                                officialOwnerForMember,
                                intermediaryOwnerForMember == null ? owner : intermediaryOwnerForMember,
                                parts[2],
                                parts[3],
                                parts[4]
                        ));
                    }
                }
            }
        }

        for (TinyMember member : members) {
            String intermediaryDescriptor = mapDescriptorWith(member.officialDescriptor, officialToIntermediary);
            String targetName = member.officialName;
            if (mojmap != null) {
                targetName = mojmap.members.get(new MemberKey(member.officialOwner, member.officialName, member.officialDescriptor));
                if (targetName == null) {
                    targetName = member.officialName;
                }
            }

            MemberKey key = new MemberKey(member.intermediaryOwner, member.intermediaryName, intermediaryDescriptor);
            if (member.field) {
                fields.put(key, targetName);
            } else {
                methods.put(key, targetName);
            }
        }
        RoxyMappings mappings = new RoxyMappings(classes, fields, methods);
        String component = mappings.mapClass("net/minecraft/class_2561");
        if (!component.equals("net/minecraft/network/chat/Component")) {
            throw new IOException("Roxy: invalid " + MINECRAFT_VERSION + " runtime mappings: Component mapped to " + component);
        }
        return mappings;
    }

    private static Map<String, Set<String>> indexSignatures(Map<MemberKey, String> members) {
        Map<String, Set<String>> result = new HashMap<>();
        for (Map.Entry<MemberKey, String> entry : members.entrySet()) {
            MemberKey key = entry.getKey();
            result.computeIfAbsent(key.name() + "\0" + key.descriptor(), ignored -> new HashSet<>()).add(entry.getValue());
        }
        return result;
    }

    private static Map<OwnerName, Set<String>> indexNames(Map<MemberKey, String> members) {
        Map<OwnerName, Set<String>> result = new HashMap<>();
        for (MemberKey key : members.keySet()) {
            result.computeIfAbsent(new OwnerName(key.owner(), key.name()), ignored -> new HashSet<>()).add(members.get(key));
        }
        return result;
    }

    private static Map<String, Set<String>> indexGlobalNames(Map<MemberKey, String> members) {
        Map<String, Set<String>> result = new HashMap<>();
        for (MemberKey key : members.keySet()) {
            result.computeIfAbsent(key.name(), ignored -> new HashSet<>()).add(members.get(key));
        }
        return result;
    }

    private static Path findIntermediaryMapping() {
        String explicit = System.getProperty("roxy.intermediaryMapping");
        if (explicit != null && !explicit.isBlank()) {
            Path path = Paths.get(explicit);
            if (Files.isRegularFile(path)) return path;
        }

        Path home = Paths.get(System.getProperty("user.home", ""));
        Path cache = home.resolve(".gradle/caches/modules-2/files-2.1/net.fabricmc/intermediary/" + MINECRAFT_VERSION);
        if (Files.isDirectory(cache)) {
            try (Stream<Path> files = Files.walk(cache, 4)) {
                Path found = files
                        .filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".jar"))
                        .findFirst()
                        .orElse(null);
                if (found != null) {
                    Path extracted = extractTinyToTemp(found);
                    if (extracted != null) return extracted;
                }
            } catch (IOException ignored) {
            }
        }
        return null;
    }

    private static Path extractTinyToTemp(Path jar) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            java.util.zip.ZipEntry entry = zip.getEntry("mappings/mappings.tiny");
            if (entry == null) return null;
            Path extracted = Files.createTempFile("roxy-intermediary-", ".tiny");
            extracted.toFile().deleteOnExit();
            try (InputStream input = zip.getInputStream(entry)) {
                Files.copy(input, extracted, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return extracted;
        } catch (IOException ignored) {
            return null;
        }
    }

    private static Path explicitNeoFormMapping() {
        String explicit = System.getProperty("roxy.neoformMappings");
        if (explicit != null && !explicit.isBlank()) {
            Path path = Paths.get(explicit);
            if (Files.isRegularFile(path)) return path;
        }
        return null;
    }

    public String mapClass(String intermediaryName) {
        return classes.getOrDefault(intermediaryName, intermediaryName);
    }

    public String mapClassString(String name) {
        boolean dotted = name.indexOf('/') < 0;
        String internal = dotted ? name.replace('.', '/') : name;
        String mapped = mapClass(internal);
        return dotted ? mapped.replace('/', '.') : mapped;
    }

    public String mapDescriptor(String descriptor) {
        StringBuilder result = new StringBuilder(descriptor.length());
        for (int i = 0; i < descriptor.length(); i++) {
            char current = descriptor.charAt(i);
            result.append(current);
            if (current != 'L') continue;
            int end = descriptor.indexOf(';', i + 1);
            if (end < 0) break;
            result.append(mapClass(descriptor.substring(i + 1, end)));
            i = end;
            result.append(';');
        }
        return result.toString();
    }

    public String mapAccessFieldName(String owner, String name, String descriptor) {
        String mapped = mapFieldName(owner, name, descriptor);
        return runtimeMappings.mapRuntimeMember(runtimeMappings.fields, mapClass(owner), mapped, mapDescriptor(descriptor));
    }

    public String mapAccessMethodName(String owner, String name, String descriptor) {
        String mapped = mapMethodName(owner, name, descriptor);
        return runtimeMappings.mapRuntimeMember(runtimeMappings.methods, mapClass(owner), mapped, mapDescriptor(descriptor));
    }

    public String mapFieldName(String owner, String name, String descriptor) {
        if (runtimeMode) return mapRuntimeMember(fields, owner, name, descriptor);
        String mapped = fields.get(new MemberKey(owner, name, descriptor));
        return mapped == null ? uniqueGlobalName(globalFieldNames, name) : mapped;
    }

    public String mapMethodName(String owner, String name, String descriptor) {
        if (runtimeMode) return mapRuntimeMember(methods, owner, name, descriptor);
        String mapped = methods.get(new MemberKey(owner, name, descriptor));
        return mapped == null ? uniqueGlobalName(globalMethodNames, name) : mapped;
    }

    public String mapFieldNameWithoutDescriptor(String owner, String name) {
        if (runtimeMode) return mapRuntimeName(fieldNames, globalFieldNames, owner, name);
        String mapped = uniqueName(fieldNames, owner, name);
        return mapped.equals(name) ? uniqueGlobalName(globalFieldNames, name) : mapped;
    }

    public String mapMethodNameWithoutDescriptor(String owner, String name) {
        if (runtimeMode) return mapRuntimeName(methodNames, globalMethodNames, owner, name);
        String mapped = uniqueName(methodNames, owner, name);
        return mapped.equals(name) ? uniqueGlobalName(globalMethodNames, name) : mapped;
    }

    private String mapRuntimeName(Map<OwnerName, Set<String>> names, Map<String, Set<String>> global, String owner, String name) {
        Set<String> matches = findInheritedName(names, owner, name, new HashSet<>());
        if (matches != null) return matches.size() == 1 ? matches.iterator().next() : name;
        return uniqueGlobalName(global, name);
    }

    private Set<String> findInheritedName(Map<OwnerName, Set<String>> names, String owner, String name, Set<String> visited) {
        if (owner == null || !visited.add(owner)) return null;
        Set<String> exact = names.get(new OwnerName(owner, name));
        if (exact != null) return exact;
        for (String parent : hierarchy.getOrDefault(owner, List.of())) {
            Set<String> inherited = findInheritedName(names, parent, name, visited);
            if (inherited != null) return inherited;
        }
        return null;
    }

    private static String uniqueName(Map<OwnerName, Set<String>> names, String owner, String name) {
        Set<String> matches = names.get(new OwnerName(owner, name));
        if (matches == null || matches.size() != 1) return name;
        return matches.iterator().next();
    }

    private static String uniqueGlobalName(Map<String, Set<String>> names, String name) {
        Set<String> matches = names.get(name);
        if (matches == null || matches.size() != 1) return name;
        return matches.iterator().next();
    }

    public String mapInjectionReference(String reference, String defaultOwner) {
        if (reference == null || !reference.startsWith("method_") || reference.indexOf('(') >= 0
                || reference.indexOf(':') >= 0 || reference.indexOf(';') >= 0) {
            return mapMemberReference(reference, defaultOwner);
        }
        String descriptor = null;
        for (MemberKey key : methods.keySet()) {
            if (!key.owner().equals(defaultOwner) || !key.name().equals(reference)) continue;
            if (descriptor != null && !descriptor.equals(key.descriptor())) return mapMemberReference(reference, defaultOwner);
            descriptor = key.descriptor();
        }
        return mapMemberReference(descriptor == null ? reference : reference + descriptor, defaultOwner);
    }

    public String mapMemberReference(String reference, String defaultOwner) {
        if (reference == null || reference.isBlank()) return reference;

        String owner = defaultOwner;
        String member = reference;
        String prefix = "";
        int separator = reference.indexOf(';');
        if (reference.startsWith("L") && separator >= 0) {
            prefix = "L";
            owner = reference.substring(1, separator);
            member = reference.substring(separator + 1);
        } else if (separator >= 0 && (reference.indexOf('(') < 0 || separator < reference.indexOf('('))
                && (reference.indexOf(':') < 0 || separator < reference.indexOf(':'))) {
            owner = reference.substring(0, separator);
            member = reference.substring(separator + 1);
            prefix = "owner;";
        } else {
            int dot = reference.indexOf('.');
            int paren = reference.indexOf('(');
            if (dot > 0 && (paren < 0 || dot < paren)) {
                owner = reference.substring(0, dot);
                member = reference.substring(dot + 1);
                prefix = "owner.";
            }
        }

        if (runtimeMode && !isMinecraftClass(owner)) return reference;

        String descriptor = null;
        int open = member.indexOf('(');
        int colon = member.indexOf(':');
        int suffix = open >= 0 ? open : colon;
        String name = suffix >= 0 ? member.substring(0, suffix) : member;
        if (open >= 0) {
            descriptor = member.substring(open);
        } else if (colon >= 0) {
            descriptor = member.substring(colon + 1);
        }

        String mappedName;
        if (descriptor != null && open >= 0) {
            mappedName = mapMethodName(owner, name, descriptor);
            descriptor = mapDescriptor(descriptor);
        } else if (descriptor != null) {
            mappedName = mapFieldName(owner, name, descriptor);
            descriptor = mapDescriptor(descriptor);
        } else {
            mappedName = mapMethodNameWithoutDescriptor(owner, name);
            if (mappedName.equals(name)) mappedName = mapFieldNameWithoutDescriptor(owner, name);
        }

        String mappedOwner = mapClass(owner);
        String mappedMember = mappedName + (descriptor == null ? "" : (open >= 0 ? descriptor : ":" + descriptor));
        return switch (prefix) {
            case "L" -> "L" + mappedOwner + ";" + mappedMember;
            case "owner;" -> mappedOwner + ";" + mappedMember;
            case "owner." -> mappedOwner + "." + mappedMember;
            default -> mappedMember;
        };
    }

    private static String mapDescriptorWith(String descriptor, Map<String, String> classes) {
        StringBuilder result = new StringBuilder(descriptor.length());
        for (int i = 0; i < descriptor.length(); i++) {
            char current = descriptor.charAt(i);
            result.append(current);
            if (current != 'L') continue;
            int end = descriptor.indexOf(';', i + 1);
            if (end < 0) break;
            result.append(classes.getOrDefault(descriptor.substring(i + 1, end), descriptor.substring(i + 1, end)));
            i = end;
            result.append(';');
        }
        return result.toString();
    }

    private record MemberKey(String owner, String name, String descriptor) {
    }

    private record OwnerName(String owner, String name) {
    }

    private record TinyMember(
            boolean field,
            String officialOwner,
            String intermediaryOwner,
            String officialDescriptor,
            String officialName,
            String intermediaryName
    ) {
    }

    private static final class MojmapMappings {
        private final Map<String, String> officialToMojmap = new HashMap<>();
        private final Map<MemberKey, String> members = new HashMap<>();
        private final Map<String, String> mojToOfficial = new HashMap<>();

        private static MojmapMappings read(Path path) throws IOException {
            try (InputStream input = Files.newInputStream(path)) {
                return read(input);
            }
        }

        private static MojmapMappings read(InputStream input) throws IOException {
            MojmapMappings result = new MojmapMappings();
            List<String> lines;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                lines = reader.lines().toList();
            }

            for (String line : lines) {
                if (line.isBlank() || line.startsWith("#") || line.startsWith(" ") || !line.endsWith(":")) {
                    continue;
                }
                int arrow = line.indexOf(" -> ");
                if (arrow <= 0) continue;
                String moj = line.substring(0, arrow).strip();
                String official = line.substring(arrow + 4, line.length() - 1).strip().replace('.', '/');
                result.mojToOfficial.put(moj, official);
                result.officialToMojmap.put(official, moj.replace('.', '/'));
            }

            ClassEntry current = null;
            for (String line : lines) {
                if (line.isBlank() || line.startsWith("#")) continue;
                if (!line.startsWith(" ") && line.endsWith(":")) {
                    int arrow = line.indexOf(" -> ");
                    if (arrow > 0) {
                        String moj = line.substring(0, arrow).strip();
                        String official = line.substring(arrow + 4, line.length() - 1).strip().replace('.', '/');
                        current = new ClassEntry(moj, official);
                        continue;
                    }
                }
                if (current == null || !line.startsWith(" ")) continue;
                int arrow = line.lastIndexOf(" -> ");
                if (arrow < 0) continue;
                String source = line.substring(0, arrow).strip();
                String officialName = line.substring(arrow + 4).strip();
                if (officialName.isEmpty()) continue;
                if (source.matches("\\d+:\\d+:.*")) {
                    source = source.substring(source.indexOf(':', source.indexOf(':') + 1) + 1).strip();
                }
                MemberSource member = MemberSource.parse(source);
                if (member == null) continue;
                String descriptor = member.descriptor(result.mojToOfficial);
                if (descriptor != null) {
                    result.members.put(new MemberKey(current.official, officialName, descriptor), member.name);
                }
            }
            return result;
        }
    }

    private record ClassEntry(String mojmap, String official) {
    }

    private record MemberSource(boolean method, String type, String name, List<String> parameters) {
        private static MemberSource parse(String source) {
            int open = source.indexOf('(');
            if (open >= 0) {
                int close = source.lastIndexOf(')');
                int nameEnd = source.lastIndexOf(' ', open);
                if (close < open || nameEnd < 0) return null;
                String returnType = source.substring(0, nameEnd).strip();
                String name = source.substring(nameEnd + 1, open).strip();
                String arguments = source.substring(open + 1, close).strip();
                return new MemberSource(true, returnType, name, splitTypes(arguments));
            }
            int space = source.lastIndexOf(' ');
            if (space < 0) return null;
            return new MemberSource(false, source.substring(0, space).strip(), source.substring(space + 1).strip(), List.of());
        }

        private String descriptor(Map<String, String> mojToOfficial) {
            if (!method) {
                return typeDescriptor(type, mojToOfficial);
            }
            StringBuilder result = new StringBuilder("(");
            for (String parameter : parameters) result.append(typeDescriptor(parameter, mojToOfficial));
            result.append(')').append(typeDescriptor(type, mojToOfficial));
            return result.toString();
        }

        private static List<String> splitTypes(String input) {
            if (input.isBlank()) return List.of();
            List<String> result = new ArrayList<>();
            int genericDepth = 0;
            int start = 0;
            for (int i = 0; i < input.length(); i++) {
                char current = input.charAt(i);
                if (current == '<') genericDepth++;
                if (current == '>') genericDepth--;
                if (current == ',' && genericDepth == 0) {
                    result.add(input.substring(start, i).strip());
                    start = i + 1;
                }
            }
            result.add(input.substring(start).strip());
            return result;
        }

        private static String typeDescriptor(String raw, Map<String, String> mojToOfficial) {
            String type = raw.strip().replace("...", "[]");
            int arrayDepth = 0;
            while (type.endsWith("[]")) {
                arrayDepth++;
                type = type.substring(0, type.length() - 2).strip();
            }
            int generic = type.indexOf('<');
            if (generic >= 0) type = type.substring(0, generic).strip();
            String descriptor = switch (type) {
                case "byte" -> "B";
                case "char" -> "C";
                case "double" -> "D";
                case "float" -> "F";
                case "int" -> "I";
                case "long" -> "J";
                case "short" -> "S";
                case "boolean" -> "Z";
                case "void" -> "V";
                default -> "L" + mojToOfficial.getOrDefault(type, type).replace('.', '/') + ";";
            };
            return "[".repeat(arrayDepth) + descriptor;
        }
    }
    *///?} else {
        private static final String RUNTIME_MAP_RESOURCE = "roxy/mappings/runtime-" + MINECRAFT_VERSION + ".map";
    private static final String INTERMEDIARY_RESOURCE = "roxy/mappings/intermediary-" + MINECRAFT_VERSION + ".tiny";
    private static final String MOJMAP_RESOURCE = "roxy/mappings/client-" + MINECRAFT_VERSION + ".txt";
    private static final String AMBIGUOUS = "\u0000";

    private final Map<String, String> classes;
    private final Map<MemberKey, String> fields;
    private final Map<MemberKey, String> methods;
    private final Map<OwnerName, String> fieldNames;
    private final Map<OwnerName, String> methodNames;
    private final Map<String, String> globalFieldNames;
    private final Map<String, String> globalMethodNames;

    private RoxyMappings(
            Map<String, String> classes,
            Map<MemberKey, String> fields,
            Map<MemberKey, String> methods
    ) {
        this.classes = Map.copyOf(classes);
        this.fields = Map.copyOf(fields);
        this.methods = Map.copyOf(methods);
        this.fieldNames = indexNames(fields);
        this.methodNames = indexNames(methods);
        this.globalFieldNames = indexGlobalNames(fields);
        this.globalMethodNames = indexGlobalNames(methods);
    }

    public static RoxyMappings load() throws IOException {
        Path explicitNeoForm = explicitNeoFormMapping();
        Path explicitIntermediary = explicitIntermediaryMapping();
        if (explicitNeoForm == null && explicitIntermediary == null) {
            InputStream runtimeStream = openResource(RUNTIME_MAP_RESOURCE);
            if (runtimeStream != null) {
                try (InputStream stream = runtimeStream) {
                    return parseRuntimeMap(stream);
                }
            }
        }

        MojmapMappings mojmap = explicitNeoForm != null
                ? MojmapMappings.read(explicitNeoForm)
                : readBundledOrCachedMojmap();
        if (explicitIntermediary != null) {
            try (InputStream input = Files.newInputStream(explicitIntermediary)) {
                return parseTiny(input, mojmap);
            }
        }

        InputStream resource = openResource(INTERMEDIARY_RESOURCE);
        if (resource != null) {
            try (InputStream mappingResource = resource) {
                return parseTiny(mappingResource, mojmap);
            }
        }

        Path cachedIntermediaryJar = findCachedIntermediaryJar();
        if (cachedIntermediaryJar != null) {
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(cachedIntermediaryJar.toFile())) {
                java.util.zip.ZipEntry entry = zip.getEntry("mappings/mappings.tiny");
                if (entry != null) {
                    try (InputStream input = zip.getInputStream(entry)) {
                        return parseTiny(input, mojmap);
                    }
                }
            }
        }

        throw new IOException("Roxy: missing Fabric intermediary mapping " + INTERMEDIARY_RESOURCE);
    }

    private static InputStream openResource(String resourcePath) {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        InputStream resource = loader == null ? null : loader.getResourceAsStream(resourcePath);
        if (resource == null) {
            resource = RoxyMappings.class.getClassLoader().getResourceAsStream(resourcePath);
        }
        return resource;
    }

    private static RoxyMappings parseRuntimeMap(InputStream input) throws IOException {
        Map<String, String> classes = new HashMap<>(16384);
        Map<MemberKey, String> fields = new HashMap<>(65536);
        Map<MemberKey, String> methods = new HashMap<>(131072);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                String[] parts = line.split("\t", -1);
                if (parts[0].equals("C") && parts.length >= 3) {
                    classes.put(parts[1], parts[2]);
                } else if (parts[0].equals("F") && parts.length >= 5) {
                    fields.put(new MemberKey(parts[1], parts[2], parts[3]), parts[4]);
                } else if (parts[0].equals("M") && parts.length >= 5) {
                    methods.put(new MemberKey(parts[1], parts[2], parts[3]), parts[4]);
                }
            }
        }
        RoxyMappings mappings = new RoxyMappings(classes, fields, methods);
        String component = mappings.mapClass("net/minecraft/class_2561");
        if (!component.equals("net/minecraft/network/chat/Component")) {
            throw new IOException("Roxy: invalid " + MINECRAFT_VERSION + " runtime mappings: Component mapped to " + component);
        }
        return mappings;
    }

    private static Path explicitIntermediaryMapping() {
        String explicit = System.getProperty("roxy.intermediaryMapping");
        if (explicit != null && !explicit.isBlank()) {
            Path path = Paths.get(explicit);
            if (Files.isRegularFile(path)) return path;
        }
        return null;
    }

    private static MojmapMappings readBundledOrCachedMojmap() throws IOException {
        InputStream input = RoxyMappings.class.getResourceAsStream("/" + MOJMAP_RESOURCE);
        if (input != null) {
            try (InputStream resource = input) {
                return MojmapMappings.read(resource);
            }
        }
        Path cached = findCachedNeoFormMapping();
        if (cached != null) {
            return MojmapMappings.read(cached);
        }
        throw new IOException("Roxy: missing bundled NeoForge " + MINECRAFT_VERSION + " runtime mappings");
    }

    private static RoxyMappings parseTiny(InputStream input, MojmapMappings mojmap) throws IOException {
        Map<String, String> classes = new HashMap<>();
        Map<String, String> officialToIntermediary = new HashMap<>();
        Map<String, String> targetToIntermediary = new HashMap<>();
        Map<MemberKey, String> fields = new HashMap<>();
        Map<MemberKey, String> methods = new HashMap<>();
        List<TinyMember> members = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            String officialOwner = null;
            String intermediaryOwner = null;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\t", -1);
                if (parts.length == 0) continue;
                if ((parts[0].equals("c") || parts[0].equals("CLASS")) && parts.length >= 3) {
                    officialOwner = parts[1];
                    intermediaryOwner = parts[2];
                    String targetOwner = mojmap == null
                            ? officialOwner
                            : mojmap.officialToMojmap.getOrDefault(officialOwner, officialOwner);
                    classes.put(intermediaryOwner, targetOwner);
                    officialToIntermediary.put(officialOwner, intermediaryOwner);
                    targetToIntermediary.put(targetOwner, intermediaryOwner);
                } else if (parts.length >= 5 && parts[0].isEmpty() && (parts[1].equals("f") || parts[1].equals("m"))) {
                    if (officialOwner != null && intermediaryOwner != null) {
                        members.add(new TinyMember(
                                parts[1].equals("f"),
                                officialOwner,
                                intermediaryOwner,
                                parts[2],
                                parts[3],
                                parts[4]
                        ));
                    }
                } else if (parts.length >= 5 && (parts[0].equals("FIELD") || parts[0].equals("METHOD"))) {
                    String owner = parts[1];
                    String officialOwnerForMember = owner;
                    String intermediaryOwnerForMember = officialToIntermediary.get(owner);
                    if (intermediaryOwnerForMember == null) {
                        intermediaryOwnerForMember = targetToIntermediary.get(owner);
                    }
                    if (intermediaryOwnerForMember == null && mojmap != null) {
                        officialOwnerForMember = mojmap.mojToOfficial.getOrDefault(
                                owner.replace('/', '.'), owner
                        );
                        intermediaryOwnerForMember = officialToIntermediary.get(officialOwnerForMember);
                    }
                    if (intermediaryOwnerForMember != null || mojmap != null) {
                        members.add(new TinyMember(
                                parts[0].equals("FIELD"),
                                officialOwnerForMember,
                                intermediaryOwnerForMember == null ? owner : intermediaryOwnerForMember,
                                parts[2],
                                parts[3],
                                parts[4]
                        ));
                    }
                }
            }
        }

        for (TinyMember member : members) {
            String intermediaryDescriptor = mapDescriptorWith(member.officialDescriptor, officialToIntermediary);
            String targetName = member.officialName;
            if (mojmap != null) {
                targetName = mojmap.members.get(new MemberKey(member.officialOwner, member.officialName, member.officialDescriptor));
                if (targetName == null) {
                    targetName = member.officialName;
                }
            }

            MemberKey key = new MemberKey(member.intermediaryOwner, member.intermediaryName, intermediaryDescriptor);
            if (member.field) {
                fields.put(key, targetName);
            } else {
                methods.put(key, targetName);
            }
        }
        RoxyMappings mappings = new RoxyMappings(classes, fields, methods);
        String component = mappings.mapClass("net/minecraft/class_2561");
        if (!component.equals("net/minecraft/network/chat/Component")) {
            throw new IOException("Roxy: invalid " + MINECRAFT_VERSION + " runtime mappings: Component mapped to " + component);
        }
        return mappings;
    }

    private static Map<OwnerName, String> indexNames(Map<MemberKey, String> members) {
        Map<OwnerName, String> result = new HashMap<>(members.size());
        for (Map.Entry<MemberKey, String> entry : members.entrySet()) {
            MemberKey key = entry.getKey();
            OwnerName ownerName = new OwnerName(key.owner(), key.name());
            String value = entry.getValue();
            String existing = result.putIfAbsent(ownerName, value);
            if (existing != null && !existing.equals(value)) {
                result.put(ownerName, AMBIGUOUS);
            }
        }
        return result;
    }

    private static Map<String, String> indexGlobalNames(Map<MemberKey, String> members) {
        Map<String, String> result = new HashMap<>(members.size());
        for (Map.Entry<MemberKey, String> entry : members.entrySet()) {
            String name = entry.getKey().name();
            String value = entry.getValue();
            String existing = result.putIfAbsent(name, value);
            if (existing != null && !existing.equals(value)) {
                result.put(name, AMBIGUOUS);
            }
        }
        return result;
    }

    private static Path findCachedIntermediaryJar() {
        Path home = Paths.get(System.getProperty("user.home", ""));
        Path cache = home.resolve(".gradle/caches/modules-2/files-2.1/net.fabricmc/intermediary/" + MINECRAFT_VERSION);
        if (Files.isDirectory(cache)) {
            try (Stream<Path> files = Files.walk(cache, 4)) {
                return files
                        .filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".jar"))
                        .findFirst()
                        .orElse(null);
            } catch (IOException ignored) {
            }
        }
        return null;
    }

    private static Path explicitNeoFormMapping() {
        String explicit = System.getProperty("roxy.neoformMappings");
        if (explicit != null && !explicit.isBlank()) {
            Path path = Paths.get(explicit);
            if (Files.isRegularFile(path)) return path;
        }
        return null;
    }

    private static Path findCachedNeoFormMapping() {
        Path path = Paths.get(System.getProperty("user.home", ""), ".gradle/caches/neoformruntime/artifacts/minecraft_" + MINECRAFT_VERSION + "_client_mappings.txt");
        return Files.isRegularFile(path) ? path : null;
    }

    public String mapClass(String intermediaryName) {
        return classes.getOrDefault(intermediaryName, intermediaryName);
    }

    public String mapClassString(String name) {
        boolean dotted = name.indexOf('/') < 0;
        String internal = dotted ? name.replace('.', '/') : name;
        String mapped = mapClass(internal);
        return dotted ? mapped.replace('/', '.') : mapped;
    }

    public String mapDescriptor(String descriptor) {
        StringBuilder result = new StringBuilder(descriptor.length());
        for (int i = 0; i < descriptor.length(); i++) {
            char current = descriptor.charAt(i);
            result.append(current);
            if (current != 'L') continue;
            int end = descriptor.indexOf(';', i + 1);
            if (end < 0) break;
            result.append(mapClass(descriptor.substring(i + 1, end)));
            i = end;
            result.append(';');
        }
        return result.toString();
    }

    public String mapFieldName(String owner, String name, String descriptor) {
        String mapped = fields.get(new MemberKey(owner, name, descriptor));
        return mapped == null ? uniqueGlobalName(globalFieldNames, name) : mapped;
    }

    public String mapMethodName(String owner, String name, String descriptor) {
        String mapped = methods.get(new MemberKey(owner, name, descriptor));
        return mapped == null ? uniqueGlobalName(globalMethodNames, name) : mapped;
    }

    public String mapFieldNameWithoutDescriptor(String owner, String name) {
        String mapped = uniqueName(fieldNames, owner, name);
        return mapped.equals(name) ? uniqueGlobalName(globalFieldNames, name) : mapped;
    }

    public String mapMethodNameWithoutDescriptor(String owner, String name) {
        String mapped = uniqueName(methodNames, owner, name);
        return mapped.equals(name) ? uniqueGlobalName(globalMethodNames, name) : mapped;
    }

    private static String uniqueName(Map<OwnerName, String> names, String owner, String name) {
        String match = names.get(new OwnerName(owner, name));
        return match == null || match == AMBIGUOUS ? name : match;
    }

    private static String uniqueGlobalName(Map<String, String> names, String name) {
        if (!isIntermediaryMemberName(name)) return name;
        String match = names.get(name);
        return match == null || match == AMBIGUOUS ? name : match;
    }

    private static boolean isIntermediaryMemberName(String name) {
        return name.startsWith("field_") || name.startsWith("method_") || name.startsWith("comp_");
    }

    public String mapMemberReference(String reference, String defaultOwner) {
        if (reference == null || reference.isBlank()) return reference;

        int openParen = reference.indexOf('(');
        int colonIdx = reference.indexOf(':');
        int memberBoundary = reference.length();
        if (openParen >= 0 && openParen < memberBoundary) memberBoundary = openParen;
        if (colonIdx >= 0 && colonIdx < memberBoundary) memberBoundary = colonIdx;

        String owner = defaultOwner;
        String member = reference;
        String prefix = "";
        boolean dottedOwner = false;
        int separator = reference.indexOf(';');
        if (separator >= 0 && separator < memberBoundary) {
            if (reference.startsWith("L")) {
                prefix = "L";
                owner = reference.substring(1, separator);
            } else {
                prefix = "owner;";
                owner = reference.substring(0, separator);
            }
            member = reference.substring(separator + 1);
        } else {
            int dot = memberBoundary > 0 ? reference.lastIndexOf('.', memberBoundary - 1) : -1;
            if (dot > 0) {
                String rawOwner = reference.substring(0, dot);
                dottedOwner = rawOwner.indexOf('.') >= 0;
                owner = dottedOwner ? rawOwner.replace('.', '/') : rawOwner;
                member = reference.substring(dot + 1);
                prefix = "owner.";
            }
        }

        String descriptor = null;
        int open = member.indexOf('(');
        int colon = member.indexOf(':');
        int suffix = open >= 0 ? open : colon;
        String name = suffix >= 0 ? member.substring(0, suffix) : member;
        if (open >= 0) {
            descriptor = member.substring(open);
        } else if (colon >= 0) {
            descriptor = member.substring(colon + 1);
        }

        String mappedName;
        if (descriptor != null && open >= 0) {
            mappedName = mapMethodName(owner, name, descriptor);
            descriptor = mapDescriptor(descriptor);
        } else if (descriptor != null) {
            mappedName = mapFieldName(owner, name, descriptor);
            descriptor = mapDescriptor(descriptor);
        } else {
            mappedName = mapMethodNameWithoutDescriptor(owner, name);
            if (mappedName.equals(name)) mappedName = mapFieldNameWithoutDescriptor(owner, name);
        }

        String mappedOwner = owner == null ? null : mapClass(owner);
        String mappedMember = mappedName + (descriptor == null ? "" : (open >= 0 ? descriptor : ":" + descriptor));
        return switch (prefix) {
            case "L" -> "L" + mappedOwner + ";" + mappedMember;
            case "owner;" -> mappedOwner + ";" + mappedMember;
            case "owner." -> (dottedOwner ? mappedOwner.replace('/', '.') : mappedOwner) + "." + mappedMember;
            default -> mappedMember;
        };
    }

    private static String mapDescriptorWith(String descriptor, Map<String, String> classes) {
        StringBuilder result = new StringBuilder(descriptor.length());
        for (int i = 0; i < descriptor.length(); i++) {
            char current = descriptor.charAt(i);
            result.append(current);
            if (current != 'L') continue;
            int end = descriptor.indexOf(';', i + 1);
            if (end < 0) break;
            result.append(classes.getOrDefault(descriptor.substring(i + 1, end), descriptor.substring(i + 1, end)));
            i = end;
            result.append(';');
        }
        return result.toString();
    }

    private record MemberKey(String owner, String name, String descriptor) {
    }

    private record OwnerName(String owner, String name) {
    }

    private record TinyMember(
            boolean field,
            String officialOwner,
            String intermediaryOwner,
            String officialDescriptor,
            String officialName,
            String intermediaryName
    ) {
    }

    private static final class MojmapMappings {
        private final Map<String, String> officialToMojmap = new HashMap<>();
        private final Map<MemberKey, String> members = new HashMap<>();
        private final Map<String, String> mojToOfficial = new HashMap<>();

        private static MojmapMappings read(Path path) throws IOException {
            try (InputStream input = Files.newInputStream(path)) {
                return read(input);
            }
        }

        private static MojmapMappings read(InputStream input) throws IOException {
            MojmapMappings result = new MojmapMappings();
            List<String> lines;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                lines = reader.lines().toList();
            }

            for (String line : lines) {
                if (line.isBlank() || line.startsWith("#") || line.startsWith(" ") || !line.endsWith(":")) {
                    continue;
                }
                int arrow = line.indexOf(" -> ");
                if (arrow <= 0) continue;
                String moj = line.substring(0, arrow).strip();
                String official = line.substring(arrow + 4, line.length() - 1).strip().replace('.', '/');
                result.mojToOfficial.put(moj, official);
                result.officialToMojmap.put(official, moj.replace('.', '/'));
            }

            ClassEntry current = null;
            for (String line : lines) {
                if (line.isBlank() || line.startsWith("#")) continue;
                if (!line.startsWith(" ") && line.endsWith(":")) {
                    int arrow = line.indexOf(" -> ");
                    if (arrow > 0) {
                        String moj = line.substring(0, arrow).strip();
                        String official = line.substring(arrow + 4, line.length() - 1).strip().replace('.', '/');
                        current = new ClassEntry(moj, official);
                        continue;
                    }
                }
                if (current == null || !line.startsWith(" ")) continue;
                int arrow = line.lastIndexOf(" -> ");
                if (arrow < 0) continue;
                String source = line.substring(0, arrow).strip();
                String officialName = line.substring(arrow + 4).strip();
                if (officialName.isEmpty()) continue;
                source = stripLineRange(source);
                MemberSource member = MemberSource.parse(source);
                if (member == null) continue;
                String descriptor = member.descriptor(result.mojToOfficial);
                if (descriptor != null) {
                    result.members.put(new MemberKey(current.official, officialName, descriptor), member.name);
                }
            }
            return result;
        }

        private static String stripLineRange(String source) {
            int firstColon = source.indexOf(':');
            if (firstColon <= 0) return source;
            for (int i = 0; i < firstColon; i++) {
                char c = source.charAt(i);
                if (c < '0' || c > '9') return source;
            }
            int secondColon = source.indexOf(':', firstColon + 1);
            if (secondColon <= firstColon + 1) return source;
            for (int i = firstColon + 1; i < secondColon; i++) {
                char c = source.charAt(i);
                if (c < '0' || c > '9') return source;
            }
            return source.substring(secondColon + 1).strip();
        }
    }

    private record ClassEntry(String mojmap, String official) {
    }

    private record MemberSource(boolean method, String type, String name, List<String> parameters) {
        private static MemberSource parse(String source) {
            int open = source.indexOf('(');
            if (open >= 0) {
                int close = source.lastIndexOf(')');
                int nameEnd = source.lastIndexOf(' ', open);
                if (close < open || nameEnd < 0) return null;
                String returnType = source.substring(0, nameEnd).strip();
                String name = source.substring(nameEnd + 1, open).strip();
                String arguments = source.substring(open + 1, close).strip();
                return new MemberSource(true, returnType, name, splitTypes(arguments));
            }
            int space = source.lastIndexOf(' ');
            if (space < 0) return null;
            return new MemberSource(false, source.substring(0, space).strip(), source.substring(space + 1).strip(), List.of());
        }

        private String descriptor(Map<String, String> mojToOfficial) {
            if (!method) {
                return typeDescriptor(type, mojToOfficial);
            }
            StringBuilder result = new StringBuilder("(");
            for (String parameter : parameters) result.append(typeDescriptor(parameter, mojToOfficial));
            result.append(')').append(typeDescriptor(type, mojToOfficial));
            return result.toString();
        }

        private static List<String> splitTypes(String input) {
            if (input.isBlank()) return List.of();
            List<String> result = new ArrayList<>();
            int genericDepth = 0;
            int start = 0;
            for (int i = 0; i < input.length(); i++) {
                char current = input.charAt(i);
                if (current == '<') genericDepth++;
                if (current == '>') genericDepth--;
                if (current == ',' && genericDepth == 0) {
                    result.add(input.substring(start, i).strip());
                    start = i + 1;
                }
            }
            result.add(input.substring(start).strip());
            return result;
        }

        private static String typeDescriptor(String raw, Map<String, String> mojToOfficial) {
            String type = raw.strip().replace("...", "[]");
            int arrayDepth = 0;
            while (type.endsWith("[]")) {
                arrayDepth++;
                type = type.substring(0, type.length() - 2).strip();
            }
            int generic = type.indexOf('<');
            if (generic >= 0) type = type.substring(0, generic).strip();
            String descriptor = switch (type) {
                case "byte" -> "B";
                case "char" -> "C";
                case "double" -> "D";
                case "float" -> "F";
                case "int" -> "I";
                case "long" -> "J";
                case "short" -> "S";
                case "boolean" -> "Z";
                case "void" -> "V";
                default -> "L" + mojToOfficial.getOrDefault(type, type).replace('.', '/') + ";";
            };
            return "[".repeat(arrayDepth) + descriptor;
        }
    }
    //?}
}
