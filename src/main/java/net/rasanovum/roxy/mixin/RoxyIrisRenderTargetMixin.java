package net.rasanovum.roxy.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(
        //? if <=1.19.2 {
        /*targets = "net.coderbot.iris.shaderpack.PackRenderTargetDirectives",
        *///?} else {
        targets = "net.irisshaders.iris.shaderpack.properties.PackRenderTargetDirectives",
        //?}
        remap = false
)
public abstract class RoxyIrisRenderTargetMixin {
    @ModifyConstant(
            method = "<clinit>",
            constant = @Constant(intValue = 16),
            require = 0,
            allow = 1
    )
    private static int roxy$includeVoxyAndColorwheelTargets(int value) {
        return 20;
    }
}
