package net.rasanovum.roxy.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
//? if >=1.21.1 {
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
//?}
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxy.core.RoxyVoxyPatcher;

import java.nio.file.Files;
import java.nio.file.Path;
//? if >=1.21.1 {
import java.util.Optional;
//?}
import java.util.function.Consumer;

public final class RoxyVoxyResourcePack implements RepositorySource {
    public static final RoxyVoxyResourcePack INSTANCE = new RoxyVoxyResourcePack();

    private RoxyVoxyResourcePack() {
    }

    @Override
    public void loadPacks(Consumer<Pack> consumer) {
        RoxyVoxyPatcher.PatchedVoxyBundle bundle = RoxyBootstrapState.bundle();
        if (bundle == null) return;
        Path patchedJar = bundle.patchedJar();
        if (patchedJar == null || !Files.isRegularFile(patchedJar)) return;

        //? if <=1.20.1 {
        /*Pack pack = Pack.readMetaAndCreate(
                "roxy:voxy_assets",
                Component.literal("Voxy (via Roxy)"),
                true,
                id -> new FilePackResources(id, patchedJar.toFile(), true),
                PackType.CLIENT_RESOURCES,
                Pack.Position.TOP,
                PackSource.BUILT_IN
        );
        *///?} else {
        PackLocationInfo info = new PackLocationInfo(
                "roxy:voxy_assets",
                Component.literal("Voxy (via Roxy)"),
                PackSource.BUILT_IN,
                Optional.empty()
        );
        PackSelectionConfig selection = new PackSelectionConfig(true, Pack.Position.TOP, true);
        Pack pack = Pack.readMetaAndCreate(
                info,
                new FilePackResources.FileResourcesSupplier(patchedJar),
                PackType.CLIENT_RESOURCES,
                selection
        );
        //?}
        if (pack != null) {
            consumer.accept(pack);
        }
    }
}
