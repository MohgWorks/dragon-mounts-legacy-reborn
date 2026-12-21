package com.github.kay9.dragonmounts.dragon;

import com.github.kay9.dragonmounts.DMLRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * One spawn egg item for every breed. The breed lives in the dragon_breed component (for the name and model)
 * and in the entity data (so the vanilla spawn logic hands it to the new dragon).
 */
public class DragonSpawnEgg extends SpawnEggItem
{
    public DragonSpawnEgg(ResourceKey<Item> id)
    {
        super(new Item.Properties().setId(id));
    }

    public static ItemStack create(Holder<DragonBreed> breed)
    {
        ItemStack stack = new ItemStack(DMLRegistry.SPAWN_EGG.get());
        setBreed(stack, breed);
        return stack;
    }

    private static void setBreed(ItemStack stack, Holder<DragonBreed> breed)
    {
        // add breed data, used by entity type spawning in general.
        var tag = new CompoundTag();
        tag.putString(TameableDragon.NBT_BREED, breed.getRegisteredName());
        stack.set(DataComponents.ENTITY_DATA, TypedEntityData.of(DMLRegistry.DRAGON.get(), tag));

        // for the item model and item name
        stack.set(DMLRegistry.DRAGON_BREED_COMPONENT.get(), breed);
    }

    /**
     * Eggs made by commands or other unnatural means have no breed (or no entity data). Give them a random one.
     */
    private static void ensureBreed(ItemStack stack, Level level)
    {
        if (stack.get(DMLRegistry.DRAGON_BREED_COMPONENT.get()) instanceof Holder<DragonBreed> breed && breed.isBound())
        {
            if (stack.get(DataComponents.ENTITY_DATA) == null) setBreed(stack, breed);
            return;
        }
        setBreed(stack, DragonBreed.getRandom(level.registryAccess(), level.getRandom()));
    }

    public static boolean matchesBreed(ItemStack stack, @Nullable Holder<DragonBreed> breed)
    {
        var eggBreed = stack.get(DMLRegistry.DRAGON_BREED_COMPONENT.get());
        return breed != null && eggBreed != null && eggBreed.is(breed);
    }

    @Override
    public InteractionResult useOn(UseOnContext context)
    {
        if (!context.getLevel().isClientSide()) ensureBreed(context.getItemInHand(), context.getLevel());
        return super.useOn(context);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand)
    {
        if (!level.isClientSide()) ensureBreed(player.getItemInHand(hand), level);
        return super.use(level, player, hand);
    }

    @Override
    public Component getName(ItemStack stack)
    {
        Holder<DragonBreed> breed = stack.get(DMLRegistry.DRAGON_BREED_COMPONENT.get());

        if (breed == null) return super.getName(stack);
        return Component.translatable(String.join(".", getDescriptionId(), breed.getRegisteredName().replace(':', '.')));
    }

    public static void populateTab(HolderLookup.Provider registries, Consumer<ItemStack> registrar)
    {
        DragonBreed.registry(registries).listElements().forEach(breed -> registrar.accept(create(breed)));
    }
}
