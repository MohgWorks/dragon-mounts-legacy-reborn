package com.github.kay9.dragonmounts.fabric;

import com.github.kay9.dragonmounts.DMLRegistry;
import com.github.kay9.dragonmounts.DragonMountsLegacy;
import com.github.kay9.dragonmounts.data.CrossBreedingManager;
import com.github.kay9.dragonmounts.data.loot.DragonEggLoot;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import com.github.kay9.dragonmounts.dragon.abilities.Ability;
import com.github.kay9.dragonmounts.dragon.egg.habitats.Habitat;
import com.github.kay9.dragonmounts.platform.Platform;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTab;

import java.nio.file.Path;
import java.util.LinkedHashSet;

public class DragonMountsFabric implements ModInitializer
{
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void onInitialize()
    {
        Platform.set(new Platform()
        {
            @Override
            public Path configDir()
            {
                return FabricLoader.getInstance().getConfigDir();
            }

            @Override
            public String loaderName()
            {
                return "fabric";
            }
        });

        FabricRegistryBuilder.create(Ability.REGISTRY_KEY).attribute(RegistryAttribute.SYNCED).buildAndRegister();
        FabricRegistryBuilder.create(Habitat.REGISTRY_KEY).attribute(RegistryAttribute.SYNCED).buildAndRegister();

        DragonMountsLegacy.init();

        var registries = new LinkedHashSet<ResourceKey<? extends Registry<?>>>();
        for (var entry : DMLRegistry.entries()) registries.add(entry.registry());
        for (var key : registries)
        {
            Registry registry = BuiltInRegistries.REGISTRY.getValue((ResourceKey) key);
            if (registry == null) throw new IllegalStateException("Missing registry " + key);
            DMLRegistry.entriesFor(key, (id, value) -> Registry.register(registry, (Identifier) id, value));
        }

        DynamicRegistries.registerSynced(DragonBreed.REGISTRY_KEY, DragonBreed.DIRECT_CODEC, DragonBreed.NETWORK_CODEC);

        DragonMountsLegacy.registerEntityAttributes(FabricDefaultAttributeRegistry::register);

        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(DragonMountsLegacy.id("cross_breeding"), CrossBreedingManager.INSTANCE);

        LootTableEvents.MODIFY.register((key, builder, source, lookup) ->
        {
            if (source.isBuiltin()) DragonEggLoot.poolsFor(key, lookup).forEach(builder::pool);
        });

        for (var tab : new String[]{"spawn_eggs", "functional_blocks"})
        {
            var tabKey = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace(tab));
            CreativeModeTabEvents.modifyOutputEvent(tabKey).register(output ->
                    DragonMountsLegacy.registerCreativeTabItems(tabKey, output.getContext().holders(), stack -> output.accept(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS)));
        }

        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                DragonMountsLegacy.overrideVanillaDragonEgg(level, hit.getBlockPos(), player)? InteractionResult.SUCCESS : InteractionResult.PASS);
    }
}
