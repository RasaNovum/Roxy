package net.rasanovum.roxy.mixin;

//? if <=1.20.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///?} else {
import net.minecraft.client.DeltaTracker;
//?}
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.rasanovum.roxy.compat.RoxyLodEntityOcclusion;
import net.rasanovum.roxy.compat.RoxyVoxyRendererReloadCompat;
//? if <=1.19.2 {
/*import com.mojang.math.Matrix4f;
*///?} else {
import org.joml.Matrix4f;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class RoxyLodEntityFrameMixin {
    //? if <=1.20.1 {
    /*@Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void roxy$beginLodFrame(
            PoseStack poseStack,
            float tickCounter,
            long finishTimeNano,
            boolean renderBlockOutline,
            Camera camera,
            GameRenderer gameRenderer,
            LightTexture lightTexture,
            Matrix4f projectionMatrix,
            CallbackInfo callbackInfo
    ) {
        if (RoxyVoxyRendererReloadCompat.shouldCreateVoxyRenderer(this)) {
            RoxyLodEntityOcclusion.beginFrame();
        }
    }
    *///?} else {
    @Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void roxy$beginLodFrame(
            DeltaTracker tickCounter,
            boolean renderBlockOutline,
            Camera camera,
            GameRenderer gameRenderer,
            LightTexture lightTexture,
            Matrix4f positionMatrix,
            Matrix4f projectionMatrix,
            CallbackInfo callbackInfo
    ) {
        if (RoxyVoxyRendererReloadCompat.shouldCreateVoxyRenderer(this)) {
            RoxyLodEntityOcclusion.beginFrame();
        }
    }
    //?}
}
