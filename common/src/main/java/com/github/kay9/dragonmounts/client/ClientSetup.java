package com.github.kay9.dragonmounts.client;

import com.github.kay9.dragonmounts.DMLRegistry;
import com.github.kay9.dragonmounts.dragon.TameableDragon;
import com.github.kay9.dragonmounts.dragon.egg.HatchableEggBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

import java.util.function.BiConsumer;

/**
 * Loader-neutral client registration hooks.
 */
public final class ClientSetup
{
    private ClientSetup() {}

    public static void registerEntityRenderers(BiConsumer<Identifier, EntityRendererProvider<?>> registrar)
    {
        registrar.accept(DMLRegistry.DRAGON.id(), (EntityRendererProvider<TameableDragon>) DragonRenderer::new);
    }

    public static void registerBlockEntityRenderers(BiConsumer<Identifier, BlockEntityRendererProvider<?, ?>> registrar)
    {
        registrar.accept(DMLRegistry.EGG_BLOCK_ENTITY.id(), (BlockEntityRendererProvider<HatchableEggBlockEntity, DragonEggRenderer.State>) DragonEggRenderer::new);
    }
}
