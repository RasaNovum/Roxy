package net.rasanovum.roxy.mixin;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.rasanovum.roxy.fog.RoxyVoxyFogPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FogRenderer.class, priority = 2000)
public final class RoxyFogRendererMixin {
    @Unique
    private static float roxy$baselineStart;
    @Unique
    private static float roxy$baselineEnd;
    @Unique
    private static int roxy$baselineShape;
    @Unique
    private static boolean roxy$hasBaseline;

    @Inject(method = "setupFog", at = @At("HEAD"))
    private static void roxy$resetBaseline(
            Camera camera,
            FogRenderer.FogMode fogMode,
            float viewDistance,
            boolean thickFog,
            float tickDelta,
            CallbackInfo callbackInfo
    ) {
        roxy$hasBaseline = false;
    }

    @Inject(
            method = "setupFog",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFogShape(Lcom/mojang/blaze3d/shaders/FogShape;)V",
                    shift = At.Shift.AFTER
            ),
            require = 0
    )
    private static void roxy$captureBaseline(
            Camera camera,
            FogRenderer.FogMode fogMode,
            float viewDistance,
            boolean thickFog,
            float tickDelta,
            CallbackInfo callbackInfo
    ) {
        roxy$baselineStart = RenderSystem.getShaderFogStart();
        roxy$baselineEnd = RenderSystem.getShaderFogEnd();
        FogShape shape = RenderSystem.getShaderFogShape();
        roxy$baselineShape = shape == null ? FogShape.CYLINDER.ordinal() : shape.ordinal();
        roxy$hasBaseline = true;
    }

    @Inject(method = "setupFog", at = @At("RETURN"))
    private static void roxy$overrideFog(
            Camera camera,
            FogRenderer.FogMode fogMode,
            float viewDistance,
            boolean thickFog,
            float tickDelta,
            CallbackInfo callbackInfo
    ) {
        float currentStart = RenderSystem.getShaderFogStart();
        float currentEnd = RenderSystem.getShaderFogEnd();
        FogShape currentShapeObj = RenderSystem.getShaderFogShape();
        int currentShape = currentShapeObj == null ? FogShape.CYLINDER.ordinal() : currentShapeObj.ordinal();

        boolean statusFog = camera.getEntity() instanceof LivingEntity entity
                && (entity.hasEffect(MobEffects.BLINDNESS) || entity.hasEffect(MobEffects.DARKNESS));
        Minecraft minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        boolean bossFog = minecraft.gui != null && minecraft.gui.getBossOverlay().shouldCreateWorldFog();
        boolean thickDimensionFog = thickFog && !bossFog;

        //? if fabric {
        /*float vanillaStart;
        float vanillaEnd;
        int vanillaShape;
        if (thickDimensionFog) {
            vanillaStart = viewDistance * 0.05F;
            vanillaEnd = Math.min(viewDistance, 192.0F) * 0.5F;
            vanillaShape = FogShape.SPHERE.ordinal();
        } else {
            float vanillaFade = Math.max(4.0F, Math.min(64.0F, viewDistance / 10.0F));
            vanillaStart = Math.max(0.0F, viewDistance - vanillaFade);
            vanillaEnd = viewDistance;
            vanillaShape = FogShape.CYLINDER.ordinal();
        }
        float originalStart = roxy$hasBaseline ? roxy$baselineStart : vanillaStart;
        float originalEnd = roxy$hasBaseline ? roxy$baselineEnd : vanillaEnd;
        int originalShape = roxy$hasBaseline ? roxy$baselineShape : vanillaShape;
        *///?} else {
        float originalStart = roxy$hasBaseline ? roxy$baselineStart : currentStart;
        float originalEnd = roxy$hasBaseline ? roxy$baselineEnd : currentEnd;
        int originalShape = roxy$hasBaseline ? roxy$baselineShape : currentShape;
        //?}
        RoxyVoxyFogPatch.apply(
                fogMode,
                camera.getFluidInCamera() == FogType.NONE && !bossFog && !statusFog,
                thickDimensionFog,
                viewDistance,
                originalStart,
                originalEnd,
                originalShape,
                currentStart,
                currentEnd,
                currentShape,
                level,
                level == null ? 0.0 : level.getGameTime() + (double) tickDelta,
                level == null ? 0.0F : level.getRainLevel(tickDelta),
                level == null ? 0.0F : level.getThunderLevel(tickDelta),
                tickDelta
        );
    }
}
