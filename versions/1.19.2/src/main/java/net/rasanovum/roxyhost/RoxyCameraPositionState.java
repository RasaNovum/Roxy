package net.rasanovum.roxyhost;

import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.lang.ref.WeakReference;
import java.util.function.LongConsumer;

final class RoxyCameraPositionState {
    private WeakReference<Object> world = new WeakReference<>(null);
    private WeakReference<Object> cameraEntity = new WeakReference<>(null);
    private boolean initialized;
    private Sample current;
    private Sample previous;

    void reset() {
        world.clear();
        cameraEntity.clear();
        initialized = false;
        current = null;
        previous = null;
    }

    void update(Object world, Object cameraEntity, double x, double y, double z) {
        Sample next = sample(x, y, z);
        if (!initialized || this.world.get() != world || this.cameraEntity.get() != cameraEntity) {
            current = next;
            previous = next;
            initialized = true;
            this.world = new WeakReference<>(world);
            this.cameraEntity = new WeakReference<>(cameraEntity);
        } else {
            previous = current;
            current = next;
        }
    }

    Vector3f currentFract() {
        return new Vector3f(requireCurrent().fractX, current.fractY, current.fractZ);
    }

    Vector3f previousFract() {
        requireCurrent();
        return new Vector3f(previous.fractX, previous.fractY, previous.fractZ);
    }

    void writeCurrentInt3(long address) {
        Sample sample = requireCurrent();
        MemoryUtil.memPutInt(address, sample.intX);
        MemoryUtil.memPutInt(address + Integer.BYTES, sample.intY);
        MemoryUtil.memPutInt(address + Integer.BYTES * 2L, sample.intZ);
    }

    LongConsumer int3Writer(long offset) {
        return address -> writeCurrentInt3(address + offset);
    }

    private Sample requireCurrent() {
        if (!initialized) throw new IllegalStateException("Roxy camera uniforms were read before a render frame was captured");
        return current;
    }

    private static Sample sample(double x, double y, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Roxy camera position is not finite");
        }
        double floorX = Math.floor(x);
        double floorY = Math.floor(y);
        double floorZ = Math.floor(z);
        if (floorX < Integer.MIN_VALUE || floorX > Integer.MAX_VALUE
                || floorY < Integer.MIN_VALUE || floorY > Integer.MAX_VALUE
                || floorZ < Integer.MIN_VALUE || floorZ > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Roxy camera position does not fit the Iris integer camera uniform");
        }
        return new Sample((int) floorX, (int) floorY, (int) floorZ,
                (float) (x - floorX), (float) (y - floorY), (float) (z - floorZ));
    }

    private record Sample(int intX, int intY, int intZ, float fractX, float fractY, float fractZ) {
    }
}
