package net.rasanovum.roxy.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.rasanovum.rosetta.util.RegistryCompat;
import net.rasanovum.rosetta.util.ResourceCompat;
import net.rasanovum.roxy.shader.RoxyAmdHiZShader;
import net.rasanovum.roxy.shader.RoxyFogShader;
import net.rasanovum.roxy.shader.RoxyIceFaceCullingShader;
import net.rasanovum.roxy.shader.RoxyModelTintShader;
import net.rasanovum.roxy.shader.RoxyTerrainFogShader;
import net.rasanovum.roxy.shader.RoxyVoxyRequestShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.gl.shader.ShaderLoader$ShaderLoadingParser", remap = false)
public final class RoxyShaderResourceMixin {
    @Unique
    private static final String[] SODIUM_SHADER_LOADERS = {
            "net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader",
            "me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader"
    };

    @WrapOperation(
            method = "loadShaderAsset",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/lang/Class;getResourceAsStream(Ljava/lang/String;)Ljava/io/InputStream;"
            ),
            remap = false
    )
    private static InputStream roxy$resolveShaderResource(Class<?> owner, String path, Operation<InputStream> original) {
        InputStream input = original.call(owner, path);
        if (input != null) return roxy$patchShaderResource(path, input);

        input = roxy$openFromResourceManager(path);
        if (input != null) return roxy$patchShaderResource(path, input);

        String loaderPath = path != null && path.startsWith("/") ? path.substring(1) : path;
        if (loaderPath != null) {
            ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
            for (String loaderName : SODIUM_SHADER_LOADERS) {
                try {
                    Class<?> sodiumShaderLoader = Class.forName(loaderName, false, contextLoader);
                    ClassLoader sodiumLoader = sodiumShaderLoader.getClassLoader();
                    if (sodiumLoader != null) {
                        input = sodiumLoader.getResourceAsStream(loaderPath);
                        if (input != null) return roxy$patchShaderResource(path, input);
                    }
                } catch (ClassNotFoundException | LinkageError ignored) {
                }
            }

            return roxy$patchShaderResource(
                    path,
                    RoxyShaderResourceMixin.class.getClassLoader().getResourceAsStream(loaderPath)
            );
        }
        return null;
    }

    @Unique
    private static InputStream roxy$patchShaderResource(String path, InputStream input) {
        if (input == null) return null;

        try (InputStream stream = input) {
            String source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            source = RoxyAmdHiZShader.patch(path, source);
            source = RoxyVoxyRequestShader.patch(path, source);
            source = RoxyFogShader.patch(path, source);
            source = RoxyTerrainFogShader.patch(path, source);
            source = RoxyIceFaceCullingShader.patch(path, source);
            source = RoxyModelTintShader.patch(path, source);
            if (path.endsWith("/assets/voxy/shaders/lod/quad_util.glsl")) {
                source = source.replace(
                        "quad.basePoint = (quadStart*lodScale)+vec3(baseSection<<5);",
                        "quad.basePoint = (quadStart*lodScale)+vec3(baseSection<<5)-vec3(0.0, lodScale-1.0, 0.0);"
                );
            }
            return new ByteArrayInputStream(source.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            return null;
        }
    }

    @Unique
    private static InputStream roxy$openFromResourceManager(String path) {
        if (path == null || !path.startsWith("/assets/")) return null;

        String resourcePath = path.substring("/assets/".length());
        int separator = resourcePath.indexOf('/');
        if (separator <= 0 || separator == resourcePath.length() - 1) return null;

        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.getResourceManager() == null) return null;
            ResourceLocation id = RegistryCompat.getLocation(
                    resourcePath.substring(0, separator),
                    resourcePath.substring(separator + 1)
            );
            return ResourceCompat.open(minecraft.getResourceManager(), id);
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }
}
