package com.example.cmdback;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingAttackEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = "cmdback")
public class PlayerKillProtection {
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (event.getSource().is(DamageTypes.GENERIC_KILL)) {
                event.setCanceled(true);
                player.setHealth(player.getMaxHealth());
                player.clearFire();
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (event.getSource().is(DamageTypes.GENERIC_KILL)) {
                event.setCanceled(true);
                player.setHealth(player.getMaxHealth());
                player.clearFire();
            }
        }
    }
}