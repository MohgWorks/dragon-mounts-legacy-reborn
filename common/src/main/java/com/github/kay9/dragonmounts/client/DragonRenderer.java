package com.github.kay9.dragonmounts.client;

import com.github.kay9.dragonmounts.DragonMountsLegacy;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import com.github.kay9.dragonmounts.dragon.TameableDragon;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders dragons. The dragon model is posed by a per-entity animator, so the actual geometry is emitted through
 * custom geometry submissions which pose the (shared) model right before writing vertices.
 */
public class DragonRenderer extends LivingEntityRenderer<TameableDragon, DragonRenderer.State, DragonRenderer.DummyModel>
{
    private static final String PROPERTIES_FOLDER = "models/entity/dragon/breed/properties";
    private static final Identifier DISSOLVE_TEXTURE = DragonMountsLegacy.id("textures/entity/dragon/dissolve.png");
    private static final Identifier[] DEFAULT_TEXTURES = computeTextureCacheFor(DragonBreed.BuiltIn.END.identifier());
    private static final int LAYER_BODY = 0;
    private static final int LAYER_GLOW = 1;
    private static final int LAYER_SADDLE = 2;

    private final DragonModel defaultModel;
    private final Map<Identifier, DragonModel> modelCache;
    private final Map<Identifier, Identifier[]> textureCache = new HashMap<>(8);

    public DragonRenderer(EntityRendererProvider.Context context)
    {
        super(context, new DummyModel(), 2);
        this.defaultModel = new DragonModel(DragonModel.createBodyLayer(DragonModel.Properties.STANDARD).bakeRoot());
        this.modelCache = bakeModels(context.getResourceManager());
        addLayer(new DragonLayer());
    }

    @Override
    public State createRenderState()
    {
        return new State();
    }

    @Override
    public void extractRenderState(TameableDragon dragon, State state, float partialTicks)
    {
        super.extractRenderState(dragon, state, partialTicks);
        state.dragon = dragon;
        state.partialTicks = partialTicks;
        var breed = dragon.getBreedHolder();
        state.breedId = breed == null? null : breed.unwrapKey().map(k -> k.identifier()).orElse(null);
        state.saddled = dragon.isSaddled();
        state.dragonAgeScale = dragon.getAgeScale();
        state.maxDeathTime = dragon.getMaxDeathTime();
        var animator = (DragonAnimator) dragon.getAnimator();
        if (animator != null)
        {
            state.modelPitch = animator.getModelPitch(partialTicks);
            state.offsetX = animator.getModelOffsetX();
            state.offsetY = animator.getModelOffsetY();
            state.offsetZ = animator.getModelOffsetZ();
        }
    }

    @Override
    protected boolean affectedByCulling(TameableDragon entity)
    {
        return false; // the model is far bigger than the hitbox, particularly with wings out.
    }

    // body is rendered by the layer.
    @Override
    protected @Nullable RenderType getRenderType(State state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing)
    {
        return null;
    }

    @Override
    public Identifier getTextureLocation(State state)
    {
        return getTextureForLayer(state.breedId, LAYER_BODY);
    }

    private DragonModel getModel(@Nullable Identifier breedId)
    {
        if (breedId == null) return defaultModel;
        return modelCache.getOrDefault(breedId, defaultModel);
    }

    public Identifier getTextureForLayer(@Nullable Identifier breedId, int layer)
    {
        if (breedId == null) return DEFAULT_TEXTURES[layer];
        return textureCache.computeIfAbsent(breedId, DragonRenderer::computeTextureCacheFor)[layer];
    }

    @Override
    protected void setupRotations(State state, PoseStack ps, float bodyRot, float entityScale)
    {
        super.setupRotations(state, ps, bodyRot, entityScale);
        float scale = state.dragonAgeScale;
        ps.scale(scale, scale, scale);
        ps.translate(state.offsetX, state.offsetY, state.offsetZ);
        ps.translate(0, 1.5, 0.5); // change rotation point
        ps.rotateDegrees(Axis.XP, state.modelPitch); // rotate near the saddle so we can support the player
        ps.translate(0, -1.5, -0.5); // restore rotation point
    }

