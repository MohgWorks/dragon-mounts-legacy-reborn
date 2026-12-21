package com.github.kay9.dragonmounts.client;

import com.github.kay9.dragonmounts.dragon.TameableDragon;

/**
 * Client-only calls made from common code. Every method here is only ever invoked on the logical client,
 * so dedicated servers never load the client classes behind them.
 */
public final class ClientHooks
{
    private ClientHooks() {}

    public static Object createAnimator(TameableDragon dragon)
    {
        return new DragonAnimator(dragon);
    }

    public static void tickAnimator(Object animator)
    {
        if (animator instanceof DragonAnimator a) a.tick();
    }

    public static boolean isDescentKeyDown()
    {
        return KeyMappings.FLIGHT_DESCENT_KEY.isDown();
    }

    public static void onLocalDriverMount()
    {
        MountControlsMessenger.sendControlsMessage();
        MountCameraManager.onDragonMount();
    }

    public static void onLocalDriverDismount()
    {
        MountCameraManager.onDragonDismount();
    }
}
