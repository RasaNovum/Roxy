package net.rasanovum.roxy.mixin;

import net.minecraft.SystemReport;
import net.rasanovum.roxy.core.RoxyBootstrapState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(SystemReport.class)
public abstract class RoxySystemReportMixin {
    @Shadow
    public abstract void setDetail(String name, Supplier<String> valueSupplier);

    @Inject(method = "<init>", at = @At("RETURN"))
    private void roxy$appendCrashSummary(CallbackInfo ci) {
        this.setDetail("Roxy", RoxyBootstrapState::crashSummary);
    }
}
