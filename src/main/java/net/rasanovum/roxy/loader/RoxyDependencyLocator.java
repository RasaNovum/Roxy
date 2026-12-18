package net.rasanovum.roxy.loader;

//? if forge {
/*import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileDependencyLocator;
import net.minecraftforge.forgespi.locating.IModFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

public final class RoxyDependencyLocator extends AbstractJarFileDependencyLocator {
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

    @Override
    public String name() { return "roxy-dependencies"; }

    @Override
    public void initArguments(Map<String, ?> arguments) { }

    @Override
    public List<IModFile> scanMods(Iterable<IModFile> loadedMods) {
        List<IModFile> mods = new ArrayList<>();
        IModFile voxy = null;
        boolean fabricLoader = RoxyDependencyLocator.class.getClassLoader()
                .getResource("net/fabricmc/loader/impl/FabricLoaderImpl.class") != null;
        boolean c2meOpenCl = false;
        for (IModFile mod : loadedMods) {
            Path modPath = mod.getFilePath();
            String name = modPath != null && modPath.getFileName() != null
                    ? modPath.getFileName().toString().toLowerCase(Locale.ROOT) : "";
            if (name.startsWith("roxy-patched-voxy-")) voxy = mod;
            if (name.startsWith("forgified-fabric-loader-")) fabricLoader = true;
            if (name.contains("c2me") && name.contains("accel-opencl")) c2meOpenCl = true;
            if (!c2meOpenCl && containsC2meOpenClService(mod)) c2meOpenCl = true;
            if (mod.getModFileInfo() != null && mod.getModInfos().stream().anyMatch(info -> info.getModId().equals("fabricloader"))) fabricLoader = true;
            if (containsForgifiedLoader(mod)) fabricLoader = true;
        }
        if (voxy == null) return mods;
        try {
            if (!fabricLoader) {
                try (InputStream input = RoxyDependencyLocator.class.getResourceAsStream("/META-INF/jars/roxy-fabric-stubs.jar")) {
                    if (input == null) throw new IOException("Missing Fabric fallback stubs");
                    mods.add(library(remapStubs(extract(input, "roxy-fabric-stubs.jar"))));
                }
            }
            try (ZipFile zip = new ZipFile(voxy.getFilePath().toFile())) {
                ZipEntry metadata = zip.getEntry("fabric.mod.json");
                if (metadata == null) throw new IOException("Missing Voxy metadata");
                JsonObject json;
                try (InputStream input = zip.getInputStream(metadata)) {
                    json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
                }
                JsonArray jars = json.getAsJsonArray("jars");
                if (jars == null) return mods;
                for (JsonElement element : jars) {
                    String original = element.getAsJsonObject().get("file").getAsString().replace('\\', '/');
                    String name = original.substring(original.lastIndexOf('/') + 1);
                    String lower = name.toLowerCase(Locale.ROOT);
                    if (!RoxyNativePlatform.isCurrentPlatformJar(name, System.getProperty("os.name", ""), System.getProperty("os.arch", ""))) continue;
                    if (lower.startsWith("mixinextras-fabric-")
                            || (lower.startsWith("lz4-java-") && lower.endsWith(".jar"))
                            || (c2meOpenCl && lower.startsWith("lwjgl-zstd-") && lower.endsWith(".jar"))) continue;
                    ZipEntry entry = zip.getEntry("META-INF/roxy-jars/" + name);
                    if (entry == null) throw new IOException("Missing Voxy library " + original);
                    try (InputStream input = zip.getInputStream(entry)) {
                        mods.add(library(extract(input, name)));
                    }
                }
                addBundledMacOsArm64Natives(zip, jars, mods);
            }
            return mods;
        } catch (IOException exception) {
            throw new IllegalStateException("Roxy: unable to load Voxy dependencies", exception);
        }
    }

    private static boolean containsForgifiedLoader(IModFile mod) {
        Path path = mod.getFilePath();
        if (path == null || !path.getFileSystem().equals(java.nio.file.FileSystems.getDefault()) || !Files.isRegularFile(path)) return false;
        try (ZipFile zip = new ZipFile(path.toFile())) {
            if (zip.getEntry("net/fabricmc/loader/api/FabricLoader.class") != null) return true;
            return zip.stream().anyMatch(entry -> {
                String name = entry.getName().toLowerCase(Locale.ROOT);
                return name.startsWith("meta-inf/jars/forgified-fabric-loader-") && name.endsWith("-full.jar");
            });
        } catch (IOException | RuntimeException ignored) {
            return false;
        }
    }

    private static boolean containsC2meOpenClService(IModFile mod) {
        Path path = mod.getFilePath();
        if (path == null || !path.getFileSystem().equals(java.nio.file.FileSystems.getDefault()) || !Files.isRegularFile(path)) return false;
        try (ZipFile zip = new ZipFile(path.toFile())) {
            ZipEntry entry = zip.getEntry("META-INF/services/net.minecraftforge.forgespi.locating.IModLocator");
            if (entry == null) return false;
            try (InputStream input = zip.getInputStream(entry)) {
                return new String(input.readAllBytes(), StandardCharsets.UTF_8).contains("c2me.opts.accel.opencl");
            }
        } catch (IOException | RuntimeException ignored) {
            return false;
        }
    }

    private IModFile library(Path path) {
        var result = createMod("GAMELIBRARY", path);
        if (result.file() == null) throw new IllegalStateException("Roxy: invalid library " + path, result.ex());
        return result.file();
    }

    private static Path remapStubs(Path input) throws IOException {
        RoxyMappings mappings = RoxyMappings.load();
        Path output = Files.createTempFile("roxy-jij-remapped-", "-fabric-stubs.jar");
        output.toFile().deleteOnExit();
        try (ZipFile jar = new ZipFile(input.toFile());
             java.util.zip.ZipOutputStream writer = new java.util.zip.ZipOutputStream(Files.newOutputStream(output))) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                ZipEntry source = entries.nextElement();
                ZipEntry target = new ZipEntry(source.getName());
                if (source.getTime() >= 0) target.setTime(source.getTime());
                writer.putNextEntry(target);
                if (!source.isDirectory()) {
                    try (InputStream content = jar.getInputStream(source)) {
                        if (source.getName().endsWith(".class")) writer.write(mappings.remapRuntime(content.readAllBytes()));
                        else content.transferTo(writer);
                    }
                }
                writer.closeEntry();
            }
        }
        return output;
    }

    private void addBundledMacOsArm64Natives(ZipFile voxyZip, JsonArray jars, List<IModFile> mods) throws IOException {
        if (!isMacOsArm64()) return;
        for (int index = 0; index < MACOS_ARM64_NATIVE_JARS.size(); index++) {
            String hint = MACOS_ARM64_NATIVE_FILE_HINTS.get(index);
            String expectedEntry = MACOS_ARM64_NATIVE_ENTRIES.get(index);
            if (containsBundledNativeResource(voxyZip, jars, hint, expectedEntry)) continue;
            String jarName = MACOS_ARM64_NATIVE_JARS.get(index);
            Path extracted = null;
            try {
                extracted = extractBundledMacOsNative(jarName);
                validatePreparedNativeJar(extracted, expectedEntry);
                mods.add(library(extracted));
            } catch (IOException | RuntimeException exception) {
                if (extracted != null) {
                    try {
                        Files.deleteIfExists(extracted);
                    } catch (IOException ignored) {
                    }
                }
                throw new IllegalStateException("[Roxy] Could not add bundled macOS arm64 native payload " + jarName, exception);
            }
        }
    }

    private static boolean containsBundledNativeResource(ZipFile voxyZip, JsonArray jars, String fileNameHint, String expectedEntry) {
        for (JsonElement element : jars) {
            if (!element.isJsonObject()) continue;
            JsonElement file = element.getAsJsonObject().get("file");
            if (file == null || !file.isJsonPrimitive()) continue;
            String original = file.getAsString().replace('\\', '/');
            String name = original.substring(original.lastIndexOf('/') + 1);
            if (!name.toLowerCase(Locale.ROOT).endsWith(fileNameHint)) continue;
            ZipEntry entry = voxyZip.getEntry("META-INF/roxy-jars/" + name);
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

    private static Path extractBundledMacOsNative(String jarName) throws IOException {
        String resourcePath = BUNDLED_MACOS_NATIVES + jarName;
        InputStream input = RoxyDependencyLocator.class.getResourceAsStream("/" + resourcePath);
        if (input == null) {
            ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
            if (contextLoader != null) {
                input = contextLoader.getResourceAsStream(resourcePath);
            }
        }
        if (input == null) {
            throw new IOException("Bundled macOS arm64 native resource is missing: " + resourcePath);
        }
        Path output = Files.createTempFile("roxy-macos-native-", "-" + jarName);
        output.toFile().deleteOnExit();
        boolean copied = false;
        try (InputStream stream = input) {
            Files.copy(stream, output, StandardCopyOption.REPLACE_EXISTING);
            copied = true;
            return output;
        } finally {
            if (!copied) {
                try {
                    Files.deleteIfExists(output);
                } catch (IOException ignored) {
                }
            }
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

    private static Path extract(InputStream input, String name) throws IOException {
        Path output = Files.createTempFile("roxy-jij-", "-" + name);
        output.toFile().deleteOnExit();
        Files.copy(input, output, StandardCopyOption.REPLACE_EXISTING);
        return output;
    }
}
*///?} else if >=1.21.11 {
/*import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.neoforged.fml.jarcontents.JarContents;
import net.neoforged.fml.loading.moddiscovery.readers.JarModsDotTomlModFileReader;
import net.neoforged.neoforgespi.locating.IDependencyLocator;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;
import net.neoforged.neoforgespi.locating.IModFile;
import net.neoforged.neoforgespi.locating.ModFileDiscoveryAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

public final class RoxyDependencyLocator implements IDependencyLocator {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String RELOCATED_JARS = "META-INF/roxy-jars/";
    private static final String CANDIDATE_LOCATOR_SERVICE =
            "META-INF/services/net.neoforged.neoforgespi.locating.IModFileCandidateLocator";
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

    @Override
    public void scanMods(List<IModFile> loadedMods, IDiscoveryPipeline pipeline) {
        boolean voxyLoaded = false;
        boolean c2meOpenCl = false;
        for (IModFile mod : loadedMods) {
            if (!voxyLoaded && hasModId(mod, "voxy")) voxyLoaded = true;
            if (!c2meOpenCl && isC2meOpenClMod(mod)) c2meOpenCl = true;
        }
        for (IModFile mod : loadedMods) {
            JarContents contents = mod.getContents();
            JsonObject fabricMeta = readFabricMetadata(contents);
            if (fabricMeta == null) continue;
            if (!voxyLoaded && isVoxyFabricMetadata(fabricMeta)) voxyLoaded = true;
            JsonElement jarsElement = fabricMeta.get("jars");
            if (jarsElement == null || !jarsElement.isJsonArray()) continue;
            for (JsonElement entry : jarsElement.getAsJsonArray()) {
                if (!entry.isJsonObject()) continue;
                JsonElement file = entry.getAsJsonObject().get("file");
                if (file == null || !file.isJsonPrimitive()) continue;
                String fileName = file.getAsString();
                if (!isCurrentPlatformJar(fileName) || isMinecraftProvidedLibrary(fileName, c2meOpenCl)) continue;
                String relocatedPath = relocatedJarPath(fileName);
                if (relocatedPath == null || !contents.containsFile(relocatedPath)) continue;
                try {
                    Path extracted = extract(contents, relocatedPath);
                    if (extracted == null) continue;
                    IModFile library = IModFile.create(
                            JarContents.ofPath(extracted),
                            JarModsDotTomlModFileReader::manifestParser,
                            IModFile.Type.GAMELIBRARY,
                            ModFileDiscoveryAttributes.DEFAULT);
                    pipeline.addModFile(library);
                } catch (IOException | RuntimeException exception) {
                    LOGGER.warn("Roxy: failed to extract embedded dependency {}", relocatedPath, exception);
                }
            }
        }
        if (voxyLoaded) addBundledMacOsArm64Natives(loadedMods, pipeline);
    }

    private static boolean isC2meOpenClMod(IModFile mod) {
        try {
            Path modPath = mod.getFilePath();
            if (modPath != null) {
                Path fileNamePath = modPath.getFileName();
                String fileName = fileNamePath == null ? "" : fileNamePath.toString().toLowerCase(Locale.ROOT);
                if (fileName.contains("c2me") && fileName.contains("accel-opencl")) return true;
            }
            JarContents contents = mod.getContents();
            if (contents != null && contents.containsFile(CANDIDATE_LOCATOR_SERVICE)) {
                try (InputStream input = contents.openFile(CANDIDATE_LOCATOR_SERVICE)) {
                    if (input != null && new String(input.readAllBytes(), StandardCharsets.UTF_8)
                            .contains("c2me.opts.accel.opencl")) {
                        return true;
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
        return false;
    }

    private static boolean hasModId(IModFile mod, String targetId) {
        try {
            var infos = mod.getModInfos();
            if (infos != null) {
                for (var info : infos) {
                    if (targetId.equals(info.getModId())) return true;
                }
            }
        } catch (RuntimeException ignored) {
        }
        return false;
    }

    private static boolean isVoxyFabricMetadata(JsonObject metadata) {
        JsonElement id = metadata.get("id");
        return id != null && id.isJsonPrimitive() && id.getAsString().equals("voxy");
    }

    private static String relocatedJarPath(String fileName) {
        String normalized = fileName.replace('\\', '/');
        while (normalized.startsWith("/")) normalized = normalized.substring(1);
        if (normalized.startsWith(RELOCATED_JARS)) return normalized;
        if (normalized.startsWith("META-INF/jars/")) {
            return RELOCATED_JARS + normalized.substring("META-INF/jars/".length());
        }
        return null;
    }

    private static void addBundledMacOsArm64Natives(List<IModFile> loadedMods, IDiscoveryPipeline pipeline) {
        if (!isMacOsArm64()) return;

        List<Integer> missingNativeIndices = new java.util.ArrayList<>();
        for (int index = 0; index < MACOS_ARM64_NATIVE_JARS.size(); index++) {
            if (!containsBundledNativeResource(
                    loadedMods,
                    MACOS_ARM64_NATIVE_FILE_HINTS.get(index),
                    MACOS_ARM64_NATIVE_ENTRIES.get(index))) {
                missingNativeIndices.add(index);
            }
        }
        if (missingNativeIndices.isEmpty()) return;

        for (int index : missingNativeIndices) {
            String jarName = MACOS_ARM64_NATIVE_JARS.get(index);
            String expectedEntry = MACOS_ARM64_NATIVE_ENTRIES.get(index);
            Path extracted = null;
            try {
                extracted = extractBundledMacOsNative(jarName);
                validatePreparedNativeJar(extracted, expectedEntry);
                IModFile library = IModFile.create(
                        JarContents.ofPath(extracted),
                        JarModsDotTomlModFileReader::manifestParser,
                        IModFile.Type.GAMELIBRARY,
                        ModFileDiscoveryAttributes.DEFAULT);
                pipeline.addModFile(library);
            } catch (IOException | RuntimeException exception) {
                if (extracted != null) {
                    try {
                        Files.deleteIfExists(extracted);
                    } catch (IOException ignored) {
                    }
                }
                throw new IllegalStateException("[Roxy] Could not add bundled macOS arm64 native payload " + jarName, exception);
            }
        }
    }

    private static Path extractBundledMacOsNative(String jarName) throws IOException {
        String resourcePath = BUNDLED_MACOS_NATIVES + jarName;
        InputStream input = RoxyDependencyLocator.class.getResourceAsStream("/" + resourcePath);
        if (input == null) {
            ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
            if (contextLoader != null) {
                input = contextLoader.getResourceAsStream(resourcePath);
            }
        }
        if (input == null) {
            throw new IOException("Bundled macOS arm64 native resource is missing: " + resourcePath);
        }
        Path output = Files.createTempFile("roxy-macos-native-", "-" + jarName);
        output.toFile().deleteOnExit();
        boolean copied = false;
        try (InputStream stream = input) {
            Files.copy(stream, output, StandardCopyOption.REPLACE_EXISTING);
            copied = true;
            return output;
        } finally {
            if (!copied) {
                try {
                    Files.deleteIfExists(output);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static boolean containsBundledNativeResource(
            List<IModFile> loadedMods,
            String fileNameHint,
            String expectedEntry) {
        for (IModFile mod : loadedMods) {
            JarContents contents = mod.getContents();
            JsonObject fabricMeta = readFabricMetadata(contents);
            JsonElement jarsElement = fabricMeta == null ? null : fabricMeta.get("jars");
            if (jarsElement == null || !jarsElement.isJsonArray()) continue;
            for (JsonElement entry : jarsElement.getAsJsonArray()) {
                if (!entry.isJsonObject()) continue;
                JsonElement file = entry.getAsJsonObject().get("file");
                if (file == null || !file.isJsonPrimitive()) continue;
                String fileName = file.getAsString();
                if (!fileName.toLowerCase(Locale.ROOT).endsWith(fileNameHint)) continue;
                String relocatedPath = relocatedJarPath(fileName);
                String lookupPath = relocatedPath != null && contents.containsFile(relocatedPath)
                        ? relocatedPath : fileName;
                try (InputStream nested = contents.openFile(lookupPath);
                     ZipInputStream zip = nested == null ? null : new ZipInputStream(nested)) {
                    if (zip == null) continue;
                    ZipEntry nestedEntry;
                    while ((nestedEntry = zip.getNextEntry()) != null) {
                        if (nestedEntry.getName().equals(expectedEntry)) return true;
                    }
                } catch (IOException | RuntimeException ignored) {
                }
            }
        }
        return false;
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

    private static JsonObject readFabricMetadata(JarContents contents) {
        try (InputStream input = contents.openFile("fabric.mod.json")) {
            if (input == null) return null;
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static Path extract(JarContents contents, String innerPath) throws IOException {
        String normalized = innerPath.replace('\\', '/');
        if (!contents.containsFile(normalized)) return null;
        String name = normalized.substring(normalized.lastIndexOf('/') + 1);
        Path output = Files.createTempFile("roxy-jij-", "-" + name);
        output.toFile().deleteOnExit();
        try (InputStream input = contents.openFile(normalized)) {
            if (input == null) {
                Files.deleteIfExists(output);
                return null;
            }
            Files.copy(input, output, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(output);
            } catch (IOException ignored) {
            }
            throw exception;
        }
        return output;
    }

    private static boolean isCurrentPlatformJar(String path) {
        return RoxyNativePlatform.isCurrentPlatformJar(
                path,
                System.getProperty("os.name", ""),
                System.getProperty("os.arch", ""));
    }

    private static boolean isMinecraftProvidedLibrary(String path, boolean c2meOpenCl) {
        String normalized = path.replace('\\', '/').toLowerCase(Locale.ROOT);
        String fileName = normalized.substring(normalized.lastIndexOf('/') + 1);
        if (fileName.startsWith("lz4-java-") && fileName.endsWith(".jar")) return true;
        return c2meOpenCl && fileName.startsWith("lwjgl-zstd-") && fileName.endsWith(".jar");
    }

    @Override
    public int getPriority() {
        return LOWEST_SYSTEM_PRIORITY;
    }
}
*///?} else {
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cpw.mods.jarhandling.JarContents;
import cpw.mods.jarhandling.SecureJar;
import net.neoforged.fml.loading.moddiscovery.readers.JarModsDotTomlModFileReader;
import net.neoforged.neoforgespi.locating.IDependencyLocator;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;
import net.neoforged.neoforgespi.locating.IModFile;
import net.neoforged.neoforgespi.locating.ModFileDiscoveryAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

