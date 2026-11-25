package net.rasanovum.roxy.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxy.core.RoxyBytecodePipeline;
import net.rasanovum.roxy.core.RoxyMappings;
import net.rasanovum.roxy.core.RoxyPlatform;
import net.rasanovum.roxy.core.RoxyTargetProfile;
import net.rasanovum.roxy.core.RoxyVoxyLocator;
import net.rasanovum.roxy.core.RoxyVoxyPatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixins;

import java.nio.file.Path;

public final class RoxyFabricBootstrap {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String SODIUM_FOG_STORAGE = "net/caffeinemc/mods/sodium/client/util/FogStorage.class";
    private static final String C2ME_OPENCL_MARKER = "com/ishland/c2me/opts/accel/opencl/";
    private static volatile boolean prepared;
    private static volatile boolean mixinsRegistered;

    private RoxyFabricBootstrap() {
    }

    public static synchronized void prepare() {
        if (prepared) return;
        prepared = true;

        FabricLoader loader = FabricLoader.getInstance();
        Path gameDir = loader.getGameDir().toAbsolutePath().normalize();
        Path roxyModsDir = RoxyVoxyLocator.ensureRoxyModsDir(gameDir);
        RoxyBootstrapState.markSearching(roxyModsDir);

        try {
            String runtimeNamespace = loader.getMappingResolver().getCurrentRuntimeNamespace();
            RoxyTargetProfile profile = RoxyTargetProfile.fabric1201(runtimeNamespace);
            RoxyMappings mappings = RoxyMappings.loadFabric("1.20.1", RoxyFabricBootstrap.class.getClassLoader());
            RoxyPlatform.configure(loader.getConfigDir(), loader::isModLoaded, mappings, profile.outputsIntermediary());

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

            boolean iris = loader.isModLoaded("iris");
            boolean fogStorage = isResourcePresent(SODIUM_FOG_STORAGE);
            boolean nvidium = loader.isModLoaded("nvidium") || loader.isModLoaded("acedium");
            boolean flashback = loader.isModLoaded("flashback");
            boolean chunky = loader.isModLoaded("chunky");
            boolean c2meOpenCl = isC2meOpenClLoaded(loader);

            RoxyVoxyPatcher.PatchRequest request = new RoxyVoxyPatcher.PatchRequest(
                    discovery.voxyJar(),
                    discovery.descriptor(),
                    cacheDir,
                    roxyVersion,
                    profile,
                    pipeline,
                    "phase4-1201-3",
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

            LOGGER.info("Roxy prepared Voxy {} ({}) with {} libraries on Fabric 1.20.1 ({})",
                    bundle.descriptor().version(),
                    bundle.cacheHit() ? "cache hit" : "patched",
                    bundle.libraryJars().size(),
                    runtimeNamespace);
        } catch (Throwable throwable) {
            RoxyBootstrapState.markFailed(throwable);
            LOGGER.error("Roxy failed to bootstrap Voxy on Fabric 1.20.1", throwable);
            throw new IllegalStateException("Roxy failed to bootstrap Voxy", throwable);
        }
    }

    public static synchronized void registerMixins() {
        prepare();
        if (mixinsRegistered) return;
        mixinsRegistered = true;

        RoxyVoxyPatcher.PatchedVoxyBundle bundle = RoxyBootstrapState.bundle();
        if (bundle == null) return;

        for (String config : bundle.commonMixinConfigs()) {
            Mixins.addConfiguration(config);
        }
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            for (String config : bundle.clientMixinConfigs()) {
                Mixins.addConfiguration(config);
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

    private static boolean isC2meOpenClLoaded(FabricLoader loader) {
        if (loader.isModLoaded("c2me_opts_accel_opencl")) return true;
        return isResourcePresent(C2ME_OPENCL_MARKER + "OpenCLModule.class");
    }
}
