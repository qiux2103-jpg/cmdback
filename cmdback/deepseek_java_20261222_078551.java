package com.example.cmdback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.joml.Vector3f;

import java.util.UUID;

@EventBusSubscriber(modid = "cmdback")
public class UltimateHandler {
    private static final long DURATION_MS = 3000L;
    private static UUID activePlayer = null;
    private static long startTime = 0L;
    private static boolean breakBlocks = false;
    private static int tickCounter = 0;

    public static void start(ServerPlayer player) {
        if (activePlayer != null && System.currentTimeMillis() - startTime < DURATION_MS) {
            return;
        }
        activePlayer = player.getUUID();
        startTime = System.currentTimeMillis();
        breakBlocks = CommandSlotsData.get(player.serverLevel()).isBreakBlocks();
        tickCounter = 0;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (activePlayer == null) {
            return;
        }

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            activePlayer = null;
            return;
        }

        long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed >= DURATION_MS) {
            activePlayer = null;
            return;
        }

        ServerPlayer player = server.getPlayerList().getPlayer(activePlayer);
        if (player == null) {
            activePlayer = null;
            return;
        }

        ServerLevel level = player.serverLevel();
        float progress = elapsed / (float) DURATION_MS;
        double radius = 0.5D + progress * 3.5D;

        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            horizontal = horizontal.normalize();
        }

        Vec3 center = player.position().add(horizontal.scale(1.2D)).add(0.0D, 1.9D, 0.0D);
        tickCounter++;

        if (tickCounter % 2 == 0) {
            spawnCylinder(level, center, radius, 2.5D, progress);
        }

        if (elapsed < 1000L && tickCounter % 2 == 0) {
            spawnMachRings(level, center, radius, progress);
        }

        if (tickCounter % 10 == 0) {
            damageEntities(level, player, center, radius);
        }

        if (breakBlocks && tickCounter % 4 == 0) {
            breakBlocks(level, center, radius);
        }
    }

    private static void damageEntities(ServerLevel level, ServerPlayer player, Vec3 center, double radius) {
        AABB box = new AABB(
            center.x - radius, center.y - 1.0D, center.z - radius,
            center.x + radius, center.y + 2.5D, center.z + radius
        );

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (entity == player) {
                continue;
            }
            entity.hurt(player.damageSources().playerAttack(player), 6.0F);
            Vec3 push = entity.position().subtract(center);
            if (push.lengthSqr() > 1.0E-4D) {
                push = push.normalize().scale(0.6D);
                entity.push(push.x, 0.25D, push.z);
            }
        }
    }

    private static void breakBlocks(ServerLevel level, Vec3 center, double radius) {
        for (int i = 0; i < 40; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double r = level.random.nextDouble() * radius;
            double y = level.random.nextDouble() * 2.5D;
            BlockPos pos = BlockPos.containing(
                center.x + Math.cos(angle) * r,
                center.y - 1.0D + y,
                center.z + Math.sin(angle) * r
            );

            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.liquid()) {
                continue;
            }

            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0.0F || hardness > 50.0F) {
                continue;
            }

            level.destroyBlock(pos, false);
        }
    }

    private static void spawnCylinder(ServerLevel level, Vec3 center, double radius, double height, float progress) {
        int segments = 24;
        int layers = 4;

        for (int layer = 0; layer < layers; layer++) {
            double y = center.y - 1.0D + (height / (layers - 1)) * layer;
            for (int i = 0; i < segments; i++) {
                double angle = (Math.PI * 2.0D / segments) * i + progress * 4.0D;
                double x = center.x + Math.cos(angle) * radius;
                double z = center.z + Math.sin(angle) * radius;

                DustParticleOptions particle = rainbowParticle(i + layer * 3 + (int)(progress * 20.0F));
                level.sendParticles(particle, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static void spawnMachRings(ServerLevel level, Vec3 center, double radius, float progress) {
        int segments = 32;
        double ringRadius = radius * 1.25D;

        for (int ring = 0; ring < 3; ring++) {
            double y = center.y - 0.6D + ring * 0.7D;
            for (int i = 0; i < segments; i++) {
                double angle = (Math.PI * 2.0D / segments) * i;
                double x = center.x + Math.cos(angle) * ringRadius;
                double z = center.z + Math.sin(angle) * ringRadius;

                DustParticleOptions particle = rainbowParticle(i + ring * 5 + (int)(progress * 30.0F));
                level.sendParticles(particle, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private static DustParticleOptions rainbowParticle(int index) {
        float[][] colors = new float[][]{
            {1.0F, 0.0F, 0.0F},
            {1.0F, 0.5F, 0.0F},
            {1.0F, 1.0F, 0.0F},
            {0.0F, 1.0F, 0.0F},
            {0.0F, 1.0F, 1.0F},
            {0.0F, 0.0F, 1.0F},
            {0.6F, 0.0F, 1.0F}
        };
        float[] c = colors[Math.floorMod(index, colors.length)];
        return new DustParticleOptions(new Vector3f(c[0], c[1], c[2]), 1.2F);
    }
}