public final class RoxyDependencyLocator implements IDependencyLocator {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String RELOCATED_JARS = "META-INF/roxy-jars/";
    private static final String FABRIC_STUBS = "META-INF/jars/roxy-fabric-stubs.jar";
    private static final String BUNDLED_MACOS_NATIVES = "META-INF/roxy-macos-natives/";
    private static final String CANDIDATE_LOCATOR_SERVICE =
            "META-INF/services/net.neoforged.neoforgespi.locating.IModFileCandidateLocator";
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

    @Override
    public void scanMods(List<IModFile> loadedMods, IDiscoveryPipeline pipeline) {
        boolean forgifiedFabricLoader = false;
        boolean c2meOpenCl = false;
        boolean voxyLoaded = false;
        List<RelocatedModJars> modsWithJars = new ArrayList<>();

        for (IModFile mod : loadedMods) {
            if (!voxyLoaded && hasModId(mod, "voxy")) voxyLoaded = true;
            Path modPath = mod.getFilePath();
            if (modPath == null || !Files.exists(modPath)) continue;
            Path fileNamePath = modPath.getFileName();
            String fileName = fileNamePath == null ? "" : fileNamePath.toString().toLowerCase(Locale.ROOT);
            if (!forgifiedFabricLoader && fileName.startsWith("forgified-fabric-loader-")) {
                forgifiedFabricLoader = true;
            }
            if (!c2meOpenCl && fileName.contains("c2me") && fileName.contains("accel-opencl")) {
                c2meOpenCl = true;
            }
            if (!forgifiedFabricLoader && hasForgifiedFabricLoaderNestedJar(modPath)) {
                forgifiedFabricLoader = true;
            }
            try (JarContents contents = JarContents.of(modPath)) {
                if (!c2meOpenCl && RoxyJarContents.containsFile(contents, CANDIDATE_LOCATOR_SERVICE)) {
                    try (InputStream input = RoxyJarContents.openFile(contents, CANDIDATE_LOCATOR_SERVICE)) {
                        if (input != null && new String(input.readAllBytes(), StandardCharsets.UTF_8)
                                .contains("c2me.opts.accel.opencl")) {
                            c2meOpenCl = true;
                        }
                    }
                }
                JsonObject fabricMeta = readFabricMetadata(contents);
                if (fabricMeta != null) {
                    if (!voxyLoaded && isVoxyFabricMetadata(fabricMeta)) voxyLoaded = true;
                    JsonElement jarsElement = fabricMeta.get("jars");
                    if (jarsElement != null && jarsElement.isJsonArray()) {
                        modsWithJars.add(new RelocatedModJars(modPath, jarsElement.getAsJsonArray()));
                    }
                }
            } catch (IOException | RuntimeException ignored) {
            }
        }

        if (voxyLoaded && !forgifiedFabricLoader) addFallbackFabricStubs(pipeline);

        for (RelocatedModJars entry : modsWithJars) {
            try (JarContents contents = JarContents.of(entry.path())) {
                for (JsonElement jarElement : entry.jars()) {
                    if (!jarElement.isJsonObject()) continue;
                    JsonElement file = jarElement.getAsJsonObject().get("file");
                    if (file == null || !file.isJsonPrimitive()) continue;
                    String jarName = file.getAsString();
                    if (!isCurrentPlatformJar(jarName) || isProvidedLibrary(jarName, c2meOpenCl)) continue;
                    try {
                        Path extracted = extract(contents, relocatedPath(jarName));
                        if (extracted == null) continue;
                        IModFile library = IModFile.create(
                                SecureJar.from(JarContents.of(extracted)),
                                JarModsDotTomlModFileReader::manifestParser,
                                IModFile.Type.GAMELIBRARY,
                                ModFileDiscoveryAttributes.DEFAULT);
                        pipeline.addModFile(library);
                    } catch (IOException exception) {
                        LOGGER.warn("Unable to extract nested Voxy library {} from {}", jarName, entry.path().getFileName(), exception);
                    }
                }
            } catch (IOException | RuntimeException exception) {
                LOGGER.warn("Unable to inspect nested libraries in {}", entry.path().getFileName(), exception);
            }
        }
        if (voxyLoaded) addBundledMacOsArm64Natives(loadedMods, pipeline);
    }

