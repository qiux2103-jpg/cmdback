package com.example.cmdback.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class WheelOverlay {
    private static final double RADIUS = 70.0D;

    public static double slotX(int i, int width) {
        double angle = Math.toRadians(-90.0D + i * 120.0D);
        return width / 2.0D + Math.cos(angle) * RADIUS;
    }

    public static double slotY(int i, int height) {
        double angle = Math.toRadians(-90.0D + i * 120.0D);
        return height / 2.0D + Math.sin(angle) * RADIUS;
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!WheelState.open || mc.screen != null) {
            return;
        }

        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int cx = w / 2;
        int cy = h / 2;

        g.fill(cx - 110, cy - 110, cx + 110, cy + 110, 0x66000000);
        outline(g, cx - 110, cy - 110, cx + 110, cy + 110, 0x99FFFFFF);
        g.drawCenteredString(mc.font, Component.literal("命令轮盘"), cx, cy - 100, 0xFFFFFF);
        g.drawCenteredString(mc.font, Component.literal("移动鼠标选择"), cx, cy + 96, 0xCCCCCC);

        for (int i = 0; i < 3; i++) {
            int x = (int) Math.round(slotX(i, w));
            int y = (int) Math.round(slotY(i, h));
            boolean selected = WheelState.selected == i;

            int fill = selected ? 0xCC55FF55 : 0xCC444444;
            int border = selected ? 0xFFFFFFFF : 0x99999999;

            g.fill(x - 22, y - 22, x + 22, y + 22, fill);
            outline(g, x - 22, y - 22, x + 22, y + 22, border);

            g.drawCenteredString(mc.font, Component.literal(String.valueOf(i + 1)), x, y - 8, 0xFFFFFF);

            String command = WheelState.commands[i];
            if (command.length() > 14) {
                command = command.substring(0, 14) + "…";
            }
            g.drawCenteredString(mc.font, Component.literal(command), x, y + 26, 0xDDDDDD);
        }
    }

    private static void outline(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1, x1 + 1, y2, color);
        g.fill(x2 - 1, y1, x2, y2, color);
    }
}