package com.haven.legendary.util;

import java.util.Locale;

/** Pure maths for spawner stacks (no Bukkit dependency, unit-testable). */
public final class StackMath {
    public enum Mode {
        NONE, LOG, SQRT, LINEAR;

        public static Mode parse(String s, Mode def) {
            if (s == null) return def;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return def;
            }
        }
    }

    private StackMath() {}

    /** Speed factor (>= 1.0, <= maxMultiplier). The stack count never yields a linear speed-up unless LINEAR is chosen. */
    public static double speedFactor(Mode mode, long count, double coefficient, double maxMultiplier) {
        if (mode == Mode.NONE || count <= 1) return 1.0;
        double f;
        switch (mode) {
            case LOG -> f = 1.0 + coefficient * (Math.log((double) count) / Math.log(2.0));
            case SQRT -> f = 1.0 + coefficient * (Math.sqrt((double) count) - 1.0);
            case LINEAR -> f = 1.0 + coefficient * ((double) count - 1.0);
            default -> f = 1.0;
        }
        if (Double.isNaN(f) || f < 1.0) f = 1.0;
        return Math.min(f, Math.max(1.0, maxMultiplier));
    }

    /** Divides a base delay by the factor, never going below the absolute floor (and never below 1). */
    public static int scaleDelay(int baseTicks, double factor, int floorTicks) {
        long v = Math.round(baseTicks / Math.max(1.0, factor));
        long floor = Math.max(1, floorTicks);
        return (int) Math.max(floor, Math.min(Integer.MAX_VALUE, v));
    }

    /** Overflow-safe addition honouring an optional maximum (max <= 0 means unlimited). */
    public static long addExact(long a, long b, long max) {
        if (a < 0 || b < 0) throw new ArithmeticException("negative stack amount");
        long r = Math.addExact(a, b);
        if (max > 0 && r > max) throw new ArithmeticException("stack limit exceeded");
        return r;
    }

    public static long multiplyExact(long a, long b) {
        return Math.multiplyExact(a, b);
    }
}
