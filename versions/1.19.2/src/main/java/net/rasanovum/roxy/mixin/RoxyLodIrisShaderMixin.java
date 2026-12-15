package net.rasanovum.roxy.mixin;

import net.rasanovum.roxy.shader.RoxyLodEntityShader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Pseudo
@Mixin(targets = "net.coderbot.iris.shaderpack.ProgramSource", remap = false)
public abstract class RoxyLodIrisShaderMixin {
    @Shadow @Final private String name;

    @Inject(method = "getFragmentSource", at = @At("RETURN"), cancellable = true)
    private void roxy$patchFragment(CallbackInfoReturnable<Optional<String>> callbackInfo) {
        callbackInfo.setReturnValue(callbackInfo.getReturnValue().map(source -> RoxyLodEntityShader.patchIris(name, source)));
    }
}
