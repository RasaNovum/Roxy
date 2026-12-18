package net.rasanovum.roxy.fabric;

import net.rasanovum.roxy.core.RoxyTargetProfile;

public final class RoxyFabricTarget {
    private RoxyFabricTarget() {
    }

    public static String mcVersion() {
        //? if <=1.20.1 {
        /*return "1.20.1";
        *///?} else {
        return "1.21.1";
        //?}
    }

    public static String cacheFingerprint() {
        //? if <=1.20.1 {
        /*return "phase4-1201-6";
        *///?} else {
        return "phase4-1211-4";
        //?}
    }

    public static RoxyTargetProfile targetProfile(String runtimeNamespace) {
        //? if <=1.20.1 {
        /*return RoxyTargetProfile.fabric1201(runtimeNamespace);
        *///?} else {
        return RoxyTargetProfile.fabric1211(runtimeNamespace);
        //?}
    }
}
