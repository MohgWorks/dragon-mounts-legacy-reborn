package com.github.kay9.dragonmounts.neoforge;

import com.github.kay9.dragonmounts.DragonMountsLegacy;
import com.github.kay9.dragonmounts.client.ClientSetup;
import com.github.kay9.dragonmounts.client.KeyMappings;
import net.minecraft.client.core.registries.ClientRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = DragonMountsLegacy.MOD_ID, dist = Dist.CLIENT)
public class DragonMountsNeoForgeClient
{
    public DragonMountsNeoForgeClient(IEventBus modBus)
    {
        DragonMountsLegacy.initClient();
        modBus.addListener((RegisterEvent event) ->
        {
            if (event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER))
                ClientSetup.registerEntityRenderers((id, provider) -> event.register(ClientRegistries.ENTITY_RENDERER, id, () -> provider));
            if (event.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER))
                ClientSetup.registerBlockEntityRenderers((id, provider) -> event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, id, () -> provider));
        });
        modBus.addListener((RegisterKeyMappingsEvent event) ->
        {
            event.registerCategory(KeyMappings.CATEGORY);
            KeyMappings.registerKeybinds(event::register);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> DragonMountsLegacy.clientTick());
    }
}
