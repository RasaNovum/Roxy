package net.rasanovum.roxy.fabric;

import net.rasanovum.roxy.core.RoxyTargetProfile;

public final class RoxyFabricTarget {
    private RoxyFabricTarget() {
    }

    public static String mcVersion() {
        return "1.20.1";
    }

    public static String cacheFingerprint() {
        return "phase4-1201-6";
    }

    public static RoxyTargetProfile targetProfile(String runtimeNamespace) {
        return RoxyTargetProfile.fabric1201(runtimeNamespace);
    }
}
