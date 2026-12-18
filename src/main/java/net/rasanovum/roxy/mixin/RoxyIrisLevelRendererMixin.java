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
import net.minecraft.world.phys.Vec3;
import net.rasanovum.roxy.compat.RoxyIrisViewportCompat;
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
public abstract class RoxyIrisLevelRendererMixin {
    //? if <=1.19.2 {
    /*@Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void roxy$captureIrisViewport(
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
        if (camera == null || poseStack == null) return;
        Vec3 pos = camera.getPosition();
        RoxyIrisViewportCompat.capture(this, pos.x, pos.y, pos.z, roxy$convert(poseStack.last().pose()), roxy$convert(projectionMatrix));
    }

    private static org.joml.Matrix4f roxy$convert(Matrix4f matrix) {
        java.nio.FloatBuffer values = java.nio.FloatBuffer.allocate(16);
        matrix.store(values);
        return new org.joml.Matrix4f().set(values.array());
    }
    *///?} else if <=1.20.1 {
    /*@Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void roxy$captureIrisViewport(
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
        if (camera == null || poseStack == null) return;
        Vec3 pos = camera.getPosition();
        RoxyIrisViewportCompat.capture(this, pos.x, pos.y, pos.z, poseStack.last().pose(), projectionMatrix);
    }
    *///?} else {
    @Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void roxy$captureIrisViewport(
            DeltaTracker tickCounter,
            boolean renderBlockOutline,
            Camera camera,
            GameRenderer gameRenderer,
            LightTexture lightTexture,
            Matrix4f positionMatrix,
            Matrix4f projectionMatrix,
            CallbackInfo callbackInfo
    ) {
        if (camera == null) return;
        Vec3 position = camera.getPosition();
        RoxyIrisViewportCompat.capture(
                this,
                position.x,
                position.y,
                position.z,
                positionMatrix,
                projectionMatrix
        );
    }
    //?}
}
