package com.example.cmdback.client;

public class WheelState {
    public static boolean open = false;
    public static int selected = -1;
    public static final String[] commands = new String[]{"", "", ""};
    public static volatile boolean loopEnabled = false;
}