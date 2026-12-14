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

public final class RoxyDependencyLocator extends AbstractJarFileDependencyLocator {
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
                    if (lower.startsWith("mixinextras-fabric-") || (c2meOpenCl && lower.startsWith("lwjgl-zstd-"))) continue;
                    ZipEntry entry = zip.getEntry("META-INF/roxy-jars/" + name);
                    if (entry == null) throw new IOException("Missing Voxy library " + original);
                    try (InputStream input = zip.getInputStream(entry)) {
                        mods.add(library(extract(input, name)));
                    }
                }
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
        } catch (IOException exception) {
            throw new IllegalStateException("Roxy: unable to inspect " + path, exception);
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

    private static Path extract(InputStream input, String name) throws IOException {
        Path output = Files.createTempFile("roxy-jij-", "-" + name);
        output.toFile().deleteOnExit();
        Files.copy(input, output, StandardCopyOption.REPLACE_EXISTING);
        return output;
    }
}




