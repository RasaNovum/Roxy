package net.rasanovum.roxy.loader;

import com.google.gson.JsonArray;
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




