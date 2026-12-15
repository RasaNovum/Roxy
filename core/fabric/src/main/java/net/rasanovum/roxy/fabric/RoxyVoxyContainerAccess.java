package net.rasanovum.roxy.fabric;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.rasanovum.roxy.core.RoxyVoxyPatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RoxyVoxyContainerAccess {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static volatile ModContainer voxyContainer;

    private RoxyVoxyContainerAccess() {
    }

    public static void install(RoxyVoxyPatcher.PatchedVoxyBundle bundle) {
        ModContainer container = new RoxyVoxyModContainer(bundle.patchedJar(), bundle.descriptor());
        voxyContainer = container;
        tryRegisterInFabricLoader(bundle);
    }

    public static Optional<ModContainer> getModContainer(FabricLoader loader, String id) {
        if ("voxy".equals(id)) {
            ModContainer local = voxyContainer;
            if (local != null) return Optional.of(local);
        }
        return loader.getModContainer(id);
    }

    @SuppressWarnings("unchecked")
    private static void tryRegisterInFabricLoader(RoxyVoxyPatcher.PatchedVoxyBundle bundle) {
        try {
            if (FabricLoader.getInstance().isModLoaded("voxy")) return;

            ClassLoader loader = FabricLoader.class.getClassLoader();
            Class<?> loaderImplClass = Class.forName("net.fabricmc.loader.impl.FabricLoaderImpl", false, loader);
            Object loaderImpl = loaderImplClass.getField("INSTANCE").get(null);

            Class<?> parserClass = Class.forName("net.fabricmc.loader.impl.metadata.ModMetadataParser", false, loader);
            Class<?> versionOverridesClass = Class.forName("net.fabricmc.loader.impl.metadata.VersionOverrides", false, loader);
            Class<?> depOverridesClass = Class.forName("net.fabricmc.loader.impl.metadata.DependencyOverrides", false, loader);
            Class<?> loaderModMetadataClass = Class.forName("net.fabricmc.loader.impl.metadata.LoaderModMetadata", false, loader);
            Class<?> candidateClass = Class.forName("net.fabricmc.loader.impl.discovery.ModCandidateImpl", false, loader);
            Class<?> containerImplClass = Class.forName("net.fabricmc.loader.impl.ModContainerImpl", false, loader);

            Constructor<?> versionOverridesCtor = versionOverridesClass.getDeclaredConstructor();
            versionOverridesCtor.setAccessible(true);
            Object versionOverrides = versionOverridesCtor.newInstance();

            Constructor<?> depOverridesCtor = depOverridesClass.getDeclaredConstructor(Path.class);
            depOverridesCtor.setAccessible(true);
            Object depOverrides = depOverridesCtor.newInstance(FabricLoader.getInstance().getConfigDir());

            Method parseMetadata = parserClass.getMethod(
                    "parseMetadata",
                    InputStream.class,
                    String.class,
                    List.class,
                    versionOverridesClass,
                    depOverridesClass,
                    boolean.class
            );
            byte[] rawJson = bundle.descriptor().rawFabricModJson().getBytes(StandardCharsets.UTF_8);
            Object parsedMeta = parseMetadata.invoke(
                    null,
                    new ByteArrayInputStream(rawJson),
                    bundle.patchedJar().toString(),
                    Collections.emptyList(),
                    versionOverrides,
                    depOverrides,
                    false
            );

            Method createPlain = candidateClass.getDeclaredMethod(
                    "createPlain",
                    List.class,
                    loaderModMetadataClass,
                    boolean.class,
                    Collection.class
            );
            createPlain.setAccessible(true);
            Object candidate = createPlain.invoke(
                    null,
                    List.of(bundle.patchedJar()),
                    parsedMeta,
                    false,
                    Collections.emptyList()
            );

            Constructor<?> containerCtor = containerImplClass.getDeclaredConstructor(candidateClass);
            containerCtor.setAccessible(true);
            Object containerImpl = containerCtor.newInstance(candidate);

            Field modMapField = loaderImplClass.getDeclaredField("modMap");
            modMapField.setAccessible(true);
            Map<String, Object> modMap = (Map<String, Object>) modMapField.get(loaderImpl);
            modMap.putIfAbsent("voxy", containerImpl);

            Field modsField = loaderImplClass.getDeclaredField("mods");
            modsField.setAccessible(true);
            List<Object> mods = (List<Object>) modsField.get(loaderImpl);
            try {
                mods.add(containerImpl);
            } catch (UnsupportedOperationException immutable) {
                List<Object> mutable = new ArrayList<>(mods);
                mutable.add(containerImpl);
                modsField.set(loaderImpl, mutable);
            }
            if (containerImpl instanceof ModContainer mc) {
                voxyContainer = mc;
            }
            LOGGER.info("Registered runtime Voxy container in FabricLoader ({})", bundle.descriptor().version());
        } catch (Throwable throwable) {
            LOGGER.warn("Could not register synthetic Voxy container in FabricLoaderImpl; falling back to direct bridge", throwable);
        }
    }
}
