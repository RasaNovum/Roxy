package net.rasanovum.roxyhost;

import org.lwjgl.system.JNI;
import org.lwjgl.system.Library;
import org.lwjgl.system.SharedLibrary;

public final class RoxyLegacyNativeBridge {
    private RoxyLegacyNativeBridge() {
    }

    private static final class Kernel {
        private static final SharedLibrary LIBRARY = Library.loadNative(RoxyLegacyNativeBridge.class, "org.lwjgl", "kernel32");
        private static final long CURRENT_THREAD = LIBRARY.getFunctionAddress("GetCurrentThread");
    }

    public static SharedLibrary kernel32() {
        return Kernel.LIBRARY;
    }

    public static long currentThread() {
        return JNI.callP(Kernel.CURRENT_THREAD);
    }

    public static long optionalAddress(SharedLibrary library, String name) {
        return library.getFunctionAddress(name);
    }
}
