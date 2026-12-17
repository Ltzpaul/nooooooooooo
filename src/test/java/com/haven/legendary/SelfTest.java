package com.haven.legendary;

import com.haven.legendary.util.ItemSigner;
import com.haven.legendary.util.StackMath;
import com.haven.legendary.util.StackMath.Mode;

/**
 * Dependency-free self-test for the pure-Java logic (no Bukkit needed).
 * Run:  javac -d /tmp/t src/main/java/com/haven/legendary/util/StackMath.java \
 *             src/main/java/com/haven/legendary/util/ItemSigner.java src/test/java/com/haven/legendary/SelfTest.java
 *       java -cp /tmp/t com.haven.legendary.SelfTest
 */
public final class SelfTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    private static boolean throwsArith(Runnable r) {
        try { r.run(); return false; } catch (ArithmeticException e) { return true; }
    }

    public static void main(String[] args) {
        // ---- speed formulas
        check("NONE never speeds up", StackMath.speedFactor(Mode.NONE, 1_000_000L, 0.5, 2.5) == 1.0);
        check("count 1 -> factor 1.0", StackMath.speedFactor(Mode.LOG, 1, 0.5, 2.5) == 1.0);
        double log8 = StackMath.speedFactor(Mode.LOG, 8, 0.5, 100);
        check("LOG: 8 spawners -> 1 + 0.5*3 = 2.5", Math.abs(log8 - 2.5) < 1e-9);
        check("LOG capped at max multiplier (1000 -> 2.5)", StackMath.speedFactor(Mode.LOG, 1000, 0.5, 2.5) == 2.5);
        check("LOG capped for Long.MAX_VALUE stack", StackMath.speedFactor(Mode.LOG, Long.MAX_VALUE, 0.5, 2.5) == 2.5);
        check("LINEAR capped for 1e12 stack", StackMath.speedFactor(Mode.LINEAR, 1_000_000_000_000L, 0.5, 2.5) == 2.5);
        check("SQRT capped for 1e9 stack", StackMath.speedFactor(Mode.SQRT, 1_000_000_000L, 0.5, 2.5) == 2.5);
        check("factor never below 1 (negative coefficient)", StackMath.speedFactor(Mode.LOG, 50, -3.0, 2.5) == 1.0);
        check("max multiplier < 1 is treated as 1", StackMath.speedFactor(Mode.LINEAR, 50, 1.0, 0.1) == 1.0);
        boolean monotonic = true;
        double prev = 0;
        for (long c = 1; c <= 100_000; c *= 3) {
            double f = StackMath.speedFactor(Mode.LOG, c, 0.5, 50);
            if (f < prev) monotonic = false;
            prev = f;
        }
        check("LOG factor is monotonic non-decreasing", monotonic);

        // ---- delay floor: a huge stack can never push the delay under the floor
        double f = StackMath.speedFactor(Mode.LINEAR, Long.MAX_VALUE, 1.0, 1_000_000.0);
        check("delay never below absolute floor (160)", StackMath.scaleDelay(400, f, 160) == 160);
        check("scaleDelay keeps base when factor 1", StackMath.scaleDelay(400, 1.0, 160) == 400);
        check("scaleDelay floor at least 1 tick", StackMath.scaleDelay(5, 100.0, 0) >= 1);
        // simulated worst case: default config, stack of Long.MAX_VALUE
        double fDefault = StackMath.speedFactor(Mode.LOG, Long.MAX_VALUE, 0.5, 2.5);
        int minDelay = StackMath.scaleDelay(400, fDefault, 160);
        check("default config, stack Long.MAX: min delay >= 160 ticks (8 s)", minDelay >= 160);
        double mobsPerMinuteMax = (20.0 * 60.0 / minDelay) * 2; // spawn-count 2 per cycle, NOT multiplied by stack
        check("default config worst case <= 15 mob attempts per minute regardless of stack", mobsPerMinuteMax <= 15.0);

        // ---- overflow safety
        check("addExact simple", StackMath.addExact(1000, 1, -1) == 1001);
        check("addExact up to Long.MAX_VALUE", StackMath.addExact(Long.MAX_VALUE - 1, 1, -1) == Long.MAX_VALUE);
        check("addExact overflow rejected", throwsArith(() -> StackMath.addExact(Long.MAX_VALUE, 1, -1)));
        check("addExact honours max-stack", throwsArith(() -> StackMath.addExact(90, 11, 100)));
        check("addExact at exactly max-stack ok", StackMath.addExact(90, 10, 100) == 100);
        check("addExact rejects negatives", throwsArith(() -> StackMath.addExact(5, -1, -1)));
        check("multiplyExact overflow rejected", throwsArith(() -> StackMath.multiplyExact(Long.MAX_VALUE, 2)));
        check("multiplyExact 1000 x 64", StackMath.multiplyExact(1000, 64) == 64000L);

        // ---- merge / split round-trip (what stacking + breaking does to the count)
        long total = 0;
        for (int i = 0; i < 1000; i++) total = StackMath.addExact(total == 0 ? 1 : total, 1, -1) ;
        check("1000 merges of single spawners -> 1001 (start 1)", total == 1001);

        // ---- signatures
        ItemSigner a = new ItemSigner("secret-A-secret-A-secret-A-secret-A".getBytes());
        ItemSigner b = new ItemSigner("secret-B-secret-B-secret-B-secret-B".getBytes());
        String sig = a.sign("S|zombie|1000");
        check("signature verifies", a.verify("S|zombie|1000", sig));
        check("tampered count fails", !a.verify("S|zombie|1000000", sig));
        check("tampered mob type fails", !a.verify("S|creeper|1000", sig));
        check("other server key fails", !b.verify("S|zombie|1000", sig));
        check("null signature fails", !a.verify("S|zombie|1000", null));
        check("empty signature fails", !a.verify("S|zombie|1000", ""));
        check("signature is deterministic", sig.equals(a.sign("S|zombie|1000")));
        check("signature length 32 hex", sig.length() == 32 && sig.matches("[0-9a-f]{32}"));
        check("weapon payload level tamper fails",
                !a.verify("W|excalibur|3|abc", a.sign("W|excalibur|1|abc")));

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
