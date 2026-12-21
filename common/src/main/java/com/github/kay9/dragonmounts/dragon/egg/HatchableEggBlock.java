package com.github.kay9.dragonmounts.dragon.egg;

import com.github.kay9.dragonmounts.DMLConfig;
import com.github.kay9.dragonmounts.DMLRegistry;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/**
 * The egg itself is drawn by {@link com.github.kay9.dragonmounts.client.DragonEggRenderer} (one model per breed),
 * so the block has no model of its own.
 */
public class HatchableEggBlock extends DragonEggBlock implements EntityBlock, SimpleWaterloggedBlock
{
    public static final IntegerProperty HATCH_STAGE = IntegerProperty.create("hatch_stage", 0, 3);
    public static final BooleanProperty HATCHING = BooleanProperty.create("hatching");

    public static final float DEFAULT_HATCH_CHANCE = 0.1f;

    public HatchableEggBlock(ResourceKey<Block> id)
    {
        super(BlockBehaviour.Properties.of().setId(id).mapColor(MapColor.COLOR_BLACK).strength(0f, 9f).lightLevel(s -> 1).noOcclusion());
        registerDefaultState(defaultBlockState()
                .setValue(HATCH_STAGE, 0)
                .setValue(HATCHING, false)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(HATCH_STAGE, HATCHING, WATERLOGGED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state)
    {
        return RenderShape.INVISIBLE;
    }

    public static void populateTab(HolderLookup.Provider registries, Consumer<ItemStack> registrar)
    {
        DragonBreed.registry(registries).listElements().forEach(breed -> registrar.accept(Item.create(breed)));
    }

    @SuppressWarnings("ConstantConditions")
    public static HatchableEggBlockEntity place(ServerLevel level, BlockPos pos, BlockState state, Holder<DragonBreed> breed)
    {
        level.setBlock(pos, state, Block.UPDATE_ALL);

        // Forcibly add new BlockEntity, so we can set the specific breed.
        var data = ((HatchableEggBlockEntity) ((HatchableEggBlock) state.getBlock()).newBlockEntity(pos, state));
        data.setBreed(breed);
        level.setBlockEntity(data);
        return data;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pPos, BlockState pState)
    {
        return new HatchableEggBlockEntity(pPos, pState);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData)
    {
        if (level.getBlockEntity(pos) instanceof HatchableEggBlockEntity data && data.hasBreed())
            return Item.create(data.getBreedHolder());

        return new ItemStack(this);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level _level, BlockState _state, BlockEntityType<T> type)
    {
        return type != DMLRegistry.EGG_BLOCK_ENTITY.get()? null :
                cast(((level, pos, state, be) -> be.tick(level, pos, state)));
    }

    @SuppressWarnings("unchecked")
    private static <F extends BlockEntityTicker<HatchableEggBlockEntity>, T> T cast(F from)
    {
        return (T) from;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, BlockHitResult pHitResult)
    {
        if (!pState.getValue(HATCHING))
        {
            if (!pLevel.isClientSide())
            {
                pLevel.setBlock(pPos, pState.setValue(HATCHING, true), Block.UPDATE_ALL);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos at, Player pPlayer)
    {
        if (level.getBlockEntity(at) instanceof HatchableEggBlockEntity e
                && e.hasBreed()
                && e.getBreedHolder().unwrapKey().map(k -> k.identifier().getPath().equals("end")).orElse(false)
                && !state.getValue(HATCHING))
            teleport(state, level, at); // retain original dragon egg teleport behavior
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random)
    {
        if (state.getValue(WATERLOGGED))
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));

        return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state)
    {
        return state.getValue(WATERLOGGED)? Fluids.WATER.getSource() : super.getFluidState(state);
    }

    @Override
    protected void tick(BlockState pState, ServerLevel level, BlockPos pPos, RandomSource pRandom)
    {
        // Original logic trashes BlockEntity data. We need it, so do it ourselves.
        if (isFree(level.getBlockState(pPos.below())) && pPos.getY() >= level.getMinY())
        {
            CompoundTag tag = null;
            if (level.getBlockEntity(pPos) instanceof HatchableEggBlockEntity e)
                tag = e.saveWithoutMetadata(level.registryAccess());

            var entity = FallingBlockEntity.fall(level, pPos, pState); // this deletes the block. We need to cache the data first and then apply it.
            if (tag != null) entity.blockData = tag;
            falling(entity);
        }
    }

    @Override
    protected boolean isRandomlyTicking(BlockState pState)
    {
        return pState.getValue(HATCHING);
    }

    @Override // will only tick when HATCHING, according to isRandomlyTicking
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
    {
        if (!(level.getBlockEntity(pos) instanceof HatchableEggBlockEntity data) || !data.hasBreed()) return;
        int hatchStage = state.getValue(HATCH_STAGE);
        var finalStage = hatchStage == 3;

        if (random.nextFloat() < data.getBreed().hatchChance())
        {
            if (finalStage)
                hatch(level, pos);
            else
            {
                crack(level, pos);
                level.setBlock(pos, state.setValue(HATCH_STAGE, hatchStage + 1), Block.UPDATE_ALL);
            }

            return;
        }

        if (finalStage) // too far gone to change habitats now!
            crack(level, pos); // being closer to hatching creates more struggles to escape
        else if (DMLConfig.updateHabitats() && !data.getTransition().isRunning())
            data.updateHabitat();
    }

    @Override
    public void animateTick(BlockState pState, Level pLevel, BlockPos pPos, RandomSource random)
    {
        if (pState.getValue(HATCHING) && pLevel.getBlockEntity(pPos) instanceof HatchableEggBlockEntity e && e.hasBreed())
            for (int i = 0; i < random.nextIntBetweenInclusive(4, 7); i++)
                addHatchingParticles(e.getBreed(), pLevel, pPos, random);
    }

    private void crack(ServerLevel level, BlockPos pos)
    {
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.85f, 0.95f + level.getRandom().nextFloat() * 0.2f);
    }

    private void hatch(ServerLevel level, BlockPos pos)
    {
        var data = (HatchableEggBlockEntity) level.getBlockEntity(pos);
        var baby = DMLRegistry.DRAGON.get().create(level, EntitySpawnReason.BREEDING);
        if (data == null || baby == null) return;

        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.2f, 0.95f + level.getRandom().nextFloat() * 0.2f);

        var breed = data.getBreedHolder();
        var name = data.getCustomName();
        level.removeBlock(pos, false); // remove block AFTER data is cached

        baby.setBreed(breed);
        baby.setBabyDragon(true);
        baby.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        baby.setCustomName(name);
        level.addFreshEntity(baby);
    }

