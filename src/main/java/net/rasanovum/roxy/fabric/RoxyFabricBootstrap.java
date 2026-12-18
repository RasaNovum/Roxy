package net.rasanovum.roxy.fabric;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import net.rasanovum.rosetta.loaders.Platform;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxy.core.RoxyBytecodePipeline;
import net.rasanovum.roxy.core.RoxyMappings;
import net.rasanovum.roxy.core.RoxyPlatform;
import net.rasanovum.roxy.core.RoxyTargetProfile;
import net.rasanovum.roxy.core.RoxyVoxyLocator;
import net.rasanovum.roxy.core.RoxyVoxyPatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class RoxyFabricBootstrap {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String SODIUM_FOG_STORAGE = "net/caffeinemc/mods/sodium/client/util/FogStorage.class";
    private static final String C2ME_OPENCL_MARKER = "com/ishland/c2me/opts/accel/opencl/";
    private static volatile boolean prepared;

    private RoxyFabricBootstrap() {
    }

    public static synchronized void prepare() {
        if (prepared) return;
        prepared = true;

        FabricLoader loader = FabricLoader.getInstance();
        Platform platform = Platform.INSTANCE;
        String mcVersion = RoxyFabricTarget.mcVersion();
        Path gameDir = loader.getGameDir().toAbsolutePath().normalize();
        Path roxyModsDir = RoxyVoxyLocator.ensureRoxyModsDir(gameDir);
        RoxyBootstrapState.markSearching(roxyModsDir);

        try {
            String runtimeNamespace = loader.getMappingResolver().getCurrentRuntimeNamespace();
            RoxyTargetProfile profile = RoxyFabricTarget.targetProfile(runtimeNamespace);
            RoxyMappings mappings = RoxyMappings.loadFabric(mcVersion, RoxyFabricBootstrap.class.getClassLoader());
            RoxyPlatform.configure(loader.getConfigDir(), platform::isModLoaded, mappings, profile.outputsIntermediary());

            RoxyVoxyLocator.DiscoveryResult discovery = RoxyVoxyLocator.locate(gameDir);
            if (discovery.status() == RoxyVoxyLocator.DiscoveryStatus.MISSING) {
                RoxyBootstrapState.markMissing(roxyModsDir);
                LOGGER.warn("Roxy did not find a Voxy jar in {}. Place voxy-0.2.16-beta+1.21.11.jar there (not in mods/).", roxyModsDir);
                return;
            }
            if (discovery.status() == RoxyVoxyLocator.DiscoveryStatus.UNSUPPORTED_MC_26_1_2) {
                RoxyBootstrapState.markUnsupported2612(discovery.voxyJar(), roxyModsDir);
                LOGGER.error("Roxy skipped unsupported Minecraft 26.1.2 Voxy jar: {}. Use Voxy 0.2.16-beta for 1.21.11 ({}).",
                        discovery.voxyJar().getFileName(), RoxyVoxyLocator.VOXY_MODRINTH_URL);
                return;
            }

            RoxyBytecodePipeline pipeline = buildPipeline(profile, mappings);

            String roxyVersion = loader.getModContainer("roxy")
                    .map(c -> c.getMetadata().getVersion().getFriendlyString())
                    .orElse("dev");
            Path cacheDir = gameDir.resolve(".fabric").resolve("roxy-cache");

            boolean iris = platform.isModLoaded("iris");
            boolean fogStorage = isResourcePresent(SODIUM_FOG_STORAGE);
            boolean nvidium = platform.isModLoaded("nvidium") || platform.isModLoaded("acedium");
            boolean flashback = platform.isModLoaded("flashback");
            boolean chunky = platform.isModLoaded("chunky");
            boolean c2meOpenCl = isC2meOpenClLoaded(platform);

            RoxyVoxyPatcher.PatchRequest request = new RoxyVoxyPatcher.PatchRequest(
                    discovery.voxyJar(),
                    discovery.descriptor(),
                    cacheDir,
                    roxyVersion,
                    profile,
                    pipeline,
                    RoxyFabricTarget.cacheFingerprint(),
                    iris,
                    fogStorage,
                    nvidium,
                    flashback,
                    chunky,
                    c2meOpenCl
            );
            RoxyVoxyPatcher.PatchedVoxyBundle bundle = RoxyVoxyPatcher.patchOrLoadCached(request);

            FabricLauncherBase.getLauncher().addToClassPath(bundle.patchedJar());
            for (Path library : bundle.libraryJars()) {
                FabricLauncherBase.getLauncher().addToClassPath(library);
            }

            RoxyVoxyContainerAccess.install(bundle);
            RoxyBootstrapState.markPatched(discovery.voxyJar(), roxyModsDir, bundle);

            LOGGER.info("Roxy prepared Voxy {} ({}) with {} libraries on Fabric {} ({})",
                    bundle.descriptor().version(),
                    bundle.cacheHit() ? "cache hit" : "patched",
                    bundle.libraryJars().size(),
                    mcVersion,
                    runtimeNamespace);
        } catch (Throwable throwable) {
            RoxyBootstrapState.markFailed(throwable);
            LOGGER.error("Roxy failed to bootstrap Voxy on Fabric {}", mcVersion, throwable);
            throw new IllegalStateException("Roxy failed to bootstrap Voxy", throwable);
        }
    }

    public static List<String> voxyMixins(String mixinPackage) {
        prepare();
        RoxyVoxyPatcher.PatchedVoxyBundle bundle = RoxyBootstrapState.bundle();
        if (bundle == null || mixinPackage == null || mixinPackage.isEmpty()) {
            return List.of();
        }
        String normalizedPackage = normalizePackage(mixinPackage);
        boolean clientSide = Platform.INSTANCE.isClientSide();
        List<String> configNames = new ArrayList<>(bundle.commonMixinConfigs());
        if (clientSide) {
            configNames.addAll(bundle.clientMixinConfigs());
        }
        Set<String> mixins = new LinkedHashSet<>();
        try (ZipFile zip = new ZipFile(bundle.patchedJar().toFile())) {
            for (String configName : configNames) {
                ZipEntry entry = zip.getEntry(configName);
                if (entry == null) {
                    continue;
                }
                try (InputStream input = zip.getInputStream(entry)) {
                    String content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                    JsonObject json = JsonParser.parseString(content).getAsJsonObject();
                    JsonElement pkgElement = json.get("package");
                    if (pkgElement == null || !pkgElement.isJsonPrimitive()) {
                        continue;
                    }
                    if (!normalizedPackage.equals(normalizePackage(pkgElement.getAsString()))) {
                        continue;
                    }
                    collectMixinArray(json.get("mixins"), mixins);
                    if (clientSide) {
                        collectMixinArray(json.get("client"), mixins);
                    } else {
                        collectMixinArray(json.get("server"), mixins);
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to read Voxy mixin configuration for " + normalizedPackage, exception);
        }
        if (!mixins.isEmpty()) {
            LOGGER.info("Roxy registered {} Voxy mixins for {}", mixins.size(), normalizedPackage);
        }
        return List.copyOf(mixins);
    }

    private static String normalizePackage(String mixinPackage) {
        String trimmed = mixinPackage.trim();
        while (trimmed.endsWith(".")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static void collectMixinArray(JsonElement element, Set<String> out) {
        if (element == null || !element.isJsonArray()) {
            return;
        }
        for (JsonElement item : element.getAsJsonArray()) {
            if (item != null && item.isJsonPrimitive()) {
                String mixin = item.getAsString();
                if (!mixin.isEmpty()) {
                    out.add(mixin);
                }
            }
        }
    }

    public static RoxyBytecodePipeline buildPipeline(RoxyTargetProfile profile, RoxyMappings mappings) {
        RoxyBytecodePipeline.Builder builder = RoxyBytecodePipeline.builder(profile, mappings);
        RoxyVoxyPatches.register(builder);
        return builder.build();
    }

    private static boolean isResourcePresent(String resourcePath) {
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        if (context != null && context.getResource(resourcePath) != null) return true;
        return RoxyFabricBootstrap.class.getClassLoader().getResource(resourcePath) != null;
    }

    private static boolean isC2meOpenClLoaded(Platform platform) {
        if (platform.isModLoaded("c2me-opts-accel-opencl") || platform.isModLoaded("c2me_opts_accel_opencl")) return true;
        return isResourcePresent(C2ME_OPENCL_MARKER + "OpenCLModule.class");
    }
}
