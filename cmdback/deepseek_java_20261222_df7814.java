package com.example.cmdback.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public class KeyBindings {
    public static final KeyMapping WHEEL = new KeyMapping(
        "key.cmdback.wheel",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_R,
        "key.categories.cmdback"
    );

    public static final KeyMapping EDIT = new KeyMapping(
        "key.cmdback.edit",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_K,
        "key.categories.cmdback"
    );

    public static final KeyMapping ULTIMATE = new KeyMapping(
        "key.cmdback.ultimate",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_V,
        "key.categories.cmdback"
    );

    public static final KeyMapping LOOP_TOGGLE = new KeyMapping(
        "key.cmdback.loop",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_B,
        "key.categories.cmdback"
    );

    public static final KeyMapping AWAKEN = new KeyMapping(
        "key.cmdback.awaken",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_G,
        "key.categories.cmdback"
    );

    @EventBusSubscriber(modid = "cmdback", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Register {
        @SubscribeEvent
        public static void onRegister(RegisterKeyMappingsEvent event) {
            event.register(WHEEL);
            event.register(EDIT);
            event.register(ULTIMATE);
            event.register(LOOP_TOGGLE);
            event.register(AWAKEN);
        }
    }
}