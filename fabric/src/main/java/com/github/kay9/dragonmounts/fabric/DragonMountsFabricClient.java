package com.github.kay9.dragonmounts.fabric;

import com.github.kay9.dragonmounts.DragonMountsLegacy;
import com.github.kay9.dragonmounts.client.ClientSetup;
import com.github.kay9.dragonmounts.client.KeyMappings;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;

public class DragonMountsFabricClient implements ClientModInitializer
{
    @Override
    public void onInitializeClient()
    {
        DragonMountsLegacy.initClient();
        ClientSetup.registerEntityRenderers((id, provider) -> Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, id, provider));
        ClientSetup.registerBlockEntityRenderers((id, provider) -> Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, id, provider));
        KeyMapping.Category.register(KeyMappings.CATEGORY.id());
        KeyMappings.registerKeybinds(KeyMappingHelper::registerKeyMapping);
        ClientTickEvents.END_CLIENT_TICK.register(client -> DragonMountsLegacy.clientTick());
    }
}
