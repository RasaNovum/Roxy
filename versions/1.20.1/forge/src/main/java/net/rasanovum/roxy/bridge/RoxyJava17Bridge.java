package net.rasanovum.roxy.bridge;

public final class RoxyJava17Bridge {
    private RoxyJava17Bridge() {
    }

    public static int compress(int value, int mask) {
        int result = 0;
        int destination = 1;
        while (mask != 0) {
            int bit = mask & -mask;
            if ((value & bit) != 0) result |= destination;
            mask &= mask - 1;
            destination <<= 1;
        }
        return result;
    }

    public static int expand(int value, int mask) {
        int result = 0;
        int source = 1;
        while (mask != 0) {
            int bit = mask & -mask;
            if ((value & source) != 0) result |= bit;
            mask &= mask - 1;
            source <<= 1;
        }
        return result;
    }

    public static long expand(long value, long mask) {
        long result = 0;
        long source = 1;
        while (mask != 0) {
            long bit = mask & -mask;
            if ((value & source) != 0) result |= bit;
            mask &= mask - 1;
            source <<= 1;
        }
        return result;
    }

    public static float clamp(float value, float min, float max) {
        if (Float.isNaN(min)) throw new IllegalArgumentException("min is NaN");
        if (Float.isNaN(max)) throw new IllegalArgumentException("max is NaN");
        if (Float.compare(min, max) > 0) throw new IllegalArgumentException(min + " > " + max);
        return Math.min(max, Math.max(value, min));
    }

    public static int clamp(long value, int min, int max) {
        if (min > max) throw new IllegalArgumentException(min + " > " + max);
        return (int) Math.min((long) max, Math.max(value, (long) min));
    }
}
