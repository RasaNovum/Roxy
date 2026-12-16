package net.rasanovum.roxy.mixin;

import net.rasanovum.roxy.fog.RoxyVoxyFogPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mielon.thesift.client.render.SiftShaderSkyRenderer", remap = false)
public abstract class RoxyTheSiftSkyMixin {
    @Inject(method = "render()V", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void roxy$preserveVoxyLodTerrain(CallbackInfo callback) {
        if (RoxyVoxyFogPatch.shouldSkipPostPassSkyOverlay()) {
            callback.cancel();
        }
    }
}
