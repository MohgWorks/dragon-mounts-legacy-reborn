package com.github.kay9.dragonmounts.data.loot;

import com.github.kay9.dragonmounts.DMLRegistry;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Optional;

/**
 * Sets the dragon breed of a dragon egg or spawn egg. The breed is looked up when the loot is rolled,
 * so loot tables never hold on to a stale breed after a datapack reload.
 */
public class SetDragonBreedFunction extends LootItemConditionalFunction
{
    public static final MapCodec<SetDragonBreedFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
            .and(ResourceKey.codec(DragonBreed.REGISTRY_KEY).fieldOf("breed").forGetter(f -> f.breed))
            .apply(i, SetDragonBreedFunction::new));

    private final ResourceKey<DragonBreed> breed;

    private SetDragonBreedFunction(Optional<Holder<LootItemCondition>> condition, ResourceKey<DragonBreed> breed)
    {
        super(condition);
        this.breed = breed;
    }

    @Override
    public MapCodec<SetDragonBreedFunction> codec()
    {
        return CODEC;
    }

    @Override
    protected void validateCustom(ValidationContext context) {}

    @Override
    protected ItemStack run(ItemStack stack, LootContext context)
    {
        var holder = DragonBreed.get(breed, context.getLevel().registryAccess());
        if (holder != null) stack.set(DMLRegistry.DRAGON_BREED_COMPONENT.get(), holder);
        return stack;
    }
}
