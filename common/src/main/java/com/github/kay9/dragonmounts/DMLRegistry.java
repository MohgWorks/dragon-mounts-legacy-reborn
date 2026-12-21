package com.github.kay9.dragonmounts;

import com.github.kay9.dragonmounts.data.loot.SetDragonBreedFunction;
import com.github.kay9.dragonmounts.data.loot.conditions.RandomChanceByConfig;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import com.github.kay9.dragonmounts.dragon.DragonSpawnEgg;
import com.github.kay9.dragonmounts.dragon.TameableDragon;
import com.github.kay9.dragonmounts.dragon.abilities.*;
import com.github.kay9.dragonmounts.dragon.egg.HatchableEggBlock;
import com.github.kay9.dragonmounts.dragon.egg.HatchableEggBlockEntity;
import com.github.kay9.dragonmounts.dragon.egg.habitats.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Loader-neutral registration. Every object is declared here as an {@link Entry};
 * each loader walks {@link #entriesFor} inside its own registration hook
 * (Fabric: right away in declaration order, NeoForge: inside RegisterEvent).
 */
public class DMLRegistry
{
    private static final List<Entry<?>> ENTRIES = new ArrayList<>();

    public static final Entry<Block> EGG_BLOCK = register("dragon_egg", Registries.BLOCK, id -> new HatchableEggBlock(ResourceKey.create(Registries.BLOCK, id)));

    public static final Entry<SoundEvent> DRAGON_AMBIENT_SOUND = sound("entity.dragon.ambient");
    public static final Entry<SoundEvent> DRAGON_STEP_SOUND = sound("entity.dragon.step");
    public static final Entry<SoundEvent> DRAGON_DEATH_SOUND = sound("entity.dragon.death");
    public static final Entry<SoundEvent> GHOST_DRAGON_AMBIENT = sound("entity.dragon.ambient.ghost");

    public static final Entry<EntityType<TameableDragon>> DRAGON = register("dragon", Registries.ENTITY_TYPE, id -> EntityType.Builder.of(TameableDragon::new, MobCategory.CREATURE)
            .sized(TameableDragon.BASE_WIDTH, TameableDragon.BASE_HEIGHT)
            .eyeHeight(3.375f)
            .clientTrackingRange(10)
            .updateInterval(3)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final Entry<Item> EGG_BLOCK_ITEM = register("dragon_egg", Registries.ITEM, id -> new HatchableEggBlock.Item(ResourceKey.create(Registries.ITEM, id)));
    public static final Entry<Item> SPAWN_EGG = register("spawn_egg", Registries.ITEM, id -> new DragonSpawnEgg(ResourceKey.create(Registries.ITEM, id)));

    public static final Entry<BlockEntityType<HatchableEggBlockEntity>> EGG_BLOCK_ENTITY = register("dragon_egg", Registries.BLOCK_ENTITY_TYPE, id -> new BlockEntityType<>(HatchableEggBlockEntity::new, Set.of(EGG_BLOCK.get())));

    public static final Entry<MapCodec<? extends LootItemCondition>> RANDOM_CHANCE_CONFIG_CONDITION = register("random_chance_by_config", Registries.LOOT_CONDITION_TYPE, id -> RandomChanceByConfig.CODEC);
    public static final Entry<MapCodec<? extends LootItemFunction>> SET_BREED_FUNCTION = register("set_dragon_breed", Registries.LOOT_FUNCTION_TYPE, id -> SetDragonBreedFunction.CODEC);

    public static final Entry<DataComponentType<Holder<DragonBreed>>> DRAGON_BREED_COMPONENT = register("dragon_breed", Registries.DATA_COMPONENT_TYPE, id -> DataComponentType.<Holder<DragonBreed>>builder().persistent(DragonBreed.CODEC).networkSynchronized(DragonBreed.STREAM_CODEC).build());

    // Dragon ability types
    static
    {
        register("frost_walker", Ability.REGISTRY_KEY, id -> FrostWalkerAbility.CODEC);
        register("green_toes", Ability.REGISTRY_KEY, id -> GreenToesAbility.CODEC);
        register("snow_stepper", Ability.REGISTRY_KEY, id -> SnowStepperAbility.CODEC);
        register("hot_feet", Ability.REGISTRY_KEY, id -> HotFeetAbility.CODEC);
        register("reaper_step", Ability.REGISTRY_KEY, id -> ReaperStepAbility.CODEC);
        register("hydro_step", Ability.REGISTRY_KEY, id -> HydroStepAbility.CODEC);
    }

    // Dragon egg habitat types
    static
    {
        register("picky", Habitat.REGISTRY_KEY, id -> PickyHabitat.CODEC);
        register("biome", Habitat.REGISTRY_KEY, id -> BiomeHabitat.CODEC);
        register("in_fluid", Habitat.REGISTRY_KEY, id -> FluidHabitat.CODEC);
        register("world_height", Habitat.REGISTRY_KEY, id -> HeightHabitat.CODEC);
        register("light", Habitat.REGISTRY_KEY, id -> LightHabitat.CODEC);
        register("nearby_blocks", Habitat.REGISTRY_KEY, id -> NearbyBlocksHabitat.CODEC);
        register("dragon_breath", Habitat.REGISTRY_KEY, id -> DragonBreathHabitat.CODEC);
    }

    /**
     * Forces class init so every entry is declared.
     */
    public static void init() {}

    public static List<Entry<?>> entries()
    {
        return Collections.unmodifiableList(ENTRIES);
    }

    /**
     * Creates (once) and hands every entry of the given registry to the registrar, in declaration order.
     */
    @SuppressWarnings("unchecked")
    public static <T> void entriesFor(ResourceKey<? extends Registry<?>> registry, BiConsumer<Identifier, T> registrar)
    {
        for (var entry : ENTRIES)
            if (entry.registry().equals(registry))
                registrar.accept(entry.id(), (T) entry.create());
    }

    private static Entry<SoundEvent> sound(String name)
    {
        return register(name, Registries.SOUND_EVENT, SoundEvent::createVariableRangeEvent);
    }

    private static <T> Entry<T> register(String name, ResourceKey<? extends Registry<? super T>> registry, Function<Identifier, ? extends T> factory)
    {
        var entry = new Entry<T>(registry, DragonMountsLegacy.id(name), factory);
        ENTRIES.add(entry);
        return entry;
    }

    public static final class Entry<T> implements Supplier<T>
    {
        private final ResourceKey<? extends Registry<?>> registry;
        private final Identifier id;
        private final Function<Identifier, ? extends T> factory;
        private T value;

        private Entry(ResourceKey<? extends Registry<?>> registry, Identifier id, Function<Identifier, ? extends T> factory)
        {
            this.registry = registry;
            this.id = id;
            this.factory = factory;
        }

        public ResourceKey<? extends Registry<?>> registry()
        {
            return registry;
        }

        public Identifier id()
        {
            return id;
        }

        private T create()
        {
            if (value == null) value = factory.apply(id);
            return value;
        }

        @Override
        public T get()
        {
            if (value == null) throw new IllegalStateException("Registry object not created yet: " + id);
            return value;
        }
    }
}
