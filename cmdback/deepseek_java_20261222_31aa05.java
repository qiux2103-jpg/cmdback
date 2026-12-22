package com.example.cmdback.client;

import com.example.cmdback.AwakenHandler;
import com.example.cmdback.CommandSlotsData;
import com.example.cmdback.Trigger;
import com.example.cmdback.UltimateHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = "cmdback", value = Dist.CLIENT)
public class ClientEvents {
    private static final long[] triggerStart = new long[]{-1L, -1L, -1L};
    private static final boolean[] pendingTrigger = new boolean[]{false, false, false};
    private static final long TRIGGER_MS = 700L;

    private static final float TAU = (float) (Math.PI * 2.0D);
    private static final float IDLE_RADIUS = 0.62F;
    private static final float IDLE_CENTER_Z = -0.95F;
    private static final float IDLE_CENTER_Y = 1.90F;
    private static final float IDLE_SPIN = 0.18F;

    private static final float FRONT_X = -0.72F;
    private static final float FRONT_Y = 2.00F;
    private static final float FRONT_Z = 0.85F;

    private static final float BASE_SCALE = 0.38F;
    private static final float MAX_SCALE = 1.65F;

    private static final float AWAKEN_HAND_X = -0.35F;
    private static final float AWAKEN_HAND_Y = 1.85F;
    private static final float AWAKEN_HAND_Z = 0.10F;
    private static final float AWAKEN_RADIUS = 0.18F;
    private static final float AWAKEN_SCALE = BASE_SCALE * 0.55F;
    private static final float AWAKEN_TOP_Y = 2.80F;
    private static final float AWAKEN_TOP_SCALE = 1.20F;
    private static final float AWAKEN_LOOP_SCALE = AWAKEN_SCALE * 3.6F;