    public void addHatchingParticles(DragonBreed breed, Level level, BlockPos pos, RandomSource random)
    {
        double px = pos.getX() + random.nextDouble();
        double py = pos.getY() + random.nextDouble();
        double pz = pos.getZ() + random.nextDouble();
        double ox = 0;
        double oy = 0;
        double oz = 0;

        var particle = getHatchingParticles(breed, random);
        if (particle.getType() == ParticleTypes.DUST) py = pos.getY() + (random.nextDouble() - 0.5) + 1;
        else if (particle.getType() == ParticleTypes.PORTAL)
        {
            ox = (random.nextDouble() - 0.5) * 2;
            oy = (random.nextDouble() - 0.5) * 2;
            oz = (random.nextDouble() - 0.5) * 2;
        }

        level.addParticle(particle, px, py, pz, ox, oy, oz);
    }

    public static ParticleOptions getHatchingParticles(DragonBreed breed, RandomSource random)
    {
        return breed.hatchParticles().orElseGet(() -> dustParticleFor(breed, random));
    }

    public static DustParticleOptions dustParticleFor(DragonBreed breed, RandomSource random)
    {
        return new DustParticleOptions(random.nextDouble() < 0.75? breed.primaryColor() : breed.secondaryColor(), 1);
    }

    // taken from DragonEggBlock#teleport
    private static void teleport(BlockState state, Level level, BlockPos pos)
    {
        var worldBorder = level.getWorldBorder();

        for (int i = 0; i < 1000; ++i) // excessive?
        {
            var teleportPos = pos.offset(level.getRandom().nextInt(16) - level.getRandom().nextInt(16), level.getRandom().nextInt(8) - level.getRandom().nextInt(8), level.getRandom().nextInt(16) - level.getRandom().nextInt(16));
            if (level.getBlockState(teleportPos).isAir() && worldBorder.isWithinBounds(teleportPos) && level.isInsideBuildHeight(teleportPos))
            {
                if (level.isClientSide())
                {
                    for (int j = 0; j < 128; ++j)
                    {
                        double d0 = level.getRandom().nextDouble();
                        float f = (level.getRandom().nextFloat() - 0.5F) * 0.2F;
                        float f1 = (level.getRandom().nextFloat() - 0.5F) * 0.2F;
                        float f2 = (level.getRandom().nextFloat() - 0.5F) * 0.2F;
                        double d1 = Mth.lerp(d0, teleportPos.getX(), pos.getX()) + (level.getRandom().nextDouble() - 0.5D) + 0.5D;
                        double d2 = Mth.lerp(d0, teleportPos.getY(), pos.getY()) + level.getRandom().nextDouble() - 0.5D;
                        double d3 = Mth.lerp(d0, teleportPos.getZ(), pos.getZ()) + (level.getRandom().nextDouble() - 0.5D) + 0.5D;
                        level.addParticle(ParticleTypes.PORTAL, d1, d2, d3, f, f1, f2);
                    }
                }
                else if (level.getBlockEntity(pos) instanceof HatchableEggBlockEntity old)
                {
                    // Original Dragon Egg does not have a BlockEntity to account for,
                    // so our own teleport carries the breed and name over.
                    var breed = old.getBreedHolder();
                    var name = old.getCustomName();
                    level.removeBlock(pos, false);
                    level.setBlock(teleportPos, state, Block.UPDATE_CLIENTS);
                    if (level.getBlockEntity(teleportPos) instanceof HatchableEggBlockEntity moved)
                    {
                        if (breed != null) moved.setBreed(breed);
                        moved.setCustomName(name);
                        moved.setChanged();
                        level.sendBlockUpdated(teleportPos, state, state, Block.UPDATE_CLIENTS);
                    }
                }

                return;
            }
        }
    }

