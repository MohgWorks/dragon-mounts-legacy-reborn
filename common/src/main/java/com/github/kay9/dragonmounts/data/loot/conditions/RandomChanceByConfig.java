package com.github.kay9.dragonmounts.data.loot.conditions;

import com.github.kay9.dragonmounts.DMLConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jspecify.annotations.Nullable;

public record RandomChanceByConfig(String configTargetID) implements LootItemCondition
{
    public static final MapCodec<RandomChanceByConfig> CODEC = Codec.STRING.fieldOf("config_chance_target").xmap(RandomChanceByConfig::new, RandomChanceByConfig::configTargetID);

    @Override
    public MapCodec<RandomChanceByConfig> codec()
    {
        return CODEC;
    }

    @Override
    public boolean test(LootContext lootContext)
    {
        if (!DMLConfig.useLootTables()) return false;

        // non-existing config targets fail silently with probability -1f
        return lootContext.getRandom().nextFloat() < DMLConfig.getEggChanceFor(configTargetID);
    }

    @Override
    public @Nullable Boolean constantValue(LootItemCondition.ConstantConditionEvaluationContext context)
    {
        return null; // depends on the config at roll time
    }

    @Override
    public void validate(ValidationContext context) {}
}
