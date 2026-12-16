package net.rasanovum.roxy.fabric;

import net.rasanovum.rosetta.loaders.Platform;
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
        Platform platform = Platform.INSTANCE;
        if (!platform.isClientSide() || !RoxyBootstrapState.isVoxyLoaded()) {
            return false;
        }
        if (mixinClassName.endsWith(".RoxyCopycatsBlockEntityPacketMixin")) {
            return platform.isModLoaded("create") || platform.isModLoaded("copycats");
        }
        if (mixinClassName.endsWith(".RoxySodiumOptionsGuiMixin")) {
            return platform.isModLoaded("sodium")
                    && !platform.isModLoaded("embeddium")
                    && RoxyMixinPlugin.class.getClassLoader()
                            .getResource("me/jellysquid/mods/sodium/client/gui/SodiumOptionsGUI.class") != null;
        }
        if (mixinClassName.endsWith(".RoxyReesesSodiumOptionsMixin")) {
            return platform.isModLoaded("reeses-sodium-options") && !platform.isModLoaded("embeddium");
        }
        if (mixinClassName.endsWith(".RoxyIrisReloadMixin")
                || mixinClassName.endsWith(".RoxyIrisRenderTargetMixin")
                || mixinClassName.endsWith(".RoxyIrisLevelRendererMixin")) {
            return platform.isModLoaded("iris");
        }
        if (mixinClassName.endsWith(".RoxyLodEntityFrameMixin")
                || mixinClassName.endsWith(".RoxyLodIrisShaderMixin")
                || mixinClassName.endsWith(".RoxyLodIrisExtendedShaderMixin")) {
            return platform.isModLoaded("iris") && platform.isModLoaded("create");
        }
        if (mixinClassName.endsWith(".RoxyFogWeatherMixin")
                || mixinClassName.endsWith(".RoxyFogDawnMixin")
                || mixinClassName.endsWith(".RoxyFogHorizonMixin")) {
            return platform.isModLoaded("fog");
        }
        if (mixinClassName.endsWith(".RoxyBetterFogVoxyBridgeMixin")) {
            return platform.isModLoaded("betterfog");
        }
        if (mixinClassName.endsWith(".RoxyTheSiftSkyMixin")) {
            return platform.isModLoaded("the_sift");
        }
        if (mixinClassName.endsWith(".RoxyGPUBoosterConfigMixin")) {
            return platform.isModLoaded("gpu_booster");
        }
        if (mixinClassName.endsWith(".RoxyChunksmithVoxyRadiusMixin")
                || mixinClassName.endsWith(".RoxyChunksmithVoxyTargetMixin")) {
            return platform.isModLoaded("chunksmith");
        }
        if (mixinClassName.endsWith(".RoxyVoxyWorldgenSectionMixin")) {
            return platform.isModLoaded("voxyworldgenv2") || platform.isModLoaded("voxygen");
        }
        if (mixinClassName.endsWith(".RoxyLodColorwheelProgramMixin")
                || mixinClassName.endsWith(".RoxyLodColorwheelSourcesMixin")) {
            return platform.isModLoaded("colorwheel") && platform.isModLoaded("iris") && platform.isModLoaded("create");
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
