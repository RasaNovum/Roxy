package net.rasanovum.roxyhost;

import net.minecraft.client.Minecraft;

public final class RoxyLegacyClientBridge {
    private RoxyLegacyClientBridge() {
    }

    public static int fps(Minecraft minecraft) {
        try {
            var field = Minecraft.class.getDeclaredField("fps");
            field.setAccessible(true);
            return field.getInt(null);
        } catch (ReflectiveOperationException exception) {
            return 0;
        }
    }
}
