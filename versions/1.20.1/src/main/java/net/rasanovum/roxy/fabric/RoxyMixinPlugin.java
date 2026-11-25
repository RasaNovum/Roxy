package net.rasanovum.roxy.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class RoxyMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
        RoxyFabricBootstrap.prepare();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".RoxySystemReportMixin")) {
            return true;
        }
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.getEnvironmentType() != EnvType.CLIENT || !RoxyBootstrapState.isVoxyLoaded()) {
            return false;
        }
        if (mixinClassName.endsWith(".RoxySodiumOptionsGuiMixin")) {
            return loader.isModLoaded("sodium") && !loader.isModLoaded("embeddium");
        }
        if (mixinClassName.endsWith(".RoxyReesesSodiumOptionsMixin")) {
            return loader.isModLoaded("reeses-sodium-options") && !loader.isModLoaded("embeddium");
        }
        if (mixinClassName.endsWith(".RoxyIrisReloadMixin")
                || mixinClassName.endsWith(".RoxyIrisRenderTargetMixin")
                || mixinClassName.endsWith(".RoxyIrisLevelRendererMixin")
                || mixinClassName.endsWith(".RoxyLodEntityFrameMixin")
                || mixinClassName.endsWith(".RoxyLodIrisShaderMixin")
                || mixinClassName.endsWith(".RoxyLodIrisExtendedShaderMixin")) {
            return loader.isModLoaded("iris");
        }
        if (mixinClassName.endsWith(".RoxyFogWeatherMixin")
                || mixinClassName.endsWith(".RoxyFogDawnMixin")
                || mixinClassName.endsWith(".RoxyFogHorizonMixin")) {
            return loader.isModLoaded("fog");
        }
        if (mixinClassName.endsWith(".RoxyBetterFogVoxyBridgeMixin")) {
            return loader.isModLoaded("betterfog");
        }
        if (mixinClassName.endsWith(".RoxyGPUBoosterConfigMixin")) {
            return loader.isModLoaded("gpu_booster");
        }
        if (mixinClassName.endsWith(".RoxyChunksmithVoxyRadiusMixin")
                || mixinClassName.endsWith(".RoxyChunksmithVoxyTargetMixin")) {
            return loader.isModLoaded("chunksmith");
        }
        if (mixinClassName.endsWith(".RoxyVoxyWorldgenSectionMixin")) {
            return loader.isModLoaded("voxyworldgenv2") || loader.isModLoaded("voxygen");
        }
        if (mixinClassName.endsWith(".RoxyLodColorwheelProgramMixin")
                || mixinClassName.endsWith(".RoxyLodColorwheelSourcesMixin")) {
            return loader.isModLoaded("colorwheel") && loader.isModLoaded("iris");
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
