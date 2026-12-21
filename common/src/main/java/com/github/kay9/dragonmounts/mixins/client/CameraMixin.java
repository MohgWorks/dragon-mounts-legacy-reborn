package com.github.kay9.dragonmounts.mixins.client;

import com.github.kay9.dragonmounts.client.MountCameraManager;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Third person camera offsets while riding a dragon (was NeoForge's ComputeCameraAngles event).
 * Moves the camera up/sideways first, then lets vanilla pull it back by our configured distance
 * (vanilla still does the wall collision check).
 */
@Mixin(Camera.class)
public abstract class CameraMixin
{
    @Shadow private Entity entity;

    @Shadow protected abstract void move(float forwards, float up, float right);

    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private void dragonmounts_offsetMountCamera(float partialTicks, CallbackInfo ci)
    {
        var offsets = MountCameraManager.getMountCameraOffsets(entity);
        if (offsets != null) move(0, (float) offsets[1], (float) offsets[2]);
    }

    @ModifyArg(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float dragonmounts_mountCameraDistance(float distance)
    {
        var offsets = MountCameraManager.getMountCameraOffsets(entity);
        return offsets != null? (float) offsets[0] : distance;
    }
}
