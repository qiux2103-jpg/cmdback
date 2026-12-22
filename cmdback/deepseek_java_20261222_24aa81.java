package com.example.cmdback;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingAttackEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = "cmdback")
public class AwakenHandler {
    private static final long DURATION_MS = 30000L;
    private static final long DEFAULT_COOLDOWN_MS = 300000L;
    private static final long MIN_COOLDOWN_MS = 10000L;

    private static final Map<UUID, Long> endTimes = new HashMap<>();
    private static final Map<UUID, Long> cooldownUntil = new HashMap<>();
    private static final Map<UUID, boolean[]> originalAbilities = new HashMap<>();

    private static int loopTick = 0;

    public static boolean isActive(ServerPlayer player) {
        Long end = endTimes.get(player.getUUID());
        return end != null && System.currentTimeMillis() < end;
    }

    public static long getEndTime(ServerPlayer player) {
        Long end = endTimes.get(player.getUUID());
        return end != null ? end : 0L;
    }

    public static long getCooldownRemaining(ServerPlayer player) {
        Long until = cooldownUntil.get(player.getUUID());
        if (until == null) {
            return 0L;
        }
        return Math.max(0L, until - System.currentTimeMillis());
    }

    private static long getCooldownMs(ServerPlayer player) {
        CommandSlotsData data = CommandSlotsData.get(player.serverLevel());
        return Math.max(MIN_COOLDOWN_MS, data.getAwakenCooldownSeconds() * 1000L);
    }

    public static void start(ServerPlayer player) {
        UUID uuid = player.getUUID();

        if (isActive(player)) {
            return;
        }

        long remaining = getCooldownRemaining(player);
        if (remaining > 0L) {
            long sec = remaining / 1000L + 1L;
            player.displayClientMessage(Component.literal("觉醒技冷却中，剩余 " + sec + " 秒"), true);
            return;
        }

        boolean[] original = new boolean[]{
            player.getAbilities().mayfly,
            player.getAbilities().flying
        };
        originalAbilities.put(uuid, original);
        endTimes.put(uuid, System.currentTimeMillis() + DURATION_MS);

        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.displayClientMessage(Component.literal("觉醒技发动：30秒创造飞行与无敌"), true);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }

        loopTick++;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            CommandSlotsData data = CommandSlotsData.get(player.serverLevel());
            if (!data.isLoopEnabled()) {
                continue;
            }

            if (isActive(player)) {
                Trigger.trigger(player, 2);
            } else if (loopTick % 40 == 0) {
                Trigger.trigger(player, 2);
            }
        }

        if (endTimes.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Long>> iterator = endTimes.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, Long> entry = iterator.next();
            UUID uuid = entry.getKey();
            long end = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);

            if (now >= end) {
                if (player != null) {
                    boolean[] original = originalAbilities.remove(uuid);
                    if (original != null) {
                        player.getAbilities().mayfly = original[0];
                        player.getAbilities().flying = original[1];
                        player.onUpdateAbilities();
                    }
                    cooldownUntil.put(uuid, now + getCooldownMs(player));
                    player.displayClientMessage(Component.literal("觉醒技结束"), true);
                } else {
                    cooldownUntil.put(uuid, now + DEFAULT_COOLDOWN_MS);
                }
                iterator.remove();
                continue;
            }

            if (player != null) {
                spawnEyeParticles(player);
            }
        }
    }

    private static void spawnEyeParticles(ServerPlayer player) {
        float yRot = player.getYHeadRot();
        float rad = (float) Math.toRadians(yRot);
        double leftX = Math.cos(rad);
        double leftZ = Math.sin(rad);
        double frontX = -Math.sin(rad);
        double frontZ = Math.cos(rad);

        double eyeX = player.getX() + leftX * 0.12D + frontX * 0.25D;
        double eyeY = player.getY() + player.getEyeHeight();
        double eyeZ = player.getZ() + leftZ * 0.12D + frontZ * 0.25D;

        DustParticleOptions particle = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 0.9F);
        player.level().sendParticles(particle, eyeX, eyeY, eyeZ, 3, 0.02D, 0.02D, 0.02D, 0.0D);
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
            player.clearFire();
        }
    }
}