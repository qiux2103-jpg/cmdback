package com.example.cmdback.client;

public class AwakenClientState {
    public static volatile long endTime = 0L;

    public static boolean isActive() {
        return System.currentTimeMillis() < endTime;
    }
}