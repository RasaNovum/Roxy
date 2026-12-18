package net.rasanovum.roxy.mixin;

//? if <=1.19.2 {
/*import net.rasanovum.roxy.shader.RoxyLodEntityShader;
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
*///?} else {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.rasanovum.roxy.shader.RoxyLodEntityShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Locale;
import java.util.Map;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ShaderCreator", remap = false)
public abstract class RoxyLodIrisShaderMixin {
    @WrapOperation(
            method = "create",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"),
            require = 0
    )
    private static Object roxy$patchFragment(
            Map<?, ?> sources,
            Object key,
            Operation<Object> original,
            @Local(argsOnly = true) String name
    ) {
        Object value = original.call(sources, key);
        if (!(value instanceof String) || key == null || !key.toString().toLowerCase(Locale.ROOT).contains("fragment")) {
            return value;
        }
        return RoxyLodEntityShader.patchIris(name, (String) value);
    }
}
//?}
