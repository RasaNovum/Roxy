package net.rasanovum.roxy.bridge;

import net.minecraft.nbt.CompoundTag;

import java.util.Optional;

public final class RoxyCompoundTagBridge {
    private RoxyCompoundTagBridge() {
    }

    public static int getInt(Object compoundTag, String key, int fallback) {
        if (!(compoundTag instanceof CompoundTag tag) || !tag.contains(key, 99)) return fallback;
        return tag.getInt(key);
    }

    public static Optional<?> getCompound(Object compoundTag, String key) {
        if (!(compoundTag instanceof CompoundTag tag) || !tag.contains(key, 10)) return Optional.empty();
        return Optional.ofNullable(tag.getCompound(key));
    }

    public static Optional<?> getList(Object compoundTag, String key) {
        if (!(compoundTag instanceof CompoundTag tag) || !tag.contains(key, 9)) return Optional.empty();
        return Optional.ofNullable(tag.get(key));
    }

    public static Optional<?> getByteArray(Object compoundTag, String key) {
        if (!(compoundTag instanceof CompoundTag tag) || !tag.contains(key, 7)) return Optional.empty();
        return Optional.ofNullable(tag.getByteArray(key));
    }

    public static String getString(Object compoundTag, String key, String fallback) {
        if (!(compoundTag instanceof CompoundTag tag) || !tag.contains(key, 8)) return fallback;
        return tag.getString(key);
    }
}
