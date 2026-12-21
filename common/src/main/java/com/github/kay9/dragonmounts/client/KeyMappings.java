package com.github.kay9.dragonmounts.client;

import com.github.kay9.dragonmounts.DMLConfig;
import com.github.kay9.dragonmounts.DragonMountsLegacy;
import com.github.kay9.dragonmounts.dragon.TameableDragon;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public class KeyMappings
{
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(DragonMountsLegacy.id("main"));

    public static final KeyMapping FLIGHT_DESCENT_KEY = keymap("flight_descent", InputConstants.KEY_Z);
    public static final KeyMapping CAMERA_CONTROLS = keymap("camera_flight", InputConstants.KEY_F6);

    private static KeyMapping keymap(String name, int defaultMapping)
    {
        return new KeyMapping(String.format("key.%s.%s", DragonMountsLegacy.MOD_ID, name), defaultMapping, CATEGORY);
    }

    public static void registerKeybinds(Consumer<KeyMapping> registrar)
    {
        registrar.accept(FLIGHT_DESCENT_KEY);
        registrar.accept(CAMERA_CONTROLS);
    }

    public static void tick()
    {
        var player = Minecraft.getInstance().player;
        while (CAMERA_CONTROLS.consumeClick())
        {
            if (player != null && player.getVehicle() instanceof TameableDragon d)
            {
                DMLConfig.setCameraDrivenFlight(!DMLConfig.cameraDrivenFlight());
                player.sendOverlayMessage(Component.translatable("mount.dragon.camera_controls." + (DMLConfig.cameraDrivenFlight()? "enabled" : "disabled"), d.getDisplayName()));
            }
        }
    }
}
