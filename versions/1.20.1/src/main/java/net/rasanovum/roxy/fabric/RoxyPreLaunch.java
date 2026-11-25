package net.rasanovum.roxy.fabric;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class RoxyPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        RoxyFabricBootstrap.registerMixins();
    }
}
