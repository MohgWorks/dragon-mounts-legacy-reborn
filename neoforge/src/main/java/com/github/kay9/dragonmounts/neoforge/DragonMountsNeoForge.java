package com.github.kay9.dragonmounts.neoforge;

import com.github.kay9.dragonmounts.DMLRegistry;
import com.github.kay9.dragonmounts.DragonMountsLegacy;
import com.github.kay9.dragonmounts.data.CrossBreedingManager;
import com.github.kay9.dragonmounts.data.loot.DragonEggLoot;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import com.github.kay9.dragonmounts.dragon.abilities.Ability;
import com.github.kay9.dragonmounts.dragon.egg.habitats.Habitat;
import com.github.kay9.dragonmounts.platform.Platform;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.NewDatapackRegistryEvent;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

import java.nio.file.Path;

@Mod(DragonMountsLegacy.MOD_ID)
public class DragonMountsNeoForge
{
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(RegisterEvent event)
    {
        ResourceKey key = event.getRegistryKey();
        DMLRegistry.entriesFor(key, (id, value) -> event.register(key, (Identifier) id, () -> value));
    }

    public DragonMountsNeoForge(IEventBus modBus)
    {
        Platform.set(new Platform()
        {
            @Override
            public Path configDir()
            {
                return FMLPaths.CONFIGDIR.get();
            }

            @Override
            public String loaderName()
            {
                return "neoforge";
            }
        });

        DragonMountsLegacy.init();

        modBus.addListener((NewRegistryEvent event) ->
        {
            event.create(new RegistryBuilder<>(Ability.REGISTRY_KEY).sync(true));
            event.create(new RegistryBuilder<>(Habitat.REGISTRY_KEY).sync(true));
        });
        modBus.addListener((NewDatapackRegistryEvent event) ->
                event.worldRegistry(DragonBreed.REGISTRY_KEY, DragonBreed.DIRECT_CODEC, DragonBreed.NETWORK_CODEC));
        modBus.addListener(DragonMountsNeoForge::register);
        modBus.addListener((EntityAttributeCreationEvent event) ->
                DragonMountsLegacy.registerEntityAttributes(event::put));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) ->
                DragonMountsLegacy.registerCreativeTabItems(event.getTabKey(), event.getParameters().holders(), stack -> event.accept(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS)));

        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent event) ->
                event.addListener(DragonMountsLegacy.id("cross_breeding"), CrossBreedingManager.INSTANCE));
        NeoForge.EVENT_BUS.addListener((LootTableLoadEvent event) ->
                DragonEggLoot.poolsFor(event.getKey(), event.getRegistries()).forEach(event.getTable()::addPool));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) ->
        {
            if (DragonMountsLegacy.overrideVanillaDragonEgg(event.getLevel(), event.getPos(), event.getEntity()))
            {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
    }
}