    // dragons dissolve during death, not flip.
    @Override
    protected float getFlipDegrees()
    {
        return 0;
    }

    private static Map<Identifier, DragonModel> bakeModels(ResourceManager resources)
    {
        var models = new HashMap<Identifier, DragonModel>();
        for (var entry : resources.listResources(PROPERTIES_FOLDER, id -> id.getPath().endsWith(".json")).entrySet())
        {
            var file = entry.getKey();
            var path = file.getPath();
            var breedId = Identifier.fromNamespaceAndPath(file.getNamespace(), path.substring(PROPERTIES_FOLDER.length() + 1, path.length() - ".json".length()));
            try (Reader reader = entry.getValue().openAsReader())
            {
                var properties = DragonModel.Properties.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
                models.put(breedId, new DragonModel(DragonModel.createBodyLayer(properties).bakeRoot()));
            }
            catch (Exception e)
            {
                DragonMountsLegacy.LOG.error("Failed to load dragon model properties {}", file, e);
            }
        }
        return models;
    }

    private static Identifier[] computeTextureCacheFor(Identifier breedId)
    {
        final String[] TEXTURES = {"body", "glow", "saddle"}; // 0, 1, 2

        Identifier[] cache = new Identifier[TEXTURES.length];
        for (int i = 0; i < TEXTURES.length; i++)
            cache[i] = Identifier.fromNamespaceAndPath(breedId.getNamespace(), "textures/entity/dragon/" + breedId.getPath() + "/" + TEXTURES[i] + ".png");
        return cache;
    }

    private void submitDragon(PoseStack poseStack, SubmitNodeCollector collector, State state, RenderType type, int light, int overlay, int color)
    {
        var model = getModel(state.breedId);
        var dragon = state.dragon;
        float partialTicks = state.partialTicks;
        float limbPos = state.walkAnimationPos;
        float limbSpeed = state.walkAnimationSpeed;
        float yaw = state.yRot;
        float pitch = state.xRot;
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) ->
        {
            if (dragon.getAnimator() == null) return;
            model.prepare(dragon, partialTicks, limbPos, limbSpeed, yaw, pitch);
            var ps = new PoseStack();
            ps.last().set(pose);
            model.renderToBuffer(ps, buffer, light, overlay, color);
        });
    }

    private class DragonLayer extends RenderLayer<State, DummyModel>
    {
        DragonLayer()
        {
            super(DragonRenderer.this);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, State state, float yRot, float xRot)
        {
            if (state.dragon == null || state.isInvisible) return;

            if (state.deathTime > 0)
            {
                float progress = Math.min(state.deathTime / Math.max(state.maxDeathTime, 1), 1f);
                int color = ARGB.white(1f - progress);
                submitDragon(poseStack, collector, state, RenderTypes.entityCutoutDissolve(getTextureLocation(state), DISSOLVE_TEXTURE), light, OverlayTexture.pack(0, true), color);
                return;
            }

            int overlay = getOverlayCoords(state, 0);
            submitDragon(poseStack, collector, state, RenderTypes.entityCutout(getTextureLocation(state)), light, overlay, -1);
            submitDragon(poseStack, collector, state, RenderTypes.eyes(getTextureForLayer(state.breedId, LAYER_GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY, -1);
            if (state.saddled)
                submitDragon(poseStack, collector, state, RenderTypes.entityCutout(getTextureForLayer(state.breedId, LAYER_SADDLE)), light, overlay, -1);
        }
    }

    public static class State extends LivingEntityRenderState
    {
        public @Nullable TameableDragon dragon;
        public float partialTicks;
        public @Nullable Identifier breedId;
        public boolean saddled;
        public float dragonAgeScale = 1;
        public int maxDeathTime = 1;
        public float modelPitch;
        public float offsetX, offsetY, offsetZ;
    }

    /**
     * Vanilla's LivingEntityRenderer needs a model; ours is posed and drawn manually.
     */
    public static class DummyModel extends EntityModel<State>
    {
        DummyModel()
        {
            super(new ModelPart(List.of(), Map.of()));
        }
    }
}
