package net.rasanovum.roxyhost;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RoxyLegacyWorkerGate {
    private final Object lock = new Object();
    private final Deque<Object> queue;
    private final AtomicBoolean running;
    private final List<Thread> workers;
    private Semaphore semaphore;
    private Object block;
    private Method free;
    private boolean disabled;

    public RoxyLegacyWorkerGate(Deque<Object> queue, AtomicBoolean running, List<Thread> workers) {
        this.queue = queue;
        this.running = running;
        this.workers = workers;
    }

    public boolean add(Object task) {
        synchronized (lock) {
            if (!running.get()) throw new IllegalStateException("Executor is stopped");
            initialize();
            boolean added = queue.add(task);
            if (added && semaphore != null) semaphore.release(1);
            lock.notifyAll();
            return added;
        }
    }

    public Object next(boolean wait) {
        for (;;) {
            Semaphore current;
            synchronized (lock) {
                if (!running.get()) return null;
                initialize();
                current = semaphore;
                if (current == null) {
                    Object task = queue.poll();
                    if (task != null || !wait) return task;
                    try {
                        lock.wait(disabled ? 0L : 50L);
                    } catch (InterruptedException ignored) {
                    }
                    continue;
                }
                if (!wait) return current.tryAcquire() ? queue.poll() : null;
            }
            try {
                current.acquire();
            } catch (InterruptedException ignored) {
                continue;
            }
            synchronized (lock) {
                if (!running.get()) return null;
                Object task = queue.poll();
                if (task != null) return task;
            }
        }
    }

    public void wakeForStop() {
        synchronized (lock) {
            if (semaphore != null) semaphore.release(Math.max(1, workers.size()));
            lock.notifyAll();
        }
    }

    public void stopped() {
        synchronized (lock) {
            if (block != null) {
                try {
                    free.invoke(block);
                } catch (ReflectiveOperationException exception) {
                    throw failure("free Voxy's worker block", exception);
                }
            }
            semaphore = null;
            block = null;
            free = null;
            disabled = false;
            lock.notifyAll();
        }
    }

    private void initialize() {
        if (disabled || semaphore != null) return;
        try {
            ClassLoader loader = RoxyLegacyWorkerGate.class.getClassLoader();
            Class<?> common = Class.forName("me.cortex.voxy.commonImpl.VoxyCommon", false, loader);
            Object instance = common.getMethod("getInstance").invoke(null);
            if (instance == null) return;
            Class<?> configClass = Class.forName("me.cortex.voxy.client.config.VoxyConfig", false, loader);
            Object config = configClass.getField("CONFIG").get(null);
            if (config == null) return;
            if (configClass.getField("dontUseSodiumBuilderThreads").getBoolean(config)) {
                disabled = true;
                return;
            }
            Object pool = instance.getClass().getMethod("getThreadPool").invoke(instance);
            if (pool == null) return;
            Field group = pool.getClass().getField("groupSemaphore");
            Object manager = group.get(pool);
            Object newBlock = manager.getClass().getMethod("createBlock").invoke(manager);
            Class<?> blockType = Class.forName("me.cortex.voxy.common.thread.MultiThreadPrioritySemaphore$Block", false, loader);
            Class<?> wrapper = Class.forName("me.cortex.voxy.client.compat.SemaphoreBlockImpersonator", false, loader);
            Constructor<?> constructor = wrapper.getConstructor(blockType);
            Semaphore newSemaphore;
            try {
                newSemaphore = (Semaphore) constructor.newInstance(newBlock);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                blockType.getMethod("free").invoke(newBlock);
                throw exception;
            }
            Method release = blockType.getMethod("free");
            int pending = queue.size();
            if (pending != 0) newSemaphore.release(pending);
            try {
                manager.getClass().getMethod("roxy$wakePending", blockType).invoke(manager, newBlock);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                release.invoke(newBlock);
                throw exception;
            }
            block = newBlock;
            free = release;
            semaphore = newSemaphore;
        } catch (ReflectiveOperationException | LinkageError exception) {
            throw failure("initialize Voxy's shared worker block", exception);
        }
    }

    private static IllegalStateException failure(String action, Throwable exception) {
        Throwable cause = exception instanceof InvocationTargetException invocation && invocation.getCause() != null
                ? invocation.getCause() : exception;
        return new IllegalStateException("Roxy could not " + action, cause);
    }
}
