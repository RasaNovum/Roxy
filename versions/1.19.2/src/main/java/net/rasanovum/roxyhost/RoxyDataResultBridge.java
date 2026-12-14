package net.rasanovum.roxyhost;

import com.mojang.serialization.DataResult;

public final class RoxyDataResultBridge {
    private RoxyDataResultBridge() {
    }

    public static boolean isError(DataResult<?> result) {
        return result.error().isPresent();
    }

    public static boolean hasResultOrPartial(DataResult<?> result) {
        return result.resultOrPartial(message -> {}).isPresent();
    }

    public static Object getOrThrow(DataResult<?> result) {
        return result.result().orElseThrow(() -> failure(result));
    }

    public static Object getPartialOrThrow(DataResult<?> result) {
        return result.resultOrPartial(message -> {}).orElseThrow(() -> failure(result));
    }

    private static IllegalStateException failure(DataResult<?> result) {
        return new IllegalStateException(result.error().map(DataResult.PartialResult::message).orElse("Missing result"));
    }
}
