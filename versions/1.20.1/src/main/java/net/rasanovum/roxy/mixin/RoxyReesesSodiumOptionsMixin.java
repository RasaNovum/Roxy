package net.rasanovum.roxy.mixin;

import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import net.minecraft.client.gui.screens.Screen;
import net.rasanovum.roxy.client.RoxySodium05Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "me.flashyreese.mods.reeses_sodium_options.client.gui.SodiumVideoOptionsScreen", remap = false)
public abstract class RoxyReesesSodiumOptionsMixin {
    @Shadow
    @Final
    private List<OptionPage> pages;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false, require = 0)
    private void roxy$appendOptionsPage(Screen prevScreen, List<OptionPage> pages, CallbackInfo ci) {
        RoxySodium05Options.appendPageIfAbsent(this.pages);
    }
}
