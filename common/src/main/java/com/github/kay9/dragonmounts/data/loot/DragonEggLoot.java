package com.github.kay9.dragonmounts.data.loot;

import com.github.kay9.dragonmounts.DMLConfig;
import com.github.kay9.dragonmounts.DragonMountsLegacy;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.List;

import static com.github.kay9.dragonmounts.dragon.DragonBreed.BuiltIn.*;

/**
 * Dragon eggs in treasure chests (was a NeoForge global loot modifier).
 * Both loaders add the pools built here to the matching vanilla chest loot tables when they load.
 * Each pool only rolls when "use_loot_tables" is on in the config, with the configured chance.
 */
public final class DragonEggLoot
{
    public record Target(ResourceKey<DragonBreed> forBreed, ResourceKey<LootTable> target, double chance) {}

    public static final Target[] BUILT_IN_CHANCES = new Target[]{
            new Target(AETHER, BuiltInLootTables.SIMPLE_DUNGEON, 0.15),
            new Target(FIRE, BuiltInLootTables.DESERT_PYRAMID, 0.075),
            new Target(FOREST, BuiltInLootTables.JUNGLE_TEMPLE, 0.3),
            new Target(GHOST, BuiltInLootTables.WOODLAND_MANSION, 0.2),
            new Target(GHOST, BuiltInLootTables.ABANDONED_MINESHAFT, 0.095),
            new Target(ICE, BuiltInLootTables.IGLOO_CHEST, 0.2),
            new Target(NETHER, BuiltInLootTables.BASTION_TREASURE, 0.35),
            new Target(WATER, BuiltInLootTables.BURIED_TREASURE, 0.175)
    };

    private DragonEggLoot() {}

    /**
     * @return the extra pools for this loot table (usually none).
     */
    public static List<LootPool> poolsFor(ResourceKey<LootTable> table, net.minecraft.core.HolderGetter.Provider registries)
    {
        List<LootPool> pools = new ArrayList<>();
        for (var target : BUILT_IN_CHANCES)
        {
            if (!target.target().equals(table)) continue;
            var json = poolJson(target);
            LootPool.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registries), json)
                    .resultOrPartial(err -> DragonMountsLegacy.LOG.error("Could not build dragon egg loot for {}: {}", table.identifier(), err))
                    .ifPresent(pools::add);
        }
        return pools;
    }

    private static JsonObject poolJson(Target target)
    {
        var condition = new JsonObject();
        condition.addProperty("type", DragonMountsLegacy.MOD_ID + ":random_chance_by_config");
        condition.addProperty("config_chance_target", DMLConfig.formatEggTargetAsPath(target.forBreed(), target.target()));

        var setBreed = new JsonObject();
        setBreed.addProperty("type", DragonMountsLegacy.MOD_ID + ":set_dragon_breed");
        setBreed.addProperty("breed", target.forBreed().identifier().toString());

        var entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", DragonMountsLegacy.MOD_ID + ":dragon_egg");
        entry.add("modifier", setBreed);

        var entries = new JsonArray();
        entries.add(entry);

        var pool = new JsonObject();
        pool.add("condition", condition);
        pool.add("entries", entries);
        pool.addProperty("rolls", 1);
        return pool;
    }
}