    private static boolean hasModId(IModFile mod, String modId) {
        try {
            var infos = mod.getModInfos();
            if (infos == null) return false;
            for (var info : infos) {
                if (modId.equals(info.getModId())) return true;
            }
        } catch (RuntimeException ignored) {
        }
        return false;
    }

    private static boolean isVoxyFabricMetadata(JsonObject metadata) {
        JsonElement id = metadata.get("id");
        return id != null && id.isJsonPrimitive() && "voxy".equals(id.getAsString());
    }

    private static JsonObject readFabricMetadata(JarContents contents) {
        try (InputStream input = RoxyJarContents.openFile(contents, "fabric.mod.json")) {
            if (input == null) return null;
            JsonElement parsed = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8));
            return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static boolean hasForgifiedFabricLoaderNestedJar(Path path) {
        try {
            if (Files.isDirectory(path)) {
                Path jarsDir = path.resolve("META-INF/jars");
                if (!Files.isDirectory(jarsDir)) return false;
                try (Stream<Path> files = Files.walk(jarsDir, 1)) {
                    return files.anyMatch(file -> isForgifiedFabricLoaderEntry(
                            path.relativize(file).toString().replace('\\', '/')
                    ));
                }
            }
            if (!Files.isRegularFile(path)) return false;
            try (ZipFile zip = new ZipFile(path.toFile())) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    if (isForgifiedFabricLoaderEntry(entries.nextElement().getName())) {
                        return true;
                    }
                }
            }
        } catch (IOException ignored) {
        }
        return false;
    }

    private record RelocatedModJars(Path path, JsonArray jars) {
    }

    private static void addBundledMacOsArm64Natives(List<IModFile> loadedMods, IDiscoveryPipeline pipeline) {
        if (!isMacOsArm64()) return;

        List<Integer> missingNativeIndices = new java.util.ArrayList<>();
        for (int index = 0; index < MACOS_ARM64_NATIVE_JARS.size(); index++) {
            if (!containsBundledNativeResource(
                    loadedMods,
                    MACOS_ARM64_NATIVE_FILE_HINTS.get(index),
                    MACOS_ARM64_NATIVE_ENTRIES.get(index))) {
                missingNativeIndices.add(index);
            }
        }
        if (missingNativeIndices.isEmpty()) return;

        for (int index : missingNativeIndices) {
            String jarName = MACOS_ARM64_NATIVE_JARS.get(index);
            String expectedEntry = MACOS_ARM64_NATIVE_ENTRIES.get(index);
            Path extracted = null;
            try {
                extracted = extractBundledMacOsNative(jarName);
                validatePreparedNativeJar(extracted, expectedEntry);
                IModFile library = IModFile.create(
                        SecureJar.from(JarContents.of(extracted)),
                        JarModsDotTomlModFileReader::manifestParser,
                        IModFile.Type.GAMELIBRARY,
                        ModFileDiscoveryAttributes.DEFAULT);
                pipeline.addModFile(library);
            } catch (IOException | RuntimeException exception) {
                if (extracted != null) {
                    try {
                        Files.deleteIfExists(extracted);
                    } catch (IOException ignored) {
                    }
                }
                throw new IllegalStateException("[Roxy] Could not add bundled macOS arm64 native payload " + jarName, exception);
            }
        }
    }

    private static Path extractBundledMacOsNative(String jarName) throws IOException {
        String resourcePath = BUNDLED_MACOS_NATIVES + jarName;
        InputStream input = RoxyDependencyLocator.class.getResourceAsStream("/" + resourcePath);
        if (input == null) {
            ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
            if (contextLoader != null) {
                input = contextLoader.getResourceAsStream(resourcePath);
            }
        }
        if (input == null) {
            throw new IOException("Bundled macOS arm64 native resource is missing: " + resourcePath);
        }
        Path output = Files.createTempFile("roxy-macos-native-", "-" + jarName);
        output.toFile().deleteOnExit();
        boolean copied = false;
        try (InputStream stream = input) {
            Files.copy(stream, output, StandardCopyOption.REPLACE_EXISTING);
            copied = true;
            return output;
        } finally {
            if (!copied) {
                try {
                    Files.deleteIfExists(output);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static boolean containsBundledNativeResource(
            List<IModFile> loadedMods,
            String fileNameHint,
            String expectedEntry) {
        for (IModFile mod : loadedMods) {
            Path modPath = mod.getFilePath();
            if (modPath == null) continue;
            try (JarContents contents = JarContents.of(modPath)) {
                JsonArray jars = readJarsArray(contents);
                if (jars == null) continue;
                for (JsonElement entry : jars) {
                    if (!entry.isJsonObject()) continue;
                    JsonElement file = entry.getAsJsonObject().get("file");
                    if (file == null || !file.isJsonPrimitive()) continue;
                    String fileName = file.getAsString();
                    if (!fileName.toLowerCase(Locale.ROOT).endsWith(fileNameHint)) continue;
                    try (InputStream nested = RoxyJarContents.openFile(contents, relocatedPath(fileName));
                         ZipInputStream zip = nested == null ? null : new ZipInputStream(nested)) {
                        if (zip == null) continue;
                        ZipEntry nestedEntry;
                        while ((nestedEntry = zip.getNextEntry()) != null) {
                            if (nestedEntry.getName().equals(expectedEntry)) return true;
                        }
                    }
                }
            } catch (IOException | RuntimeException ignored) {
            }
        }
        return false;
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

    private static void addFallbackFabricStubs(IDiscoveryPipeline pipeline) {
        try (InputStream input = RoxyDependencyLocator.class.getResourceAsStream("/" + FABRIC_STUBS)) {
            if (input == null) {
                System.err.println("[Roxy] Fabric Loader API is unavailable and the bundled fallback stubs could not be found.");
                return;
            }
            Path extracted = Files.createTempFile("roxy-fabric-stubs-", ".jar");
            extracted.toFile().deleteOnExit();
            Files.copy(input, extracted, StandardCopyOption.REPLACE_EXISTING);
            IModFile library = IModFile.create(
                    SecureJar.from(JarContents.of(extracted)),
                    JarModsDotTomlModFileReader::manifestParser,
                    IModFile.Type.GAMELIBRARY,
                    ModFileDiscoveryAttributes.DEFAULT);
            pipeline.addModFile(library);
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Roxy] Could not load the bundled Fabric Loader fallback stubs: " + exception);
        }
    }

    private static boolean isForgifiedFabricLoaderEntry(String name) {
        return name.startsWith("META-INF/jars/forgified-fabric-loader-")
                && name.endsWith("-full.jar");
    }

    private static JsonArray readJarsArray(JarContents contents) {
        JsonObject metadata = readFabricMetadata(contents);
        if (metadata == null) return null;
        JsonElement jars = metadata.get("jars");
        return jars != null && jars.isJsonArray() ? jars.getAsJsonArray() : null;
    }

    private static Path extract(JarContents contents, String innerPath) throws IOException {
        String normalized = innerPath.replace('\\', '/');
        if (!RoxyJarContents.containsFile(contents, normalized)) return null;
        String name = normalized.substring(normalized.lastIndexOf('/') + 1);
        Path output = Files.createTempFile("roxy-jij-", "-" + name);
        output.toFile().deleteOnExit();
        boolean copied = false;
        try (InputStream input = RoxyJarContents.openFile(contents, normalized)) {
            if (input == null) return null;
            Files.copy(input, output, StandardCopyOption.REPLACE_EXISTING);
            copied = true;
            return output;
        } finally {
            if (!copied) {
                try {
                    Files.deleteIfExists(output);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static String relocatedPath(String originalPath) {
        String normalized = originalPath.replace('\\', '/');
        return RELOCATED_JARS + normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    private static boolean isCurrentPlatformJar(String path) {
        return RoxyNativePlatform.isCurrentPlatformJar(
                path,
                System.getProperty("os.name", ""),
                System.getProperty("os.arch", ""));
    }

    private static boolean isProvidedLibrary(String path, boolean c2meOpenCl) {
        String normalized = path.replace('\\', '/').toLowerCase(Locale.ROOT);
        String fileName = normalized.substring(normalized.lastIndexOf('/') + 1);
        if (fileName.startsWith("lz4-java-") && fileName.endsWith(".jar")) return true;
        return c2meOpenCl && fileName.startsWith("lwjgl-zstd-") && fileName.endsWith(".jar");
    }

    @Override
    public int getPriority() {
        return LOWEST_SYSTEM_PRIORITY;
    }
}
//?}
