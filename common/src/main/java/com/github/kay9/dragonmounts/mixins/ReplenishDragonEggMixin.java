package com.github.kay9.dragonmounts.mixins;

import com.github.kay9.dragonmounts.DMLConfig;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnderDragonFight.class)
public class ReplenishDragonEggMixin
{
    /**
     * Purpose: To implement a way to replenish dragon eggs after death of the ender dragon
     * <br>
     * This mixin redirects the 'if' statement in setDragonKilled that tests if the ender dragon was previously killed
     * essentially, instead of {@code if (!hasPreviouslyKilledDragon) {...}},
     * we do {@code if (!dragonmounts_replenishDragonEgg) {...}}
     */
    @Redirect(method = "setDragonKilled", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/dimension/end/EnderDragonFight;hasPreviouslyKilledDragon:Z", opcode = Opcodes.GETFIELD))
    private boolean dragonmounts_replenishDragonEgg(EnderDragonFight instance)
    {
        return !(!instance.hasPreviouslyKilledDragon() || DMLConfig.replenishEggs()); // return the inverse of what we want because the target check inverts the result... yeah.
    }
}
