package net.rasanovum.roxy.mixin;

import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import net.rasanovum.roxy.fabric.RoxyVoxyResourcePack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

@Mixin(PackRepository.class)
public abstract class RoxyPackRepositoryMixin {
    @Shadow
    @Final
    @Mutable
    private Set<RepositorySource> sources;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void roxy$registerVoxyAssetPack(RepositorySource[] initialSources, CallbackInfo ci) {
        if (!RoxyBootstrapState.isVoxyLoaded()) return;
        boolean clientPackRepository = false;
        for (RepositorySource source : this.sources) {
            if (source instanceof ClientPackSource) {
                clientPackRepository = true;
                break;
            }
        }
        if (!clientPackRepository) return;
        Set<RepositorySource> updated = new LinkedHashSet<>(this.sources);
        updated.add(RoxyVoxyResourcePack.INSTANCE);
        this.sources = Collections.unmodifiableSet(updated);
    }
}
