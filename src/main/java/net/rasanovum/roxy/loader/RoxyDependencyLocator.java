package net.rasanovum.roxy.loader;

//? if forge {
/*import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileDependencyLocator;
import net.minecraftforge.forgespi.locating.IModFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.module.ModuleDescriptor;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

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
        Set<String> providedPackages = new HashSet<>();
        Set<String> providedModuleNames = new HashSet<>();
        collectLoadedLayerPackages(providedPackages);
        for (IModFile mod : loadedMods) {
            Path modPath = mod.getFilePath();
            String name = modPath != null && modPath.getFileName() != null
                    ? modPath.getFileName().toString().toLowerCase(Locale.ROOT) : "";
            if (name.startsWith("roxy-patched-voxy-")) voxy = mod;
            if (!name.startsWith("roxy-patched-voxy-") && !name.startsWith("roxy-metadata-")) {
                collectProvided(mod, providedPackages, providedModuleNames);
            }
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
                    Path extracted = extract(input, "roxy-fabric-stubs.jar");
                    try {
                        Path remapped = remapStubs(extracted, providedPackages);
                        if (remapped != null) mods.add(library(remapped));
                    } finally {
                        try {
                            Files.deleteIfExists(extracted);
                        } catch (IOException ignored) {
                        }
                    }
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
                    Path extracted;
                    try (InputStream input = zip.getInputStream(entry)) {
                        extracted = extract(input, name);
                    }
                    Path prepared = prepareLibraryJar(extracted, name, providedPackages, providedModuleNames);
                    if (prepared != null) mods.add(library(prepared));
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

    private static void collectLoadedLayerPackages(Set<String> packages) {
        collectLayerPackages(ModuleLayer.boot(), packages);
        ModuleLayer ownLayer = RoxyDependencyLocator.class.getModule().getLayer();
        if (ownLayer != null && ownLayer != ModuleLayer.boot()) {
            collectLayerPackages(ownLayer, packages);
        }
    }

    private static void collectLayerPackages(ModuleLayer layer, Set<String> packages) {
        if (layer == null) return;
        for (Module module : layer.modules()) {
            String name = module.getName();
            if (name == null || name.toLowerCase(Locale.ROOT).contains("roxy")) continue;
            for (String pkg : module.getPackages()) {
                packages.add(pkg.replace('.', '/'));
            }
        }
    }

    private static void collectProvided(IModFile mod, Set<String> packages, Set<String> moduleNames) {
        try {
            var secureJar = mod.getSecureJar();
            if (secureJar != null) {
                String name = secureJar.name();
                if (name != null && !name.isBlank()) moduleNames.add(name);
                for (String pkg : secureJar.getPackages()) {
                    packages.add(pkg.replace('.', '/'));
                }
            }
        } catch (RuntimeException ignored) {
        }
        collectProvidedFromPath(mod.getFilePath(), packages, moduleNames);
    }

    private static void collectProvidedFromPath(Path path, Set<String> packages, Set<String> moduleNames) {
        if (path == null || !Files.exists(path)) return;
        try {
            if (Files.isDirectory(path)) {
                try (Stream<Path> files = Files.walk(path)) {
                    files.filter(Files::isRegularFile).forEach(file -> {
                        String rel = normalizeEntry(path.relativize(file).toString());
                        try {
                            if (isModuleInfo(rel)) {
                                collectModuleInfo(Files.readAllBytes(file), packages, moduleNames);
                            } else if (rel.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                                collectManifestModuleName(Files.readAllBytes(file), moduleNames);
                            } else if (rel.endsWith(".class")) {
                                String pkg = classPackageOf(rel);
                                if (pkg != null) packages.add(pkg);
                            }
                        } catch (IOException | RuntimeException ignored) {
                        }
                    });
                }
                Set<String> nestedJarPaths = new HashSet<>();
                Path metadataPath = path.resolve("META-INF/jarjar/metadata.json");
                if (Files.isRegularFile(metadataPath)) {
                    nestedJarPaths.addAll(readJarJarPaths(Files.newInputStream(metadataPath)));
                }
                Path jarJarDir = path.resolve("META-INF/jarjar");
                if (Files.isDirectory(jarJarDir)) {
                    try (Stream<Path> files = Files.walk(jarJarDir)) {
                        files.filter(Files::isRegularFile).forEach(file -> {
                            String rel = normalizeEntry(path.relativize(file).toString());
                            if (rel.toLowerCase(Locale.ROOT).endsWith(".jar")) {
                                nestedJarPaths.add(rel);
                            }
                        });
                    }
                }
                for (String rel : nestedJarPaths) {
                    Path nested = path.resolve(rel);
                    if (!Files.isRegularFile(nested)) continue;
                    try (InputStream nestedStream = Files.newInputStream(nested);
                         ZipInputStream nestedZip = new ZipInputStream(nestedStream)) {
                        collectProvidedFromZipStream(nestedZip, packages, moduleNames, 1);
                    } catch (IOException | RuntimeException ignored) {
                    }
                }
                return;
            }
            if (!Files.isRegularFile(path)) return;
            if (path.getFileSystem().equals(FileSystems.getDefault())) {
                try (ZipFile zip = new ZipFile(path.toFile())) {
                    Set<String> nestedJarEntries = new HashSet<>();
                    ZipEntry metadata = zip.getEntry("META-INF/jarjar/metadata.json");
                    if (metadata != null && !metadata.isDirectory()) {
                        nestedJarEntries.addAll(readJarJarPaths(zip.getInputStream(metadata)));
                    }
                    var entries = zip.entries();
                    while (entries.hasMoreElements()) {
                        ZipEntry entry = entries.nextElement();
                        if (entry.isDirectory()) continue;
                        String name = normalizeEntry(entry.getName());
                        String lower = name.toLowerCase(Locale.ROOT);
                        if (isModuleInfo(name)) {
                            try (InputStream in = zip.getInputStream(entry)) {
                                collectModuleInfo(in.readAllBytes(), packages, moduleNames);
                            } catch (IOException | RuntimeException ignored) {
                            }
                        } else if (name.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                            try (InputStream in = zip.getInputStream(entry)) {
                                collectManifestModuleName(in.readAllBytes(), moduleNames);
                            } catch (IOException | RuntimeException ignored) {
                            }
                        } else if (name.endsWith(".class")) {
                            String pkg = classPackageOf(name);
                            if (pkg != null) packages.add(pkg);
                        } else if (lower.startsWith("meta-inf/jarjar/") && lower.endsWith(".jar")) {
                            nestedJarEntries.add(entry.getName());
                        }
                    }
                    for (String nestedPath : nestedJarEntries) {
                        ZipEntry nestedEntry = zip.getEntry(nestedPath);
                        if (nestedEntry == null || nestedEntry.isDirectory()) continue;
                        try (InputStream nestedStream = zip.getInputStream(nestedEntry);
                             ZipInputStream nestedZip = new ZipInputStream(nestedStream)) {
                            collectProvidedFromZipStream(nestedZip, packages, moduleNames, 1);
                        } catch (IOException | RuntimeException ignored) {
                        }
                    }
                }
            } else {
                try (InputStream stream = Files.newInputStream(path);
                     ZipInputStream zip = new ZipInputStream(stream)) {
                    collectProvidedFromZipStream(zip, packages, moduleNames, 0);
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private static void collectProvidedFromZipStream(
            ZipInputStream zip,
            Set<String> packages,
            Set<String> moduleNames,
            int depth) {
        try {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                String name = normalizeEntry(entry.getName());
                String lower = name.toLowerCase(Locale.ROOT);
                if (isModuleInfo(name)) {
                    collectModuleInfo(zip.readAllBytes(), packages, moduleNames);
                } else if (name.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                    collectManifestModuleName(zip.readAllBytes(), moduleNames);
                } else if (name.endsWith(".class")) {
                    String pkg = classPackageOf(name);
                    if (pkg != null) packages.add(pkg);
                } else if (depth < 4 && lower.startsWith("meta-inf/jarjar/") && lower.endsWith(".jar")) {
                    byte[] bytes = zip.readAllBytes();
                    try (ZipInputStream nested = new ZipInputStream(new ByteArrayInputStream(bytes))) {
                        collectProvidedFromZipStream(nested, packages, moduleNames, depth + 1);
                    } catch (IOException | RuntimeException ignored) {
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private static void collectModuleInfo(byte[] bytes, Set<String> packages, Set<String> moduleNames) {
        try {
            ModuleDescriptor descriptor = ModuleDescriptor.read(ByteBuffer.wrap(bytes));
            String name = descriptor.name();
            if (name != null && !name.isBlank()) moduleNames.add(name);
            for (String pkg : descriptor.packages()) {
                packages.add(pkg.replace('.', '/'));
            }
        } catch (RuntimeException ignored) {
        }
    }

    private static void collectManifestModuleName(byte[] bytes, Set<String> moduleNames) {
        try {
            Manifest manifest = new Manifest(new ByteArrayInputStream(bytes));
            String name = manifest.getMainAttributes().getValue("Automatic-Module-Name");
            if (name != null) {
                String trimmed = name.trim();
                if (!trimmed.isEmpty()) moduleNames.add(trimmed);
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private static Path prepareLibraryJar(
            Path extracted,
            String name,
            Set<String> providedPackages,
            Set<String> providedModuleNames) throws IOException {
        Set<String> jarPackages = new HashSet<>();
        Set<String> jarModuleNames = new HashSet<>();
        boolean hasClass = false;
        try (ZipFile jar = new ZipFile(extracted.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) continue;
                String entryName = normalizeEntry(entry.getName());
                if (isModuleInfo(entryName)) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        collectModuleInfo(in.readAllBytes(), jarPackages, jarModuleNames);
                    }
                } else if (entryName.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        collectManifestModuleName(in.readAllBytes(), jarModuleNames);
                    }
                } else if (entryName.endsWith(".class")) {
                    hasClass = true;
                    String pkg = classPackageOf(entryName);
                    if (pkg != null) jarPackages.add(pkg);
                }
            }
        }
        boolean hasPackageConflict = jarPackages.stream().anyMatch(providedPackages::contains);
        boolean hasModuleConflict = jarModuleNames.stream().anyMatch(providedModuleNames::contains);
        if (!hasPackageConflict && !hasModuleConflict) {
            providedPackages.addAll(jarPackages);
            providedModuleNames.addAll(jarModuleNames);
            return extracted;
        }
        if (!hasClass && (hasPackageConflict || hasModuleConflict)) {
            try {
                Files.deleteIfExists(extracted);
            } catch (IOException ignored) {
            }
            return null;
        }
        Path filtered = Files.createTempFile("roxy-jij-filtered-", "-" + name);
        filtered.toFile().deleteOnExit();
        boolean completed = false;
        boolean wroteClass = false;
        boolean wroteNative = false;
        Set<String> keptPackages = new HashSet<>();
        try (ZipFile jar = new ZipFile(extracted.toFile());
             ZipOutputStream writer = new ZipOutputStream(Files.newOutputStream(filtered))) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                ZipEntry source = entries.nextElement();
                if (source.isDirectory()) continue;
                String entryName = normalizeEntry(source.getName());
                String lower = entryName.toLowerCase(Locale.ROOT);
                if (isModuleInfo(entryName)
                        || entryName.equalsIgnoreCase("META-INF/INDEX.LIST")
                        || isSignatureEntry(lower)) {
                    continue;
                }
                if (entryName.endsWith(".class")) {
                    String pkg = classPackageOf(entryName);
                    if (pkg != null && providedPackages.contains(pkg)) continue;
                    wroteClass = true;
                    if (pkg != null) keptPackages.add(pkg);
                }
                if (isNativeEntry(lower)) wroteNative = true;
                ZipEntry target = new ZipEntry(entryName);
                if (source.getTime() >= 0) target.setTime(source.getTime());
                writer.putNextEntry(target);
                try (InputStream content = jar.getInputStream(source)) {
                    if (entryName.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                        Manifest manifest = new Manifest(content);
                        manifest.getMainAttributes().remove(new Attributes.Name("Automatic-Module-Name"));
                        manifest.getMainAttributes().remove(new Attributes.Name("Sealed"));
                        manifest.write(writer);
                    } else {
                        content.transferTo(writer);
                    }
                }
                writer.closeEntry();
            }
            completed = true;
        } finally {
            try {
                Files.deleteIfExists(extracted);
            } catch (IOException ignored) {
            }
            if (!completed || (!wroteClass && !wroteNative)) {
                try {
                    Files.deleteIfExists(filtered);
                } catch (IOException ignored) {
                }
            }
        }
        if (!wroteClass && !wroteNative) return null;
        providedPackages.addAll(keptPackages);
        return filtered;
    }

    private static Set<String> readJarJarPaths(InputStream input) {
        Set<String> paths = new HashSet<>();
        try (InputStream stream = input) {
            JsonElement parsed = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            if (parsed == null || !parsed.isJsonObject()) return paths;
            JsonElement jarsElement = parsed.getAsJsonObject().get("jars");
            if (jarsElement == null || !jarsElement.isJsonArray()) return paths;
            for (JsonElement element : jarsElement.getAsJsonArray()) {
                if (!element.isJsonObject()) continue;
                JsonElement pathElement = element.getAsJsonObject().get("path");
                if (pathElement == null || !pathElement.isJsonPrimitive()) continue;
                String normalized = normalizeEntry(pathElement.getAsString());
                if (!normalized.isEmpty()) paths.add(normalized);
            }
        } catch (IOException | RuntimeException ignored) {
        }
        return paths;
    }

    private static String normalizeEntry(String entryName) {
        String normalized = entryName.replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private static boolean isModuleInfo(String entryName) {
        String normalized = normalizeEntry(entryName);
        if (normalized.equalsIgnoreCase("module-info.class")) return true;
        if (!normalized.regionMatches(true, 0, "META-INF/versions/", 0, 18)) return false;
        String rest = normalized.substring(18);
        int slash = rest.indexOf('/');
        return slash > 0 && rest.substring(slash + 1).equalsIgnoreCase("module-info.class");
    }

    private static boolean isNativeEntry(String lowerEntryName) {
        return lowerEntryName.endsWith(".dll")
                || lowerEntryName.endsWith(".so")
                || lowerEntryName.endsWith(".dylib")
                || lowerEntryName.endsWith(".jnilib");
    }

    private static boolean isSignatureEntry(String lowerEntryName) {
        if (!lowerEntryName.startsWith("meta-inf/")) return false;
        return lowerEntryName.endsWith(".sf")
                || lowerEntryName.endsWith(".dsa")
                || lowerEntryName.endsWith(".rsa")
                || lowerEntryName.endsWith(".ec");
    }

    private static String classPackageOf(String entryName) {
        String normalized = normalizeEntry(entryName);
        if (!normalized.endsWith(".class")) return null;
        if (normalized.regionMatches(true, 0, "META-INF/versions/", 0, 18)) {
            int slash = normalized.indexOf('/', 18);
            if (slash > 18) normalized = normalized.substring(slash + 1);
        }
        if (normalized.regionMatches(true, 0, "META-INF/", 0, 9)) return null;
        int slash = normalized.lastIndexOf('/');
        return slash > 0 ? normalized.substring(0, slash) : null;
    }

    private static Path remapStubs(Path input, Set<String> excludedPackages) throws IOException {
        RoxyMappings mappings = RoxyMappings.load();
        Path output = Files.createTempFile("roxy-jij-remapped-", "-fabric-stubs.jar");
        output.toFile().deleteOnExit();
        boolean completed = false;
        boolean wroteClass = false;
        try (ZipFile jar = new ZipFile(input.toFile());
             ZipOutputStream writer = new ZipOutputStream(Files.newOutputStream(output))) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                ZipEntry source = entries.nextElement();
                if (source.isDirectory()) continue;
                String name = normalizeEntry(source.getName());
                if (name.endsWith(".class")) {
                    String pkg = classPackageOf(name);
                    if (pkg != null && excludedPackages.contains(pkg)) continue;
                    wroteClass = true;
                }
                ZipEntry target = new ZipEntry(name);
                if (source.getTime() >= 0) target.setTime(source.getTime());
                writer.putNextEntry(target);
                try (InputStream content = jar.getInputStream(source)) {
                    if (name.endsWith(".class")) writer.write(mappings.remapRuntime(content.readAllBytes()));
                    else content.transferTo(writer);
                }
                writer.closeEntry();
            }
            completed = true;
        } finally {
            if (!completed || !wroteClass) {
                try {
                    Files.deleteIfExists(output);
                } catch (IOException ignored) {
                }
            }
        }
        return wroteClass ? output : null;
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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.module.ModuleDescriptor;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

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
        Set<String> providedPackages = new HashSet<>();
        Set<String> providedModuleNames = new HashSet<>();
        collectLoadedLayerPackages(providedPackages);
        List<RelocatedModJars> modsWithJars = new ArrayList<>();

        for (IModFile mod : loadedMods) {
            if (!voxyLoaded && hasModId(mod, "voxy")) voxyLoaded = true;
            Path modPath = mod.getFilePath();
            Path fileNamePath = modPath == null ? null : modPath.getFileName();
            String fileName = fileNamePath == null ? "" : fileNamePath.toString().toLowerCase(Locale.ROOT);
            if (!fileName.startsWith("roxy-patched-voxy-") && !fileName.startsWith("roxy-metadata-")) {
                collectProvided(mod, providedPackages, providedModuleNames);
            }
            if (modPath == null || !Files.exists(modPath)) continue;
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

        if (voxyLoaded && !forgifiedFabricLoader) addFallbackFabricStubs(pipeline, providedPackages);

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
                        String normalizedJar = jarName.replace('\\', '/');
                        String simpleName = normalizedJar.substring(normalizedJar.lastIndexOf('/') + 1);
                        Path prepared = prepareLibraryJar(extracted, simpleName, providedPackages, providedModuleNames);
                        if (prepared == null) continue;
                        IModFile library = IModFile.create(
                                SecureJar.from(JarContents.of(prepared)),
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

    private static void collectLoadedLayerPackages(Set<String> packages) {
        collectLayerPackages(ModuleLayer.boot(), packages);
        ModuleLayer ownLayer = RoxyDependencyLocator.class.getModule().getLayer();
        if (ownLayer != null && ownLayer != ModuleLayer.boot()) {
            collectLayerPackages(ownLayer, packages);
        }
    }

    private static void collectLayerPackages(ModuleLayer layer, Set<String> packages) {
        if (layer == null) return;
        for (Module module : layer.modules()) {
            String name = module.getName();
            if (name == null || name.toLowerCase(Locale.ROOT).contains("roxy")) continue;
            for (String pkg : module.getPackages()) {
                packages.add(pkg.replace('.', '/'));
            }
        }
    }

    private static void collectProvided(IModFile mod, Set<String> packages, Set<String> moduleNames) {
        try {
            var secureJar = mod.getSecureJar();
            if (secureJar != null) {
                var provider = secureJar.moduleDataProvider();
                var descriptor = provider == null ? null : provider.descriptor();
                if (descriptor != null) {
                    String name = descriptor.name();
                    if (name != null && !name.isBlank()) moduleNames.add(name);
                    for (String pkg : descriptor.packages()) {
                        packages.add(pkg.replace('.', '/'));
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        collectProvidedFromPath(mod.getFilePath(), packages, moduleNames);
    }

    private static void collectProvidedFromPath(Path path, Set<String> packages, Set<String> moduleNames) {
        if (path == null || !Files.exists(path)) return;
        try {
            if (Files.isDirectory(path)) {
                try (Stream<Path> files = Files.walk(path)) {
                    files.filter(Files::isRegularFile).forEach(file -> {
                        String rel = normalizeEntry(path.relativize(file).toString());
                        try {
                            if (isModuleInfo(rel)) {
                                collectModuleInfo(Files.readAllBytes(file), packages, moduleNames);
                            } else if (rel.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                                collectManifestModuleName(Files.readAllBytes(file), moduleNames);
                            } else if (rel.endsWith(".class")) {
                                String pkg = classPackageOf(rel);
                                if (pkg != null) packages.add(pkg);
                            }
                        } catch (IOException | RuntimeException ignored) {
                        }
                    });
                }
                Set<String> nestedJarPaths = new HashSet<>();
                Path metadataPath = path.resolve("META-INF/jarjar/metadata.json");
                if (Files.isRegularFile(metadataPath)) {
                    nestedJarPaths.addAll(readJarJarPaths(Files.newInputStream(metadataPath)));
                }
                Path jarJarDir = path.resolve("META-INF/jarjar");
                if (Files.isDirectory(jarJarDir)) {
                    try (Stream<Path> files = Files.walk(jarJarDir)) {
                        files.filter(Files::isRegularFile).forEach(file -> {
                            String rel = normalizeEntry(path.relativize(file).toString());
                            if (rel.toLowerCase(Locale.ROOT).endsWith(".jar")) {
                                nestedJarPaths.add(rel);
                            }
                        });
                    }
                }
                for (String rel : nestedJarPaths) {
                    Path nested = path.resolve(rel);
                    if (!Files.isRegularFile(nested)) continue;
                    try (InputStream nestedStream = Files.newInputStream(nested);
                         ZipInputStream nestedZip = new ZipInputStream(nestedStream)) {
                        collectProvidedFromZipStream(nestedZip, packages, moduleNames, 1);
                    } catch (IOException | RuntimeException ignored) {
                    }
                }
                return;
            }
            if (!Files.isRegularFile(path)) return;
            if (path.getFileSystem().equals(FileSystems.getDefault())) {
                try (ZipFile zip = new ZipFile(path.toFile())) {
                    Set<String> nestedJarEntries = new HashSet<>();
                    ZipEntry metadata = zip.getEntry("META-INF/jarjar/metadata.json");
                    if (metadata != null && !metadata.isDirectory()) {
                        nestedJarEntries.addAll(readJarJarPaths(zip.getInputStream(metadata)));
                    }
                    Enumeration<? extends ZipEntry> entries = zip.entries();
                    while (entries.hasMoreElements()) {
                        ZipEntry entry = entries.nextElement();
                        if (entry.isDirectory()) continue;
                        String name = normalizeEntry(entry.getName());
                        String lower = name.toLowerCase(Locale.ROOT);
                        if (isModuleInfo(name)) {
                            try (InputStream in = zip.getInputStream(entry)) {
                                collectModuleInfo(in.readAllBytes(), packages, moduleNames);
                            } catch (IOException | RuntimeException ignored) {
                            }
                        } else if (name.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                            try (InputStream in = zip.getInputStream(entry)) {
                                collectManifestModuleName(in.readAllBytes(), moduleNames);
                            } catch (IOException | RuntimeException ignored) {
                            }
                        } else if (name.endsWith(".class")) {
                            String pkg = classPackageOf(name);
                            if (pkg != null) packages.add(pkg);
                        } else if (lower.startsWith("meta-inf/jarjar/") && lower.endsWith(".jar")) {
                            nestedJarEntries.add(entry.getName());
                        }
                    }
                    for (String nestedPath : nestedJarEntries) {
                        ZipEntry nestedEntry = zip.getEntry(nestedPath);
                        if (nestedEntry == null || nestedEntry.isDirectory()) continue;
                        try (InputStream nestedStream = zip.getInputStream(nestedEntry);
                             ZipInputStream nestedZip = new ZipInputStream(nestedStream)) {
                            collectProvidedFromZipStream(nestedZip, packages, moduleNames, 1);
                        } catch (IOException | RuntimeException ignored) {
                        }
                    }
                }
            } else {
                try (InputStream stream = Files.newInputStream(path);
                     ZipInputStream zip = new ZipInputStream(stream)) {
                    collectProvidedFromZipStream(zip, packages, moduleNames, 0);
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private static void collectProvidedFromZipStream(
            ZipInputStream zip,
            Set<String> packages,
            Set<String> moduleNames,
            int depth) {
        try {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                String name = normalizeEntry(entry.getName());
                String lower = name.toLowerCase(Locale.ROOT);
                if (isModuleInfo(name)) {
                    collectModuleInfo(zip.readAllBytes(), packages, moduleNames);
                } else if (name.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                    collectManifestModuleName(zip.readAllBytes(), moduleNames);
                } else if (name.endsWith(".class")) {
                    String pkg = classPackageOf(name);
                    if (pkg != null) packages.add(pkg);
                } else if (depth < 4 && lower.startsWith("meta-inf/jarjar/") && lower.endsWith(".jar")) {
                    byte[] bytes = zip.readAllBytes();
                    try (ZipInputStream nested = new ZipInputStream(new ByteArrayInputStream(bytes))) {
                        collectProvidedFromZipStream(nested, packages, moduleNames, depth + 1);
                    } catch (IOException | RuntimeException ignored) {
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private static void collectModuleInfo(byte[] bytes, Set<String> packages, Set<String> moduleNames) {
        try {
            ModuleDescriptor descriptor = ModuleDescriptor.read(ByteBuffer.wrap(bytes));
            String name = descriptor.name();
            if (name != null && !name.isBlank()) moduleNames.add(name);
            for (String pkg : descriptor.packages()) {
                packages.add(pkg.replace('.', '/'));
            }
        } catch (RuntimeException ignored) {
        }
    }

    private static void collectManifestModuleName(byte[] bytes, Set<String> moduleNames) {
        try {
            Manifest manifest = new Manifest(new ByteArrayInputStream(bytes));
            String name = manifest.getMainAttributes().getValue("Automatic-Module-Name");
            if (name != null) {
                String trimmed = name.trim();
                if (!trimmed.isEmpty()) moduleNames.add(trimmed);
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private static Path prepareLibraryJar(
            Path extracted,
            String name,
            Set<String> providedPackages,
            Set<String> providedModuleNames) throws IOException {
        Set<String> jarPackages = new HashSet<>();
        Set<String> jarModuleNames = new HashSet<>();
        boolean hasClass = false;
        try (ZipFile jar = new ZipFile(extracted.toFile())) {
            Enumeration<? extends ZipEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) continue;
                String entryName = normalizeEntry(entry.getName());
                if (isModuleInfo(entryName)) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        collectModuleInfo(in.readAllBytes(), jarPackages, jarModuleNames);
                    }
                } else if (entryName.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        collectManifestModuleName(in.readAllBytes(), jarModuleNames);
                    }
                } else if (entryName.endsWith(".class")) {
                    hasClass = true;
                    String pkg = classPackageOf(entryName);
                    if (pkg != null) jarPackages.add(pkg);
                }
            }
        }
        boolean hasPackageConflict = jarPackages.stream().anyMatch(providedPackages::contains);
        boolean hasModuleConflict = jarModuleNames.stream().anyMatch(providedModuleNames::contains);
        if (!hasPackageConflict && !hasModuleConflict) {
            providedPackages.addAll(jarPackages);
            providedModuleNames.addAll(jarModuleNames);
            return extracted;
        }
        if (!hasClass && (hasPackageConflict || hasModuleConflict)) {
            try {
                Files.deleteIfExists(extracted);
            } catch (IOException ignored) {
            }
            return null;
        }
        Path filtered = Files.createTempFile("roxy-jij-filtered-", "-" + name);
        filtered.toFile().deleteOnExit();
        boolean completed = false;
        boolean wroteClass = false;
        boolean wroteNative = false;
        Set<String> keptPackages = new HashSet<>();
        try (ZipFile jar = new ZipFile(extracted.toFile());
             ZipOutputStream writer = new ZipOutputStream(Files.newOutputStream(filtered))) {
            Enumeration<? extends ZipEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                ZipEntry source = entries.nextElement();
                if (source.isDirectory()) continue;
                String entryName = normalizeEntry(source.getName());
                String lower = entryName.toLowerCase(Locale.ROOT);
                if (isModuleInfo(entryName)
                        || entryName.equalsIgnoreCase("META-INF/INDEX.LIST")
                        || isSignatureEntry(lower)) {
                    continue;
                }
                if (entryName.endsWith(".class")) {
                    String pkg = classPackageOf(entryName);
                    if (pkg != null && providedPackages.contains(pkg)) continue;
                    wroteClass = true;
                    if (pkg != null) keptPackages.add(pkg);
                }
                if (isNativeEntry(lower)) wroteNative = true;
                ZipEntry target = new ZipEntry(entryName);
                if (source.getTime() >= 0) target.setTime(source.getTime());
                writer.putNextEntry(target);
                try (InputStream content = jar.getInputStream(source)) {
                    if (entryName.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                        Manifest manifest = new Manifest(content);
                        manifest.getMainAttributes().remove(new Attributes.Name("Automatic-Module-Name"));
                        manifest.getMainAttributes().remove(new Attributes.Name("Sealed"));
                        manifest.write(writer);
                    } else {
                        content.transferTo(writer);
                    }
                }
                writer.closeEntry();
            }
            completed = true;
        } finally {
            try {
                Files.deleteIfExists(extracted);
            } catch (IOException ignored) {
            }
            if (!completed || (!wroteClass && !wroteNative)) {
                try {
                    Files.deleteIfExists(filtered);
                } catch (IOException ignored) {
                }
            }
        }
        if (!wroteClass && !wroteNative) return null;
        providedPackages.addAll(keptPackages);
        return filtered;
    }

    private static Set<String> readJarJarPaths(InputStream input) {
        Set<String> paths = new HashSet<>();
        try (InputStream stream = input) {
            JsonElement parsed = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            if (parsed == null || !parsed.isJsonObject()) return paths;
            JsonElement jarsElement = parsed.getAsJsonObject().get("jars");
            if (jarsElement == null || !jarsElement.isJsonArray()) return paths;
            for (JsonElement element : jarsElement.getAsJsonArray()) {
                if (!element.isJsonObject()) continue;
                JsonElement pathElement = element.getAsJsonObject().get("path");
                if (pathElement == null || !pathElement.isJsonPrimitive()) continue;
                String normalized = normalizeEntry(pathElement.getAsString());
                if (!normalized.isEmpty()) paths.add(normalized);
            }
        } catch (IOException | RuntimeException ignored) {
        }
        return paths;
    }

    private static String normalizeEntry(String entryName) {
        String normalized = entryName.replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private static boolean isModuleInfo(String entryName) {
        String normalized = normalizeEntry(entryName);
        if (normalized.equalsIgnoreCase("module-info.class")) return true;
        if (!normalized.regionMatches(true, 0, "META-INF/versions/", 0, 18)) return false;
        String rest = normalized.substring(18);
        int slash = rest.indexOf('/');
        return slash > 0 && rest.substring(slash + 1).equalsIgnoreCase("module-info.class");
    }

    private static boolean isNativeEntry(String lowerEntryName) {
        return lowerEntryName.endsWith(".dll")
                || lowerEntryName.endsWith(".so")
                || lowerEntryName.endsWith(".dylib")
                || lowerEntryName.endsWith(".jnilib");
    }

    private static boolean isSignatureEntry(String lowerEntryName) {
        if (!lowerEntryName.startsWith("meta-inf/")) return false;
        return lowerEntryName.endsWith(".sf")
                || lowerEntryName.endsWith(".dsa")
                || lowerEntryName.endsWith(".rsa")
                || lowerEntryName.endsWith(".ec");
    }

    private static String classPackageOf(String entryName) {
        String normalized = normalizeEntry(entryName);
        if (!normalized.endsWith(".class")) return null;
        if (normalized.regionMatches(true, 0, "META-INF/versions/", 0, 18)) {
            int slash = normalized.indexOf('/', 18);
            if (slash > 18) normalized = normalized.substring(slash + 1);
        }
        if (normalized.regionMatches(true, 0, "META-INF/", 0, 9)) return null;
        int slash = normalized.lastIndexOf('/');
        return slash > 0 ? normalized.substring(0, slash) : null;
    }

    private static Path prepareFallbackFabricStubs(Set<String> excludedPackages) throws IOException {
        try (InputStream input = RoxyDependencyLocator.class.getResourceAsStream("/" + FABRIC_STUBS)) {
            if (input == null) {
                System.err.println("[Roxy] Fabric Loader API is unavailable and the bundled fallback stubs could not be found.");
                return null;
            }
            Path extracted = Files.createTempFile("roxy-fabric-stubs-", ".jar");
            extracted.toFile().deleteOnExit();
            boolean completed = false;
            boolean wroteClass = false;
            try (ZipInputStream reader = new ZipInputStream(input);
                 ZipOutputStream writer = new ZipOutputStream(Files.newOutputStream(extracted))) {
                ZipEntry source;
                while ((source = reader.getNextEntry()) != null) {
                    if (source.isDirectory()) continue;
                    String name = normalizeEntry(source.getName());
                    if (name.endsWith(".class")) {
                        String pkg = classPackageOf(name);
                        if (pkg != null && excludedPackages.contains(pkg)) continue;
                        wroteClass = true;
                    }
                    ZipEntry target = new ZipEntry(name);
                    if (source.getTime() >= 0) target.setTime(source.getTime());
                    writer.putNextEntry(target);
                    reader.transferTo(writer);
                    writer.closeEntry();
                }
                completed = true;
            } finally {
                if (!completed || !wroteClass) {
                    try {
                        Files.deleteIfExists(extracted);
                    } catch (IOException ignored) {
                    }
                }
            }
            return wroteClass ? extracted : null;
        }
    }

    private static void addFallbackFabricStubs(IDiscoveryPipeline pipeline, Set<String> excludedPackages) {
        Path extracted = null;
        try {
            extracted = prepareFallbackFabricStubs(excludedPackages);
            if (extracted == null) return;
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
