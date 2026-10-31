package net.rasanovum.roxy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.rasanovum.roxy.compat.RoxyIrisCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.util.function.Supplier;

@Pseudo
@Mixin(targets = {"net.coderbot.iris.postprocess.CompositeRenderer", "net.coderbot.iris.postprocess.FinalPassRenderer"}, remap = false)
public abstract class RoxyIrisPostprocessSamplersMixin {
    @WrapOperation(
            method = {"createProgram", "createComputes"},
            at = @At(value = "INVOKE", target = "Lnet/coderbot/iris/samplers/IrisSamplers;addRenderTargetSamplers(Lnet/coderbot/iris/gl/sampler/SamplerHolder;Ljava/util/function/Supplier;Lnet/coderbot/iris/rendertarget/RenderTargets;Z)V"),
            require = 2
    )
    private void roxy$addVoxySamplers(@Coerce Object holder, Supplier<?> flipped, @Coerce Object targets,
                                       boolean fullscreen, Operation<Void> original) {
        original.call(holder, flipped, targets, fullscreen);
        RoxyIrisCompat.addPostprocessSamplers(this, holder);
    }
}
