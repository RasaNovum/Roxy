package net.rasanovum.roxy.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class RoxyVoxyPatcher {
    private static final String RELOCATED_JARS = "META-INF/roxy-jars/";
    private static final String BUNDLED_MACOS_NATIVES = "META-INF/roxy-macos-natives/";
    private static final List<String> MACOS_ARM64_NATIVE_JARS = List.of(
            "roxy-lwjgl-lmdb-natives-macos-arm64.jar",
            "roxy-lwjgl-zstd-natives-macos-arm64.jar",
            "roxy-rocksdbjni-10.2.1-natives-macos-arm64.jar");
    private static final List<String> MACOS_ARM64_NATIVE_ENTRIES = List.of(
            "macos/arm64/org/lwjgl/lmdb/liblwjgl_lmdb.dylib",
            "macos/arm64/org/lwjgl/zstd/liblwjgl_zstd.dylib",
            "librocksdbjni-osx-arm64.jnilib");
    private static final List<String> MACOS_ARM64_NATIVE_FILE_HINTS = List.of(
            "lwjgl-lmdb-3.3.3-natives-macos-arm64.jar",
            "lwjgl-zstd-3.3.3-natives-macos-arm64.jar",
            "rocksdbjni-10.2.1.jar");
    private static final Set<String> ALWAYS_EXCLUDED_CLIENT_MIXINS = Set.of(
            "minecraft.MixinBlockableEventLoop",
            "minecraft.MixinGPUSelect",
            "minecraft.MixinDebugScreenEntryList",
            "minecraft.MixinGlDebug",
            "minecraft.MixinFogRenderer",
            "sodium.MixinRenderRegionManager"
    );
    private static final Set<String> MC_1_20_1_EXCLUDED_CLIENT_MIXINS = Set.of(
            "minecraft.MixinClientCommonPacketListenerImpl"
    );

    private static final Set<String> UNSUPPORTED_DEBUG_CLASSES = Set.of(
            "me/cortex/voxy/client/DebugEntries$1.class",
            "me/cortex/voxy/client/DebugEntries$2.class",
            "me/cortex/voxy/client/VoxyDebugScreenEntry.class"
    );

    private RoxyVoxyPatcher() {
    }

    public static PatchedVoxyBundle patchOrLoadCached(PatchRequest request) throws IOException {
        Path cacheRoot = request.cacheDir().toAbsolutePath().normalize();
        Files.createDirectories(cacheRoot);

        String cacheKey = computeCacheKey(request);
        Path patchedJar = cacheRoot.resolve("roxy-patched-voxy-" + cacheKey + ".jar");
        boolean cacheHit = Files.isRegularFile(patchedJar);
        if (!cacheHit) {
            Path tempJar = Files.createTempFile(cacheRoot, "roxy-patched-voxy-" + cacheKey + "-", ".tmp");
            try {
                writePatchedJar(request, tempJar);
                moveAtomically(tempJar, patchedJar);
            } finally {
                Files.deleteIfExists(tempJar);
            }
            pruneOldCacheEntries(cacheRoot, patchedJar.getFileName().toString(), cacheKey);
        }

        List<Path> libraryJars = extractFilteredLibraries(request, cacheRoot.resolve("libs").resolve(cacheKey));
        List<String> clientMixins = new ArrayList<>();
        List<String> commonMixins = new ArrayList<>();
        for (String config : request.descriptor().mixinConfigs()) {
            if (config.equals("client.voxy.mixins.json")) {
                clientMixins.add(config);
            } else {
                commonMixins.add(config);
            }
        }
        return new PatchedVoxyBundle(
                patchedJar,
                List.copyOf(libraryJars),
                request.descriptor(),
                List.copyOf(clientMixins),
                List.copyOf(commonMixins),
                cacheHit
        );
    }

    private static String computeCacheKey(PatchRequest request) {
        RoxyTargetProfile profile = request.profile();
        String material = String.join("|",
                request.descriptor().sha256(),
                request.roxyVersion(),
                RoxyBytecodePipeline.PIPELINE_VERSION,
                profile.minecraftVersion(),
                profile.loaderKind().name(),
                profile.runtimeNamespace().name(),
                profile.sodiumApi().name(),
                profile.irisApi().name(),
                String.valueOf(profile.targetClassFileVersion()),
                request.configFingerprint(),
                String.valueOf(request.irisLoaded()),
                String.valueOf(request.sodiumFogStorageAvailable()),
                String.valueOf(request.nvidiumLoaded()),
                String.valueOf(request.flashbackLoaded()),
                String.valueOf(request.chunkyLoaded()),
                String.valueOf(request.c2meOpenClLoaded())
        );
        return RoxyVoxyLocator.sha256Hex(material).substring(0, 16);
    }

    private static void writePatchedJar(PatchRequest request, Path destination) throws IOException {
        Set<String> written = new HashSet<>();
        boolean hasPackMcmeta = false;
        try (ZipFile input = new ZipFile(request.originalVoxyJar().toFile());
             ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(destination))) {
            Enumeration<? extends ZipEntry> indexEntries = input.entries();
            while (indexEntries.hasMoreElements()) {
                ZipEntry entry = indexEntries.nextElement();
                String entryName = entry.getName();
                if (!entry.isDirectory() && entryName.endsWith(".class") && !isUnsupportedClass(entryName, request)) {
                    try (InputStream stream = input.getInputStream(entry)) {
                        request.pipeline().indexJarClassHeader(stream.readAllBytes());
                    }
                }
            }
            Enumeration<? extends ZipEntry> entries = input.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String entryName = entry.getName();
                if (entryName.endsWith("-refmap.json")
                        || entryName.equals("voxy.accesswidener")
                        || (entry.isDirectory() && entryName.startsWith("META-INF/jars/"))) {
                    continue;
                }
                if (entryName.equals("pack.mcmeta")) {
                    hasPackMcmeta = true;
                }
                if (!entry.isDirectory() && entryName.endsWith(".class")) {
                    if (isUnsupportedClass(entryName, request)) {
                        continue;
                    }
                    byte[] raw;
                    try (InputStream stream = input.getInputStream(entry)) {
                        raw = stream.readAllBytes();
                    }
                    byte[] transformed = request.pipeline().transform(raw);
                    String outputClassName = new ClassReader(transformed).getClassName() + ".class";
                    if (written.add(outputClassName)) {
                        output.putNextEntry(new ZipEntry(outputClassName));
                        output.write(transformed);
                        output.closeEntry();
                    }
                    continue;
                }
                String outputName = entryName;
                if (entryName.startsWith("META-INF/jars/") && entryName.endsWith(".jar")) {
                    outputName = RELOCATED_JARS + entryName.substring(entryName.lastIndexOf('/') + 1);
                }
                if (!written.add(outputName)) continue;
                output.putNextEntry(new ZipEntry(outputName));
                if (!entry.isDirectory()) {
                    try (InputStream stream = input.getInputStream(entry)) {
                        if (entryName.equals("client.voxy.mixins.json")) {
                            output.write(filterClientMixinConfig(stream.readAllBytes(), request));
                        } else if (entryName.equals("common.voxy.mixins.json")) {
                            output.write(filterCommonMixinConfig(stream.readAllBytes(), request));
                        } else {
                            stream.transferTo(output);
                        }
                    }
                }
                output.closeEntry();
            }
            if (!hasPackMcmeta && written.add("pack.mcmeta")) {
                int packFormat = packFormatFor(request.profile().minecraftVersion());
                String packMcmeta = "{\"pack\":{\"pack_format\":" + packFormat + ",\"description\":\"Voxy\"}}";
                output.putNextEntry(new ZipEntry("pack.mcmeta"));
                output.write(packMcmeta.getBytes(StandardCharsets.UTF_8));
                output.closeEntry();
            }
        }
    }

    private static byte[] filterClientMixinConfig(byte[] source, PatchRequest request) {
        JsonObject config = JsonParser.parseString(new String(source, StandardCharsets.UTF_8)).getAsJsonObject();
        config.remove("refmap");
        if (request.profile().requiresJava17Lowering()) {
            config.addProperty("compatibilityLevel", "JAVA_17");
        }
        JsonElement clientElement = config.get("client");
        if (clientElement == null || !clientElement.isJsonArray()) {
            return config.toString().getBytes(StandardCharsets.UTF_8);
        }
        JsonArray filtered = new JsonArray();
        for (JsonElement element : clientElement.getAsJsonArray()) {
            if (!element.isJsonPrimitive()) {
                filtered.add(element);
                continue;
            }
            String mixin = element.getAsString();
            if (!shouldExcludeClientMixin(mixin, request)) {
                filtered.add(element);
            }
        }
        config.add("client", filtered);
        return config.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] filterCommonMixinConfig(byte[] source, PatchRequest request) {
        JsonObject config = JsonParser.parseString(new String(source, StandardCharsets.UTF_8)).getAsJsonObject();
        config.remove("refmap");
        if (request.profile().requiresJava17Lowering()) {
            config.addProperty("compatibilityLevel", "JAVA_17");
        }
        JsonElement mixinsElement = config.get("mixins");
        if (mixinsElement == null || !mixinsElement.isJsonArray()) {
            return config.toString().getBytes(StandardCharsets.UTF_8);
        }
        JsonArray filtered = new JsonArray();
        for (JsonElement element : mixinsElement.getAsJsonArray()) {
            if (!element.isJsonPrimitive()) {
                filtered.add(element);
                continue;
            }
            String mixin = element.getAsString();
            if (mixin.startsWith("chunky.")
                    && (!request.chunkyLoaded()
                            || request.profile().loaderKind() != RoxyTargetProfile.LoaderKind.FABRIC)) {
                continue;
            }
            filtered.add(element);
        }
        config.add("mixins", filtered);
        return config.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static boolean isUnsupportedClass(String entryName, PatchRequest request) {
        if (UNSUPPORTED_DEBUG_CLASSES.contains(entryName)) return true;
        if (!request.profile().requiresJava17Lowering()) return false;
        return entryName.startsWith("me/cortex/voxy/client/config/VoxyConfigMenu")
                || entryName.startsWith("me/cortex/voxy/client/config/SodiumConfigBuilder")
                || entryName.startsWith("me/cortex/voxy/client/config/ModMenuIntegration");
    }

    private static boolean shouldExcludeClientMixin(String mixin, PatchRequest request) {
        if (ALWAYS_EXCLUDED_CLIENT_MIXINS.contains(mixin)) return true;
        String version = request.profile().minecraftVersion();
        if (("1.20.1".equals(version) || "1.19.2".equals(version))
                && MC_1_20_1_EXCLUDED_CLIENT_MIXINS.contains(mixin)) {
            return true;
        }
        if (mixin.startsWith("iris.")) {
            if (!request.irisLoaded()) return true;
            if (mixin.equals("iris.MixinLevelRenderer") && !request.sodiumFogStorageAvailable()) return true;
        }
        if (mixin.startsWith("nvidium.") && !request.nvidiumLoaded()) return true;
        if (mixin.startsWith("flashback.") && !request.flashbackLoaded()) return true;
        return false;
    }

    private static int packFormatFor(String minecraftVersion) {
        if (minecraftVersion == null) return 34;
        return switch (minecraftVersion) {
            case "1.19.2" -> 9;
            case "1.20.1" -> 15;
            case "1.21.1" -> 34;
            default -> 34;
        };
    }

    private static List<Path> extractFilteredLibraries(PatchRequest request, Path libDir) throws IOException {
        Files.createDirectories(libDir);
        List<Path> extracted = new ArrayList<>();
        try (ZipFile zip = new ZipFile(request.originalVoxyJar().toFile())) {
            for (String nestedPath : request.descriptor().nestedJars()) {
                if (!RoxyNativePlatform.isCurrentPlatformJar(nestedPath)) continue;
                if (isProvidedLibrary(nestedPath, request.c2meOpenClLoaded())) continue;
                String normalized = nestedPath.replace('\\', '/');
                String fileName = normalized.substring(normalized.lastIndexOf('/') + 1);
                if (fileName.isEmpty() || fileName.equals(".") || fileName.equals("..")) continue;
                ZipEntry entry = zip.getEntry(normalized);
                if (entry == null) continue;
                Path target = libDir.resolve(fileName).normalize();
                if (!target.startsWith(libDir)) continue;
                if (!Files.isRegularFile(target)) {
                    Path temp = Files.createTempFile(libDir, "roxy-lib-", ".tmp");
                    try {
                        try (InputStream input = zip.getInputStream(entry)) {
                            Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
                        }
                        moveAtomically(temp, target);
                    } finally {
                        Files.deleteIfExists(temp);
                    }
                }
                extracted.add(target);
            }
            addBundledMacOsArm64Natives(zip, request.descriptor().nestedJars(), libDir, extracted);
        }
        return extracted;
    }

    private static void addBundledMacOsArm64Natives(
            ZipFile voxyZip,
            List<String> nestedJars,
            Path libDir,
            List<Path> extracted) throws IOException {
        if (!isMacOsArm64()) return;
        for (int index = 0; index < MACOS_ARM64_NATIVE_JARS.size(); index++) {
            String hint = MACOS_ARM64_NATIVE_FILE_HINTS.get(index);
            String expectedEntry = MACOS_ARM64_NATIVE_ENTRIES.get(index);
            if (containsBundledNativeResource(voxyZip, nestedJars, hint, expectedEntry)) continue;
            String jarName = MACOS_ARM64_NATIVE_JARS.get(index);
            Path target = libDir.resolve(jarName).normalize();
            if (!target.startsWith(libDir)) continue;
            if (!Files.isRegularFile(target) || !isValidPreparedNativeJar(target, expectedEntry)) {
                Path temp = Files.createTempFile(libDir, "roxy-macos-native-", ".tmp");
                try {
                    try (InputStream input = openBundledMacOsNative(jarName)) {
                        Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
                    }
                    validatePreparedNativeJar(temp, expectedEntry);
                    moveAtomically(temp, target);
                } finally {
                    Files.deleteIfExists(temp);
                }
            }
            extracted.add(target);
        }
    }

    private static boolean containsBundledNativeResource(
            ZipFile voxyZip,
            List<String> nestedJars,
            String fileNameHint,
            String expectedEntry) {
        for (String nestedPath : nestedJars) {
            String normalized = nestedPath.replace('\\', '/');
            if (!normalized.toLowerCase(Locale.ROOT).endsWith(fileNameHint)) continue;
            ZipEntry entry = voxyZip.getEntry(normalized);
            if (entry == null) continue;
            try (InputStream nested = voxyZip.getInputStream(entry);
                 ZipInputStream nestedZip = new ZipInputStream(nested)) {
                ZipEntry nestedEntry;
                while ((nestedEntry = nestedZip.getNextEntry()) != null) {
                    if (nestedEntry.getName().equals(expectedEntry)) return true;
                }
            } catch (IOException | RuntimeException ignored) {
            }
        }
        return false;
    }

    private static InputStream openBundledMacOsNative(String jarName) throws IOException {
        String resourcePath = BUNDLED_MACOS_NATIVES + jarName;
        InputStream input = RoxyVoxyPatcher.class.getResourceAsStream("/" + resourcePath);
        if (input == null) {
            ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
            if (contextLoader != null) {
                input = contextLoader.getResourceAsStream(resourcePath);
            }
        }
        if (input == null) {
            throw new IOException("Bundled macOS arm64 native resource is missing: " + resourcePath);
        }
        return input;
    }

    private static boolean isValidPreparedNativeJar(Path path, String expectedEntry) {
        try {
            validatePreparedNativeJar(path, expectedEntry);
            return true;
        } catch (IOException | RuntimeException ignored) {
            return false;
        }
    }

    private static void validatePreparedNativeJar(Path path, String expectedEntry) throws IOException {
        try (ZipFile archive = new ZipFile(path.toFile())) {
            List<String> files = archive.stream()
                    .filter(entry -> !entry.isDirectory())
                    .map(ZipEntry::getName)
                    .toList();
            if (!files.equals(List.of(expectedEntry))) {
                throw new IOException("Expected only native resource " + expectedEntry + " but found " + files);
            }
        }
    }

    private static boolean isMacOsArm64() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String architecture = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        return (os.contains("mac") || os.contains("darwin"))
                && (architecture.equals("aarch64") || architecture.equals("arm64"));
    }

    private static boolean isProvidedLibrary(String path, boolean c2meOpenClLoaded) {
        String normalized = path.replace('\\', '/').toLowerCase(Locale.ROOT);
        String fileName = normalized.substring(normalized.lastIndexOf('/') + 1);
        if (fileName.startsWith("lz4-java-") && fileName.endsWith(".jar")) return true;
        return c2meOpenClLoaded && fileName.startsWith("lwjgl-zstd-") && fileName.endsWith(".jar");
    }

    private static void moveAtomically(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void pruneOldCacheEntries(Path cacheRoot, String keepFileName, String keepCacheKey) {
        try (Stream<Path> files = Files.list(cacheRoot)) {
            files.filter(Files::isRegularFile)
                    .filter(path -> {
                        String name = path.getFileName().toString();
                        return name.startsWith("roxy-patched-voxy-") && name.endsWith(".jar") && !name.equals(keepFileName);
                    })
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
        Path libsRoot = cacheRoot.resolve("libs");
        if (!Files.isDirectory(libsRoot)) return;
        try (Stream<Path> dirs = Files.list(libsRoot)) {
            dirs.filter(Files::isDirectory)
                    .filter(path -> !path.getFileName().toString().equals(keepCacheKey))
                    .forEach(RoxyVoxyPatcher::deleteTreeQuietly);
        } catch (IOException ignored) {
        }
    }

    private static void deleteTreeQuietly(Path root) {
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    public record PatchRequest(
            Path originalVoxyJar,
            RoxyVoxyLocator.VoxyModDescriptor descriptor,
            Path cacheDir,
            String roxyVersion,
            RoxyTargetProfile profile,
            RoxyBytecodePipeline pipeline,
            String configFingerprint,
            boolean irisLoaded,
            boolean sodiumFogStorageAvailable,
            boolean nvidiumLoaded,
            boolean flashbackLoaded,
            boolean chunkyLoaded,
            boolean c2meOpenClLoaded
    ) {
    }

    public record PatchedVoxyBundle(
            Path patchedJar,
            List<Path> libraryJars,
            RoxyVoxyLocator.VoxyModDescriptor descriptor,
            List<String> clientMixinConfigs,
            List<String> commonMixinConfigs,
            boolean cacheHit
    ) {
    }
}
