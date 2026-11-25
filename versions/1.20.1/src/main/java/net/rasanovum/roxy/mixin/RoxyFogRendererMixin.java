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
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public final class RoxyFogRendererMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private static void roxy$overrideFog(
            Camera camera,
            FogRenderer.FogMode fogMode,
            float viewDistance,
            boolean thickFog,
            float tickDelta,
            CallbackInfo callback
    ) {
        float start = RenderSystem.getShaderFogStart();
        float end = RenderSystem.getShaderFogEnd();
        FogShape shape = RenderSystem.getShaderFogShape();
        boolean statusFog = camera.getEntity() instanceof LivingEntity entity
                && (entity.hasEffect(MobEffects.BLINDNESS) || entity.hasEffect(MobEffects.DARKNESS));
        var level = Minecraft.getInstance().level;
        RoxyVoxyFogPatch.apply(
                fogMode,
                camera.getFluidInCamera() == FogType.NONE && !thickFog && !statusFog,
                viewDistance,
                start,
                end,
                shape.ordinal(),
                RenderSystem.getShaderFogStart(),
                RenderSystem.getShaderFogEnd(),
                RenderSystem.getShaderFogShape().ordinal(),
                level,
                level == null ? 0.0 : level.getGameTime() + (double) tickDelta,
                level == null ? 0.0F : level.getRainLevel(tickDelta),
                level == null ? 0.0F : level.getThunderLevel(tickDelta),
                tickDelta
        );
    }
}
