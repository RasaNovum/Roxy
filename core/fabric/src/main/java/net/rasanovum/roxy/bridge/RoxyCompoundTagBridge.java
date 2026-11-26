package net.rasanovum.roxy.bridge;

import net.minecraft.nbt.CompoundTag;
import net.rasanovum.rosetta.nbt.NbtCompat;

import java.util.Optional;

public final class RoxyCompoundTagBridge {
    private RoxyCompoundTagBridge() {
    }

    public static int getInt(Object compoundTag, String key, int fallback) {
        if (!(compoundTag instanceof CompoundTag tag)) return fallback;
        return NbtCompat.getInt(tag, key, fallback);
    }

    public static Optional<?> getCompound(Object compoundTag, String key) {
        if (!(compoundTag instanceof CompoundTag tag) || !tag.contains(key, 10)) return Optional.empty();
        return Optional.ofNullable(NbtCompat.getCompound(tag, key));
    }

    public static Optional<?> getList(Object compoundTag, String key) {
        if (!(compoundTag instanceof CompoundTag tag) || !tag.contains(key, 9)) return Optional.empty();
        return Optional.ofNullable(tag.get(key));
    }

    public static Optional<?> getByteArray(Object compoundTag, String key) {
        if (!(compoundTag instanceof CompoundTag tag) || !tag.contains(key, 7)) return Optional.empty();
        return Optional.ofNullable(NbtCompat.getByteArray(tag, key));
    }

    public static String getString(Object compoundTag, String key, String fallback) {
        if (!(compoundTag instanceof CompoundTag tag)) return fallback;
        return NbtCompat.getString(tag, key, fallback);
    }
}
