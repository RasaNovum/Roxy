package net.rasanovum.roxy.mixin;

import java.util.List;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import net.minecraft.client.gui.screens.Screen;
import net.rasanovum.roxy.client.RoxyEmbeddiumOptions;
import net.rasanovum.roxy.client.RoxyEmbeddiumOptionsScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SodiumOptionsGUI.class, remap = false)
public abstract class RoxyEmbeddiumOptionsMixin implements RoxyEmbeddiumOptionsScreen {
    @Shadow @Final private List<OptionPage> pages;
    @Shadow private OptionPage currentPage;
    @Unique private OptionPage roxy$optionsPage;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void roxy$addOptionsPage(Screen parent, CallbackInfo ci) {
        OptionPage page = RoxyEmbeddiumOptions.createPage();
        if (page != null) {
            pages.add(page);
            roxy$optionsPage = page;
        }
    }

    @Override
    public void roxy$selectOptionsPage() {
        if (roxy$optionsPage != null) currentPage = roxy$optionsPage;
    }
}