    public static class Item extends BlockItem
    {
        // When destroyed, the block state is stored in a BLOCK_STATE item component
        // Important to us to know since we need to keep track of the egg's hatch stage in item form.

        public Item(ResourceKey<net.minecraft.world.item.Item> id)
        {
            super(DMLRegistry.EGG_BLOCK.get(), new Properties().setId(id).useBlockDescriptionPrefix().rarity(Rarity.EPIC));
        }

        public static ItemStack create(Holder<DragonBreed> breed)
        {
            ItemStack stack = new ItemStack(DMLRegistry.EGG_BLOCK_ITEM.get());
            stack.set(DMLRegistry.DRAGON_BREED_COMPONENT.get(), breed);
            return stack;
        }

        @Override
        public Component getName(ItemStack stack)
        {
            Holder<DragonBreed> breed = stack.get(DMLRegistry.DRAGON_BREED_COMPONENT.get());

            if (breed == null)
                return super.getName(stack);
            return Component.translatable(String.join(".", getDescriptionId(), breed.getRegisteredName().replace(':', '.')));
        }

        @Override
        @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> tooltips, TooltipFlag flag)
        {
            super.appendHoverText(stack, ctx, display, tooltips, flag);

            BlockItemStateProperties stateGetter = stack.get(DataComponents.BLOCK_STATE);
            Integer stage = stateGetter != null? stateGetter.get(HATCH_STAGE) : null;
            tooltips.accept(Component.translatable(getDescriptionId() + ".hatch_stage." + (stage == null? 0 : stage))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
