package net.rasanovum.roxy.mixin;

import net.minecraft.client.Camera;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.rasanovum.roxy.fog.RoxyVoxyFogPatch;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public final class RoxyFogRendererMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private static void roxy$overrideFog(
            Camera camera, FogRenderer.FogMode fogMode, float viewDistance, boolean thickFog,
            float tickDelta, CallbackInfo callback
    ) {
        float start = RenderSystem.getShaderFogStart();
        float end = RenderSystem.getShaderFogEnd();
        FogShape shape = RenderSystem.getShaderFogShape();
        int shapeOrdinal = shape == null ? FogShape.CYLINDER.ordinal() : shape.ordinal();
        boolean statusFog = camera.getEntity() instanceof LivingEntity entity
                && (entity.hasEffect(MobEffects.BLINDNESS) || entity.hasEffect(MobEffects.DARKNESS));
        var level = net.minecraft.client.Minecraft.getInstance().level;
        RoxyVoxyFogPatch.apply(fogMode, camera.getFluidInCamera() == FogType.NONE && !thickFog && !statusFog,
                viewDistance, start, end, shapeOrdinal, start,
                end, shapeOrdinal, level,
                level == null ? 0 : level.getGameTime() + (double) tickDelta,
                level == null ? 0 : level.getRainLevel(tickDelta),
                level == null ? 0 : level.getThunderLevel(tickDelta), tickDelta);
    }
}

