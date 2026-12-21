package com.github.kay9.dragonmounts.client;

import com.github.kay9.dragonmounts.DMLRegistry;
import com.github.kay9.dragonmounts.dragon.egg.HatchableEggBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the hatchable egg block using the breed-specific item model, since the block's appearance
 * depends on block entity data (the breed), which block state models can't express.
 */
public class DragonEggRenderer implements BlockEntityRenderer<HatchableEggBlockEntity, DragonEggRenderer.State>
{
    private final ItemModelResolver itemModelResolver;

    public DragonEggRenderer(BlockEntityRendererProvider.Context context)
    {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState()
    {
        return new State();
    }

    @Override
    public void extractRenderState(HatchableEggBlockEntity egg, State state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress)
    {
        BlockEntityRenderer.super.extractRenderState(egg, state, partialTicks, cameraPosition, breakProgress);
        var stack = new ItemStack(DMLRegistry.EGG_BLOCK_ITEM.get());
        if (egg.hasBreed()) stack.set(DMLRegistry.DRAGON_BREED_COMPONENT.get(), egg.getBreedHolder());
        itemModelResolver.updateForTopItem(state.item, stack, ItemDisplayContext.NONE, egg.getLevel(), null, (int) egg.getBlockPos().asLong());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera)
    {
        if (state.item.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    public static class State extends BlockEntityRenderState
    {
        public final ItemStackRenderState item = new ItemStackRenderState();
    }
}
