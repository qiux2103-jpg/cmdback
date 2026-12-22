package com.example.cmdback.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class CommandEditScreen extends Screen {
    private final EditBox[] boxes = new EditBox[3];

    public CommandEditScreen() {
        super(Component.literal("命令方块绑定"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 70;

        for (int i = 0; i < 3; i++) {
            EditBox box = new EditBox(this.font, cx - 120, top + i * 44, 240, 20, Component.literal("指令 " + (i + 1)));
            box.setMaxLength(256);
            box.setValue(WheelState.commands[i]);
            this.boxes[i] = box;
            this.addRenderableWidget(box);
        }

        Button save = Button.builder(Component.literal("保存并关闭"), b -> this.save())
            .bounds(cx - 60, top + 150, 120, 20)
            .build();
        this.addRenderableWidget(save);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);

        g.drawCenteredString(this.font, this.title, this.width / 2, 30, 0xFFFFFF);

        for (int i = 0; i < 3; i++) {
            g.drawString(this.font, Component.literal("槽位 " + (i + 1)), this.boxes[i].getX(), this.boxes[i].getY() - 12, 0xFFFFFF, false);
        }

        g.drawString(this.font, Component.literal("输入指令。不要带斜杠。"), this.width / 2 - 120, this.boxes[2].getY() + 32, 0xCCCCCC, false);
    }

    private void save() {
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }

        for (int i = 0; i < 3; i++) {
            String value = this.boxes[i].getValue().trim();
            if (value.startsWith("/")) {
                value = value.substring(1);
            }

            WheelState.commands[i] = value;

            if (value.isEmpty()) {
                this.minecraft.player.connection.sendCommand("cmdback clear " + (i + 1));
            } else {
                this.minecraft.player.connection.sendCommand("cmdback set " + (i + 1) + " " + value);
            }
        }

        this.minecraft.setScreen(null);
    }
}