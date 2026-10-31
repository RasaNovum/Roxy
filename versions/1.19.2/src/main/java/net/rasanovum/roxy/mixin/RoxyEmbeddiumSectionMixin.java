package net.rasanovum.roxy.mixin;

import it.unimi.dsi.fastutil.longs.Long2ReferenceMap;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkTracker;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.data.ChunkRenderData;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.rasanovum.roxyhost.RoxyEmbeddiumIngest;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class RoxyEmbeddiumSectionMixin {
    @Shadow @Final private ClientLevel world;
    @Shadow @Final private ChunkTracker tracker;
    @Shadow @Final private Long2ReferenceMap<RenderSection> sections;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void roxy$resetBounds(CallbackInfo ci) {
        RoxyEmbeddiumIngest.reset(world);
    }

    @Inject(method = "onChunkAdded", at = @At("HEAD"), remap = false)
    private void roxy$ingestAddedChunk(int x, int z, CallbackInfo ci) {
        RoxyEmbeddiumIngest.ingestChunk(world, x, z);
    }

    @Inject(method = "onChunkRemoved", at = @At("HEAD"), remap = false)
    private void roxy$ingestRemovedChunk(int x, int z, CallbackInfo ci) {
        RoxyEmbeddiumIngest.ingestChunk(world, x, z);
    }

    @Inject(method = "onChunkRenderUpdates", at = @At("TAIL"), remap = false)
    private void roxy$updateSection(int x, int y, int z, ChunkRenderData data, CallbackInfo ci) {
        RenderSection previous = sections.get(SectionPos.asLong(x, y, z));
        if (previous != null && !previous.getData().isEmpty()) {
            RoxyEmbeddiumIngest.ingestSection(world, tracker, x, y, z);
        }
    }
}
