package net.rasanovum.roxy.mixin;

import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.rasanovum.roxyhost.RoxyLegacyWorkerGate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuilder", remap = false)
public abstract class RoxyEmbeddiumWorkerMixin {
    @Shadow @Final private Deque<Object> buildQueue;
    @Shadow @Final private AtomicBoolean running;
    @Shadow @Final private List<Thread> threads;
    @Unique private RoxyLegacyWorkerGate roxy$workerGate;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void roxy$createWorkerGate(CallbackInfo ci) {
        roxy$workerGate = new RoxyLegacyWorkerGate(buildQueue, running, threads);
    }

    @Redirect(method = "schedule", at = @At(value = "INVOKE", target = "Ljava/util/Deque;add(Ljava/lang/Object;)Z"), remap = false)
    private boolean roxy$queueTask(Deque<Object> queue, Object task) {
        return roxy$workerGate.add(task);
    }

    @Inject(method = "getNextJob", at = @At("HEAD"), cancellable = true, remap = false)
    private void roxy$getNextJob(boolean wait, CallbackInfoReturnable<Object> callback) {
        callback.setReturnValue(roxy$workerGate.next(wait));
    }

    @Inject(method = "stopWorkers", at = @At(value = "INVOKE", target = "Ljava/lang/Object;notifyAll()V", shift = At.Shift.AFTER), remap = false)
    private void roxy$wakeWorkers(CallbackInfo ci) {
        roxy$workerGate.wakeForStop();
    }

    @Inject(method = "stopWorkers", at = @At("RETURN"), remap = false)
    private void roxy$releaseWorkerGate(CallbackInfo ci) {
        if (threads.isEmpty()) roxy$workerGate.stopped();
    }
}
