package net.rasanovum.roxy.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class RoxyVoxyLocator {
    public static final String VOXY_MODRINTH_URL = "https://modrinth.com/mod/voxy/version/H3w2nVdU";
    public static final String VOXY_JAR_PROPERTY = "roxy.voxyJar";

    private RoxyVoxyLocator() {
    }

    public static Path primaryRoxyModsDir(Path gameDir) {
        return gameDir.resolve("mods").resolve("roxy").toAbsolutePath().normalize();
    }

    public static Path ensureRoxyModsDir(Path gameDir) {
        Path dir = primaryRoxyModsDir(gameDir);
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    public static DiscoveryResult locate(Path gameDir) {
        Path roxyModsDir = ensureRoxyModsDir(gameDir);
        String explicit = System.getProperty(VOXY_JAR_PROPERTY);
        if (explicit != null && !explicit.isBlank()) {
            try {
                Path candidate = Path.of(explicit).toAbsolutePath().normalize();
                if (Files.isRegularFile(candidate)) {
                    Inspection inspection = inspect(candidate);
                    if (inspection.status() == InspectionStatus.VALID) {
                        return new DiscoveryResult(DiscoveryStatus.FOUND, candidate, inspection.descriptor(), roxyModsDir);
                    }
                    if (inspection.status() == InspectionStatus.UNSUPPORTED_MC_26_1_2) {
                        return new DiscoveryResult(DiscoveryStatus.UNSUPPORTED_MC_26_1_2, candidate, inspection.descriptor(), roxyModsDir);
                    }
                }
            } catch (InvalidPathException ignored) {
            }
        }

        List<Path> searchDirs = List.of(
                roxyModsDir,
                gameDir.resolve("roxy").toAbsolutePath().normalize()
        );
        DiscoveryResult unsupportedMatch = null;
        for (Path dir : searchDirs) {
            if (!Files.isDirectory(dir)) continue;
            List<Path> jars = listCandidateJars(dir);
            for (Path jar : jars) {
                Inspection inspection = inspect(jar);
                if (inspection.status() == InspectionStatus.VALID) {
                    return new DiscoveryResult(DiscoveryStatus.FOUND, jar, inspection.descriptor(), roxyModsDir);
                }
                if (inspection.status() == InspectionStatus.UNSUPPORTED_MC_26_1_2 && unsupportedMatch == null) {
                    unsupportedMatch = new DiscoveryResult(DiscoveryStatus.UNSUPPORTED_MC_26_1_2, jar, inspection.descriptor(), roxyModsDir);
                }
            }
        }
        if (unsupportedMatch != null) return unsupportedMatch;
        return new DiscoveryResult(DiscoveryStatus.MISSING, null, null, roxyModsDir);
    }

    public static InstallResult installDroppedJar(Path droppedFile, Path roxyModsDir) {
        if (droppedFile == null || !Files.isRegularFile(droppedFile)) {
            return new InstallResult(InstallStatus.INVALID_FILE, null, "Not a file");
        }
        Inspection inspection = inspect(droppedFile);
        if (inspection.status() == InspectionStatus.UNSUPPORTED_MC_26_1_2) {
            return new InstallResult(InstallStatus.UNSUPPORTED_MC_26_1_2, null, "Voxy for Minecraft 26.1.2 is not supported");
        }
        if (inspection.status() != InspectionStatus.VALID) {
            return new InstallResult(InstallStatus.NOT_VOXY, null, "File is not a valid Voxy jar");
        }
        try {
            Files.createDirectories(roxyModsDir);
            Path fileName = droppedFile.getFileName();
            String targetName = fileName == null ? "voxy.jar" : fileName.toString();
            Path destination = roxyModsDir.resolve(targetName).toAbsolutePath().normalize();
            if (!destination.equals(droppedFile.toAbsolutePath().normalize())) {
                Files.copy(droppedFile, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return new InstallResult(InstallStatus.INSTALLED, destination, targetName);
        } catch (IOException exception) {
            return new InstallResult(InstallStatus.IO_ERROR, null, exception.getMessage());
        }
    }

    public static Inspection inspect(Path jarPath) {
        if (jarPath == null || !Files.isRegularFile(jarPath)) {
            return new Inspection(InspectionStatus.INVALID_ARCHIVE, null);
        }
        Path fileNamePath = jarPath.getFileName();
        String fileName = fileNamePath == null ? "" : fileNamePath.toString().toLowerCase(Locale.ROOT);
        if (!fileName.endsWith(".jar") || fileName.startsWith("roxy-patched-voxy-")) {
            return new Inspection(InspectionStatus.NOT_VOXY, null);
        }
        try (ZipFile zip = new ZipFile(jarPath.toFile())) {
            ZipEntry entry = zip.getEntry("fabric.mod.json");
            if (entry == null) return new Inspection(InspectionStatus.NOT_VOXY, null);
            String rawJson;
            try (InputStream input = zip.getInputStream(entry)) {
                rawJson = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
            JsonElement parsed = JsonParser.parseString(rawJson);
            if (!parsed.isJsonObject()) return new Inspection(InspectionStatus.NOT_VOXY, null);
            JsonObject metadata = parsed.getAsJsonObject();
            String id = string(metadata, "id", null);
            if (!"voxy".equals(id)) return new Inspection(InspectionStatus.NOT_VOXY, null);

            if (targetsMinecraft2612(metadata)) {
                return new Inspection(InspectionStatus.UNSUPPORTED_MC_26_1_2, parseDescriptor(metadata, rawJson, ""));
            }
            VoxyModDescriptor descriptor = parseDescriptor(metadata, rawJson, sha256Hex(jarPath));
            return new Inspection(InspectionStatus.VALID, descriptor);
        } catch (IOException | RuntimeException ignored) {
            return new Inspection(InspectionStatus.INVALID_ARCHIVE, null);
        }
    }

    private static List<Path> listCandidateJars(Path dir) {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> {
                        Path fn = path.getFileName();
                        if (fn == null) return false;
                        String lower = fn.toString().toLowerCase(Locale.ROOT);
                        return lower.endsWith(".jar") && !lower.startsWith("roxy-patched-voxy-");
                    })
                    .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();
        } catch (IOException ignored) {
            return List.of();
        }
    }

    private static VoxyModDescriptor parseDescriptor(JsonObject metadata, String rawJson, String sha256) {
        String id = string(metadata, "id", "voxy");
        String version = string(metadata, "version", "0.0.0");
        String name = string(metadata, "name", "Voxy");
        String description = string(metadata, "description", "");
        String license = string(metadata, "license", "All-Rights-Reserved");
        String icon = string(metadata, "icon", "assets/voxy/icon.png");
        String commit = readCommit(metadata);
        List<String> authors = readAuthors(metadata);
        List<String> nestedJars = readNestedJars(metadata);
        List<String> mixinConfigs = readMixinConfigs(metadata);
        return new VoxyModDescriptor(
                id,
                version,
                name,
                description,
                license,
                icon,
                commit,
                List.copyOf(authors),
                List.copyOf(nestedJars),
                List.copyOf(mixinConfigs),
                rawJson,
                sha256
        );
    }

    private static boolean targetsMinecraft2612(JsonObject metadata) {
        JsonObject depends = object(metadata, "depends");
        if (depends == null) return false;
        JsonElement minecraft = depends.get("minecraft");
        if (minecraft == null) return false;
        if (!minecraft.isJsonArray()) return isMinecraft2612Requirement(minecraft);
        JsonArray requirements = minecraft.getAsJsonArray();
        if (requirements.size() == 0) return false;
        for (JsonElement element : requirements) {
            if (!isMinecraft2612Requirement(element)) return false;
        }
        return true;
    }

    private static boolean isMinecraft2612Requirement(JsonElement requirement) {
        if (!requirement.isJsonPrimitive() || !requirement.getAsJsonPrimitive().isString()) return false;
        String value = requirement.getAsString().trim();
        return value.equals("26.1.2")
                || value.equals("=26.1.2")
                || value.equals("~26.1.2")
                || value.equals("^26.1.2")
                || value.equals(">=26.1.2")
                || value.startsWith("26.1.")
                || value.startsWith("=26.1.")
                || value.startsWith("~26.1.")
                || value.startsWith("^26.1.")
                || value.startsWith(">=26.1.");
    }

    private static String readCommit(JsonObject metadata) {
        JsonObject custom = object(metadata, "custom");
        if (custom != null) {
            String commit = string(custom, "commit", null);
            if (commit != null && !commit.isBlank()) return commit;
        }
        return "roxycompat0000000000000000000000000000000";
    }

    private static List<String> readAuthors(JsonObject metadata) {
        List<String> authors = new ArrayList<>();
        JsonElement element = metadata.get("authors");
        if (element == null || !element.isJsonArray()) return authors;
        for (JsonElement author : element.getAsJsonArray()) {
            if (author.isJsonPrimitive()) {
                authors.add(author.getAsString());
            } else if (author.isJsonObject()) {
                JsonElement name = author.getAsJsonObject().get("name");
                if (name != null && name.isJsonPrimitive()) {
                    authors.add(name.getAsString());
                }
            }
        }
        return authors;
    }

    private static List<String> readNestedJars(JsonObject metadata) {
        List<String> result = new ArrayList<>();
        JsonElement element = metadata.get("jars");
        if (element == null || !element.isJsonArray()) return result;
        for (JsonElement entry : element.getAsJsonArray()) {
            if (!entry.isJsonObject()) continue;
            String file = string(entry.getAsJsonObject(), "file", null);
            if (file != null && !file.isBlank()) result.add(file);
        }
        return result;
    }

    private static List<String> readMixinConfigs(JsonObject metadata) {
        List<String> result = new ArrayList<>();
        JsonElement element = metadata.get("mixins");
        if (element == null || !element.isJsonArray()) return result;
        for (JsonElement entry : element.getAsJsonArray()) {
            if (entry.isJsonPrimitive()) {
                result.add(entry.getAsString());
            } else if (entry.isJsonObject()) {
                String config = string(entry.getAsJsonObject(), "config", null);
                if (config != null && !config.isBlank()) result.add(config);
            }
        }
        return result;
    }

    private static JsonObject object(JsonObject object, String key) {
        JsonElement element = object.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static String string(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive()) return fallback;
        String value = element.getAsString();
        return value.startsWith("$") ? fallback : value;
    }

    public static String sha256Hex(Path file) throws IOException {
        MessageDigest digest = sha256();
        byte[] buffer = new byte[65536];
        try (InputStream input = Files.newInputStream(file)) {
            int read;
            while ((read = input.read(buffer)) >= 0) {
                if (read > 0) digest.update(buffer, 0, read);
            }
        }
        return toHex(digest.digest());
    }

    public static String sha256Hex(String value) {
        MessageDigest digest = sha256();
        digest.update(value.getBytes(StandardCharsets.UTF_8));
        return toHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >>> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    public enum DiscoveryStatus {
        FOUND,
        MISSING,
        UNSUPPORTED_MC_26_1_2
    }

    public enum InspectionStatus {
        VALID,
        NOT_VOXY,
        UNSUPPORTED_MC_26_1_2,
        INVALID_ARCHIVE
    }

    public enum InstallStatus {
        INSTALLED,
        NOT_VOXY,
        UNSUPPORTED_MC_26_1_2,
        INVALID_FILE,
        IO_ERROR
    }

    public record Inspection(InspectionStatus status, VoxyModDescriptor descriptor) {
    }

    public record DiscoveryResult(
            DiscoveryStatus status,
            Path voxyJar,
            VoxyModDescriptor descriptor,
            Path roxyModsDir
    ) {
    }

    public record InstallResult(InstallStatus status, Path destination, String detail) {
    }

    public record VoxyModDescriptor(
            String id,
            String version,
            String name,
            String description,
            String license,
            String icon,
            String commit,
            List<String> authors,
            List<String> nestedJars,
            List<String> mixinConfigs,
            String rawFabricModJson,
            String sha256
    ) {
    }
}
