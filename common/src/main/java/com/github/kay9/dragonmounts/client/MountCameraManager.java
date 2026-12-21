package com.github.kay9.dragonmounts.client;

import com.github.kay9.dragonmounts.DMLConfig;
import com.github.kay9.dragonmounts.dragon.TameableDragon;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public class MountCameraManager
{
    private static CameraType previousPerspective = CameraType.FIRST_PERSON;

    public static void onDragonMount()
    {
        if (DMLConfig.thirdPersonOnMount())
        {
            previousPerspective = Minecraft.getInstance().options.getCameraType();
            Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public static void onDragonDismount()
    {
        if (DMLConfig.thirdPersonOnMount())
            Minecraft.getInstance().options.setCameraType(previousPerspective);
    }

    /**
     * @return {forwards (distance), up, right} offsets for the third person camera, or null when not riding a dragon.
     */
    public static double[] getMountCameraOffsets(Entity cameraEntity)
    {
        var options = Minecraft.getInstance().options;
        if (cameraEntity != null && cameraEntity.getVehicle() instanceof TameableDragon && !options.getCameraType().isFirstPerson())
            return DMLConfig.getCameraPerspectiveOffset(options.getCameraType() == CameraType.THIRD_PERSON_BACK);
        return null;
    }
}
