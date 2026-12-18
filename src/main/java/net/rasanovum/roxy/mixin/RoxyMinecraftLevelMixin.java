package net.rasanovum.roxy.mixin;

import net.minecraft.client.Minecraft;
//? if >=1.21.1 {
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
//?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.rasanovum.roxy.patch.RoxyVoxyRenderPatch;
import net.rasanovum.roxy.util.RoxyCompatLifecycle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class RoxyMinecraftLevelMixin {
    //? if <=1.20.1 {
    /*@Inject(
            method = "setLevel(Lnet/minecraft/client/multiplayer/ClientLevel;)V",
            at = @At("HEAD"),
            require = 0
    )
    private void roxy$clearVoxyWorldgenQueue(ClientLevel level, CallbackInfo callbackInfo) {
        if (level == null) {
            RoxyVoxyRenderPatch.retireWorld();
            RoxyCompatLifecycle.onWorldUnload();
        } else {
            RoxyVoxyRenderPatch.activateWorld();
            RoxyCompatLifecycle.onWorldChange();
        }
    }

    @Inject(
            method = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V",
            at = @At("HEAD"),
            require = 0
    )
    private void roxy$retireVoxyWorldOnClearLevel(Screen screen, CallbackInfo callbackInfo) {
        RoxyVoxyRenderPatch.retireWorld();
        RoxyCompatLifecycle.onWorldUnload();
    }
    *///?} else {
    @Inject(
            method = "setLevel(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/ReceivingLevelScreen$Reason;)V",
            at = @At("HEAD"),
            require = 0
    )
    private void roxy$clearVoxyWorldgenQueue(ClientLevel level, ReceivingLevelScreen.Reason reason, CallbackInfo callbackInfo) {
        if (level == null) {
            RoxyVoxyRenderPatch.retireWorld();
            RoxyCompatLifecycle.onWorldUnload();
        } else {
            RoxyVoxyRenderPatch.activateWorld();
            RoxyCompatLifecycle.onWorldChange();
        }
    }

    @Inject(
            method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V",
            at = @At("HEAD"),
            require = 0
    )
    private void roxy$retireVoxyWorldOnDisconnect(Screen screen, boolean keepResourcePacks, CallbackInfo callbackInfo) {
        RoxyVoxyRenderPatch.retireWorld();
        RoxyCompatLifecycle.onWorldUnload();
    }
    //?}
}
