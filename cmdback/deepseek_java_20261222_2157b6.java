package com.example.cmdback.client;

public class UltimateState {
    public static long startTime = -1L;
    public static final long DURATION_MS = 3000L;

    public static boolean isActive() {
        return startTime > 0L && System.currentTimeMillis() - startTime < DURATION_MS;
    }

    public static float progress() {
        if (startTime <= 0L) {
            return 0.0F;
        }
        long elapsed = System.currentTimeMillis() - startTime;
        return Math.min(1.0F, elapsed / (float) DURATION_MS);
    }
}