    private static final Map<UUID, float[]> savedArm = new HashMap<>();

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        if (mc.getSingleplayerServer() != null && mc.player.tickCount % 20 == 0) {
            var server = mc.getSingleplayerServer();
            UUID uuid = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (sp != null) {
                    CommandSlotsData data = CommandSlotsData.get(sp.serverLevel());
                    String[] cmds = new String[3];
                    for (int i = 0; i < 3; i++) {
                        cmds[i] = data.get(uuid, i);
                    }
                    boolean loop = data.isLoopEnabled();
                    long awakenEnd = AwakenHandler.isActive(sp) ? AwakenHandler.getEndTime(sp) : 0L;
                    mc.execute(() -> {
                        for (int i = 0; i < 3; i++) {
                            WheelState.commands[i] = cmds[i];
                        }
                        WheelState.loopEnabled = loop;
                        AwakenClientState.endTime = awakenEnd;
                    });
                }
            });
        }

        long now = System.currentTimeMillis();

        for (int i = 0; i < 3; i++) {
            if (pendingTrigger[i] && triggerStart[i] > 0L && now - triggerStart[i] >= TRIGGER_MS / 2L) {
                pendingTrigger[i] = false;
                executeTrigger(mc, i);
            }
        }

        if (mc.screen != null) {
            return;
        }

        while (KeyBindings.LOOP_TOGGLE.consumeClick()) {
            if (mc.player != null) {
                mc.player.connection.sendCommand("cmdback loop toggle");
            }
        }

        while (KeyBindings.AWAKEN.consumeClick()) {
            if (!AwakenClientState.isActive() && mc.getSingleplayerServer() != null) {
                AwakenClientState.endTime = System.currentTimeMillis() + 30000L;
                var server = mc.getSingleplayerServer();
                UUID uuid = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    if (sp != null) {
                        AwakenHandler.start(sp);
                    }
                });
            }
        }

        if (WheelState.open) {
            if (!KeyBindings.WHEEL.isDown()) {
                int selected = WheelState.selected;
                WheelState.open = false;
                WheelState.selected = -1;
                mc.mouseHandler.grabMouse();
                if (selected >= 0) {
                    request(mc, selected);
                }
            } else {
                updateSelection(mc);
            }
            return;
        }

        while (KeyBindings.EDIT.consumeClick()) {
            mc.setScreen(new CommandEditScreen());
            return;
        }

        if (KeyBindings.WHEEL.isDown()) {
            WheelState.open = true;
            WheelState.selected = -1;
            mc.mouseHandler.releaseMouse();
            updateSelection(mc);
        }

        while (KeyBindings.ULTIMATE.consumeClick()) {
            if (!UltimateState.isActive() && mc.getSingleplayerServer() != null) {
                UltimateState.startTime = System.currentTimeMillis();
                var server = mc.getSingleplayerServer();
                UUID uuid = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    if (sp != null) {
                        UltimateHandler.start(sp);
                    }
                });
            }
        }
    }

    private static void updateSelection(Minecraft mc) {
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        double screenWidth = mc.getWindow().getScreenWidth();
        double screenHeight = mc.getWindow().getScreenHeight();

        double mouseX = mc.mouseHandler.xpos() * width / screenWidth;
        double mouseY = mc.mouseHandler.ypos() * height / screenHeight;

        int best = -1;
        double bestDistance = 34.0D * 34.0D;

        for (int i = 0; i < 3; i++) {
            double x = WheelOverlay.slotX(i, width);
            double y = WheelOverlay.slotY(i, height);
            double dx = mouseX - x;
            double dy = mouseY - y;
            double distance = dx * dx + dy * dy;

            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }

        WheelState.selected = best;
    }

    private static void request(Minecraft mc, int slot) {
        long now = System.currentTimeMillis();

        if (triggerStart[slot] > 0L && now - triggerStart[slot] < TRIGGER_MS) {
            return;
        }

        triggerStart[slot] = now;
        pendingTrigger[slot] = true;
    }

    private static void executeTrigger(Minecraft mc, int slot) {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            return;
        }

        UUID uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                Trigger.trigger(sp, slot);
            }
        });
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (!UltimateState.isActive()) {
            return;
        }
        var entity = event.getEntity();
        var model = event.getRenderer().getModel();
        UUID uuid = entity.getUUID();
        savedArm.put(uuid, new float[]{
            model.rightArm.xRot,
            model.rightArm.yRot,
            model.rightArm.zRot
        });
        model.rightArm.xRot = -1.5F;
        model.rightArm.yRot = 0.0F;
        model.rightArm.zRot = -0.1F;
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        UUID uuid = event.getEntity().getUUID();
        float[] saved = savedArm.remove(uuid);
        if (saved == null) {
            return;
        }
        var model = event.getRenderer().getModel();
        model.rightArm.xRot = saved[0];
        model.rightArm.yRot = saved[1];
        model.rightArm.zRot = saved[2];
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (!UltimateState.isActive()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.translate(0.0D, -0.15D, -0.35D);
        pose.mulPose(Axis.XP.rotationDegrees(-50.0F));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !AwakenClientState.isActive()) {
            return;
        }

        Player player = mc.player;
        float yRot = player.getYHeadRot();
        float rad = (float) Math.toRadians(yRot);
        double leftX = Math.cos(rad);
        double leftZ = Math.sin(rad);
        double frontX = -Math.sin(rad);
        double frontZ = Math.cos(rad);

        double eyeX = player.getX() + leftX * 0.12D + frontX * 0.25D;
        double eyeY = player.getY() + player.getEyeHeight();
        double eyeZ = player.getZ() + leftZ * 0.12D + frontZ * 0.25D;

        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        var buffer = mc.renderBuffers().bufferSource();

        pose.pushPose();
        pose.translate(eyeX - camPos.x, eyeY - camPos.y, eyeZ - camPos.z);
        pose.scale(0.08F, 0.08F, 0.08F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        mc.getBlockRenderer().renderSingleBlock(
            Blocks.WHITE_CONCRETE.defaultBlockState(), pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY
        );
        pose.popPose();

        pose.pushPose();
        pose.translate(eyeX - camPos.x, eyeY - camPos.y, eyeZ - camPos.z);
        pose.scale(0.14F, 0.14F, 0.14F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        mc.getBlockRenderer().renderSingleBlock(
            Blocks.WHITE_STAINED_GLASS.defaultBlockState(), pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY
        );
        pose.popPose();

        buffer.endBatch();
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Post event) {
        var player = event.getEntity();
        PoseStack pose = event.getPoseStack();
        var buffer = Minecraft.getInstance().renderBuffers().bufferSource();
        int light = LightTexture.FULL_BRIGHT;
        long now = System.currentTimeMillis();

        BlockState[] states = new BlockState[]{
            Blocks.COMMAND_BLOCK.defaultBlockState(),
            Blocks.CHAIN_COMMAND_BLOCK.defaultBlockState(),
            Blocks.REPEATING_COMMAND_BLOCK.defaultBlockState()
        };

        float idleTime = (now % 600000L) / 1000.0F * IDLE_SPIN;
        float selfYaw = (now % 360000L) * 0.01F;

        boolean ultimate = UltimateState.isActive();
        boolean awaken = AwakenClientState.isActive();
        float ultimateProgress = UltimateState.progress();
        long ultimateElapsed = ultimate ? now - UltimateState.startTime : 0L;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-player.getYRot()));
        renderFloatingText(player, pose, now);
        pose.popPose();

        pose.pushPose();

        for (int i = 0; i < 3; i++) {
            float angle = idleTime + i * TAU / 3.0F;

            float idleX = Mth.cos(angle) * IDLE_RADIUS;
            float idleZ = IDLE_CENTER_Z + Mth.sin(angle) * IDLE_RADIUS;
            float idleY = IDLE_CENTER_Y + Mth.sin(idleTime * 2.0F + i) * 0.06F;

            float x = idleX;
            float y = idleY;
            float z = idleZ;
            float scale = BASE_SCALE;
            float extraYaw = 0.0F;

            if (ultimate) {
                float move;
                if (ultimateProgress < 0.2F) {
                    move = ultimateProgress / 0.2F;
                } else if (ultimateProgress < 0.8F) {
                    move = 1.0F;
                } else {
                    move = 1.0F - (ultimateProgress - 0.8F) / 0.2F;
                }
                move = Mth.clamp(move, 0.0F, 1.0F);

                float spin = (ultimateElapsed / 1000.0F) * 2.8F + i * TAU / 3.0F;
                float smallRadius = 0.36F;
                float targetX = Mth.cos(spin) * smallRadius;
                float targetZ = 1.25F + Mth.sin(spin) * smallRadius;
                float targetY = 1.95F + Mth.sin(spin * 2.0F + i) * 0.05F;

                x = Mth.lerp(move, idleX, targetX);
                y = Mth.lerp(move, idleY, targetY);
                z = Mth.lerp(move, idleZ, targetZ);
                scale = Mth.lerp(move, BASE_SCALE, 0.50F);
                extraYaw = (ultimateElapsed / 1000.0F) * 180.0F + i * 30.0F;
            } else if (awaken && WheelState.loopEnabled) {
                if (i == 2) {
                    x = AWAKEN_HAND_X;
                    y = AWAKEN_HAND_Y;
                    z = AWAKEN_HAND_Z;
                    scale = AWAKEN_LOOP_SCALE;
                    extraYaw = (now / 1000.0F) * 360.0F;
                } else {
                    float cycle = (now % 1000L) / 1000.0F;
                    float spin = (now / 1000.0F) * 2.4F + i * TAU / 3.0F;
                    float startX = AWAKEN_HAND_X + Mth.cos(spin) * AWAKEN_RADIUS;
                    float startZ = AWAKEN_HAND_Z + Mth.sin(spin) * AWAKEN_RADIUS;
                    float startY = AWAKEN_HAND_Y + Mth.sin(spin * 2.0F + i) * 0.04F;

                    x = Mth.lerp(cycle, startX, AWAKEN_HAND_X);
                    y = Mth.lerp(cycle, startY, AWAKEN_HAND_Y);
                    z = Mth.lerp(cycle, startZ, AWAKEN_HAND_Z);
                    scale = Mth.lerp(cycle, AWAKEN_SCALE, 0.0F);
                    extraYaw = (now / 1000.0F) * 180.0F;
                }
            } else if (awaken) {
                float spin = (now / 1000.0F) * 2.4F + i * TAU / 3.0F;
                float handX = AWAKEN_HAND_X + Mth.cos(spin) * AWAKEN_RADIUS;
                float handZ = AWAKEN_HAND_Z + Mth.sin(spin) * AWAKEN_RADIUS;
                float handY = AWAKEN_HAND_Y + Mth.sin(spin * 2.0F + i) * 0.04F;
                float handScale = AWAKEN_SCALE;
                float handYaw = (now / 1000.0F) * 90.0F;

                long start = triggerStart[i];
                if (start > 0L) {
                    long elapsed = now - start;
                    if (elapsed >= 0L && elapsed <= TRIGGER_MS) {
                        float p = elapsed / (float) TRIGGER_MS;
                        float bell = Mth.sin(p * (float) Math.PI);

                        x = Mth.lerp(bell, handX, 0.0F);
                        y = Mth.lerp(bell, handY, AWAKEN_TOP_Y);
                        z = Mth.lerp(bell, handZ, 0.0F);
                        scale = Mth.lerp(bell, handScale, AWAKEN_TOP_SCALE);
                        extraYaw = p * 360.0F;
                    } else {
                        triggerStart[i] = -1L;
                        x = handX;
                        y = handY;
                        z = handZ;
                        scale = handScale;
                        extraYaw = handYaw;
                    }
                } else {
                    x = handX;
                    y = handY;
                    z = handZ;
                    scale = handScale;
                    extraYaw = handYaw;
                }
            } else if (i == 2 && WheelState.loopEnabled) {
                x = -0.90F;
                y = 2.40F;
                z = 0.20F;
                scale = BASE_SCALE * 1.5F;
                extraYaw = (now / 1000.0F) * 120.0F;
            } else {
                long start = triggerStart[i];
                if (start > 0L) {
                    long elapsed = now - start;
                    if (elapsed >= 0L && elapsed <= TRIGGER_MS) {
                        float p = elapsed / (float) TRIGGER_MS;
                        float bell = Mth.sin(p * (float) Math.PI);

                        x = Mth.lerp(bell, idleX, FRONT_X);
                        y = Mth.lerp(bell, idleY, FRONT_Y);
                        z = Mth.lerp(bell, idleZ, FRONT_Z);

                        scale = Mth.lerp(bell, BASE_SCALE, MAX_SCALE);
                        extraYaw = p * 360.0F;
                    } else {
                        triggerStart[i] = -1L;
                    }
                }
            }

            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotationDegrees(selfYaw + extraYaw));
            pose.scale(scale, scale, scale);

            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                states[i], pose, buffer, light, OverlayTexture.NO_OVERLAY
            );

            pose.popPose();
        }

        buffer.endBatch();
        pose.popPose();
    }

    private static void renderFloatingText(Player player, PoseStack pose, long now) {
        Minecraft mc = Minecraft.getInstance();
        float t = (now % 100000L) / 1000.0F;

        for (int i = 0; i < 3; i++) {
            String text = WheelState.commands[i];
            if (text == null || text.isEmpty()) {
                text = "空指令";
            }

            int extra = Math.abs((player.getUUID().hashCode() + i * 31) % 2);

            for (int j = 0; j <= extra; j++) {
                float phase = i * 1.7F + j * 2.3F;
                float angle = t * (0.35F + 0.1F * j) + phase;
                float radius = 1.1F + 0.7F * Mth.sin(t * 0.6F + phase);
                float y = 1.3F + 0.8F * Mth.sin(t * 0.8F + phase * 1.3F);

                float x = Mth.cos(angle) * radius;
                float z = Mth.sin(angle) * radius;

                pose.pushPose();
                pose.translate(x, y, z);
                pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
                float scale = 0.025F;
                pose.scale(-scale, -scale, scale);

                Component comp = Component.literal(text);
                int width = mc.font.width(comp);
                mc.font.draw(pose, comp, -width / 2.0F, 0.0F, 0xFFFFFFFF);

                pose.popPose();
            }
        }
    }
}