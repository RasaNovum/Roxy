package net.rasanovum.roxy.core;

import java.nio.file.Path;
import java.util.function.Predicate;

public final class RoxyPlatform {
    private static volatile Path configDirectory;
    private static volatile Predicate<String> modLoadedChecker = id -> false;
    private static volatile RoxyMappings mappings;
    private static volatile boolean intermediaryRuntime;

    private RoxyPlatform() {
    }

    public static void configure(
            Path configDir,
            Predicate<String> modLoaded,
            RoxyMappings runtimeMappings,
            boolean outputsIntermediary
    ) {
        configDirectory = configDir;
        modLoadedChecker = modLoaded == null ? id -> false : modLoaded;
        mappings = runtimeMappings;
        intermediaryRuntime = outputsIntermediary;
    }

    public static Path configDir() {
        return configDirectory;
    }

    public static boolean isModLoaded(String modId) {
        if (modId == null || modId.isEmpty()) return false;
        return modLoadedChecker.test(modId);
    }

    public static RoxyMappings mappings() {
        return mappings;
    }

    public static boolean isIntermediaryRuntime() {
        return intermediaryRuntime;
    }

    public static String resolveRuntimeClassName(String mojmapBinaryName) {
        if (!intermediaryRuntime || mojmapBinaryName == null) return mojmapBinaryName;
        RoxyMappings current = mappings;
        if (current == null) return mojmapBinaryName;
        String internal = mojmapBinaryName.replace('.', '/');
        String mapped = current.toIntermediary().mapClass(internal);
        return mapped.replace('/', '.');
    }

    public static String resolveRuntimeFieldName(Class<?> owner, String mojmapFieldName) {
        if (!intermediaryRuntime || owner == null || mojmapFieldName == null) return mojmapFieldName;
        RoxyMappings current = mappings;
        if (current == null) return mojmapFieldName;
        String intermediaryOwner = owner.getName().replace('.', '/');
        String mojmapOwner = current.toMojmap().mapClass(intermediaryOwner);
        return current.toIntermediary().mapFieldNameWithoutDescriptor(mojmapOwner, mojmapFieldName);
    }

    public static String resolveRuntimeMethodName(Class<?> owner, String mojmapMethodName, Class<?>... parameterTypes) {
        if (!intermediaryRuntime || owner == null || mojmapMethodName == null) return mojmapMethodName;
        RoxyMappings current = mappings;
        if (current == null) return mojmapMethodName;
        String intermediaryOwner = owner.getName().replace('.', '/');
        String mojmapOwner = current.toMojmap().mapClass(intermediaryOwner);
        if (parameterTypes != null) {
            String paramPrefix = buildMojmapParamPrefix(current, parameterTypes);
            String mapped = current.toIntermediary().mapMethodNameByParams(mojmapOwner, mojmapMethodName, paramPrefix);
            if (!mapped.equals(mojmapMethodName)) return mapped;
        }
        return current.toIntermediary().mapMethodNameWithoutDescriptor(mojmapOwner, mojmapMethodName);
    }

    public static String resolveRuntimeMethodNameAnyParams(Class<?> owner, String mojmapMethodName) {
        if (!intermediaryRuntime || owner == null || mojmapMethodName == null) return mojmapMethodName;
        RoxyMappings current = mappings;
        if (current == null) return mojmapMethodName;
        String intermediaryOwner = owner.getName().replace('.', '/');
        String mojmapOwner = current.toMojmap().mapClass(intermediaryOwner);
        return current.toIntermediary().mapMethodNameWithoutDescriptor(mojmapOwner, mojmapMethodName);
    }

    private static String buildMojmapParamPrefix(RoxyMappings current, Class<?>[] parameterTypes) {
        StringBuilder builder = new StringBuilder("(");
        for (Class<?> type : parameterTypes) {
            appendMojmapDescriptor(builder, current, type);
        }
        builder.append(')');
        return builder.toString();
    }

    private static void appendMojmapDescriptor(StringBuilder builder, RoxyMappings current, Class<?> type) {
        if (type == boolean.class) {
            builder.append('Z');
        } else if (type == byte.class) {
            builder.append('B');
        } else if (type == char.class) {
            builder.append('C');
        } else if (type == short.class) {
            builder.append('S');
        } else if (type == int.class) {
            builder.append('I');
        } else if (type == long.class) {
            builder.append('J');
        } else if (type == float.class) {
            builder.append('F');
        } else if (type == double.class) {
            builder.append('D');
        } else if (type == void.class) {
            builder.append('V');
        } else if (type.isArray()) {
            builder.append('[');
            appendMojmapDescriptor(builder, current, type.getComponentType());
        } else {
            String internal = type.getName().replace('.', '/');
            String mojmap = current.toMojmap().mapClass(internal);
            builder.append('L').append(mojmap).append(';');
        }
    }
}
