package com.github.kay9.dragonmounts;

import com.github.kay9.dragonmounts.client.KeyMappings;
import com.github.kay9.dragonmounts.client.MountControlsMessenger;
import com.github.kay9.dragonmounts.dragon.DragonBreed;
import com.github.kay9.dragonmounts.dragon.DragonSpawnEgg;
import com.github.kay9.dragonmounts.dragon.TameableDragon;
import com.github.kay9.dragonmounts.dragon.egg.HatchableEggBlock;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Dragon Mounts Legacy
 * <br>
 * Main mod information like the ID and logger is found here.
 * Events that pertain to the game are also present here.
 * Each loader module forwards its own events to the hooks below.
 */
public class DragonMountsLegacy
{
    public static final String MOD_ID = "dragonmounts";
    public static final Logger LOG = LogUtils.getLogger();

    public static Identifier id(String path)
    {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    // ========================
    //       Load Events
    // ========================

    public static void init()
    {
        DMLRegistry.init();
        DMLConfig.loadCommon();
    }

    public static void initClient()
    {
        DMLConfig.loadClient();
    }

    public static void registerCreativeTabItems(ResourceKey<CreativeModeTab> tab, HolderLookup.Provider registries, Consumer<ItemStack> registrar)
    {
        if (tab.identifier().equals(Identifier.withDefaultNamespace("spawn_eggs"))) DragonSpawnEgg.populateTab(registries, registrar);
        if (tab.identifier().equals(Identifier.withDefaultNamespace("functional_blocks"))) HatchableEggBlock.populateTab(registries, registrar);
    }

    public static void registerEntityAttributes(BiConsumer<EntityType<? extends LivingEntity>, AttributeSupplier> registrar)
    {
        registrar.accept(DMLRegistry.DRAGON.get(), TameableDragon.createAttributes().build());
    }

    // ========================
    //       Game Events
    // ========================

    /**
     * @return true if the interaction was handled (and the vanilla one must be cancelled).
     */
    public static boolean overrideVanillaDragonEgg(Level level, BlockPos pos, Player player)
    {
        if (DMLConfig.allowEggOverride() && level.getBlockState(pos).is(Blocks.DRAGON_EGG))
        {
            var end = DragonBreed.get(DragonBreed.BuiltIn.END, level.registryAccess());
            if (end != null)
            {
                if (!level.isClientSide())
                {
                    var state = DMLRegistry.EGG_BLOCK.get().defaultBlockState().setValue(HatchableEggBlock.HATCHING, true);
                    HatchableEggBlock.place((ServerLevel) level, pos, state, end);
                }
                return true;
            }
        }
        return false;
    }

    public static void clientTick()
    {
        MountControlsMessenger.tick();
        KeyMappings.tick();
    }
}
