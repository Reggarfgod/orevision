package com.reggarf.mods.orevision.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class BlockClassifier {

    private static final TagKey<Block> COMMON_ORES = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "ores"));
    private static final TagKey<Block> COMMON_CHESTS = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "chests"));
    private static final TagKey<Block> COMMON_BARRELS = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "barrels"));

    /** Dynamically learned modded storage blocks discovered from loaded BlockEntities. */
    private static final Set<Block> DISCOVERED_STORAGE_BLOCKS = ConcurrentHashMap.newKeySet();

    private BlockClassifier() {
    }

    private static boolean hasTag(BlockState state, TagKey<Block> tag) {
        try {
            return state.is(tag);
        } catch (IllegalStateException ignored) {
            // Tags are not bound yet during early client init or on the title screen.
            return false;
        }
    }

    public static boolean isOre(Block block) {
        if (block == null || block == Blocks.AIR) return false;
        BlockState state = block.defaultBlockState();
        if (hasTag(state, COMMON_ORES)) return true;
        if (block == Blocks.ANCIENT_DEBRIS
                || block == Blocks.GILDED_BLACKSTONE
                || block == Blocks.BUDDING_AMETHYST) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id != null) {
            String path = id.getPath();
            if (path.endsWith("_ore") || path.contains("_ore_")) {
                return true;
            }
        }
        return false;
    }

    public static boolean isStorageBlock(Block block) {
        return isStorageBlock(block, null);
    }

    public static boolean isStorageBlock(Block block, @Nullable BlockEntity be) {
        if (block == null || block == Blocks.AIR) return false;

        if (be != null) {
            if (be instanceof Container
                    || be instanceof EnderChestBlockEntity
                    || be instanceof SpawnerBlockEntity
                    || be instanceof TrialSpawnerBlockEntity
                    || be instanceof VaultBlockEntity) {
                DISCOVERED_STORAGE_BLOCKS.add(block);
                return true;
            }
        }

        if (DISCOVERED_STORAGE_BLOCKS.contains(block)) {
            return true;
        }

        BlockState state = block.defaultBlockState();
        if (hasTag(state, COMMON_CHESTS)
                || hasTag(state, COMMON_BARRELS)
                || hasTag(state, BlockTags.SHULKER_BOXES)) {
            return true;
        }

        if (block instanceof AbstractChestBlock<?>
                || block instanceof BarrelBlock
                || block instanceof ShulkerBoxBlock
                || block instanceof AbstractFurnaceBlock
                || block instanceof HopperBlock
                || block instanceof DispenserBlock
                || block instanceof DropperBlock
                || block instanceof BrewingStandBlock
                || block instanceof CrafterBlock
                || block instanceof ChiseledBookShelfBlock
                || block instanceof DecoratedPotBlock
                || block instanceof JukeboxBlock
                || block instanceof SpawnerBlock
                || block instanceof TrialSpawnerBlock
                || block instanceof VaultBlock) {
            return true;
        }

        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id != null && !id.getNamespace().equals("minecraft")) {
            String path = id.getPath();
            if (path.contains("chest")
                    || path.contains("barrel")
                    || path.contains("shulker")
                    || path.contains("crate")
                    || path.contains("drawer")
                    || path.contains("cabinet")
                    || path.contains("locker")
                    || path.contains("safe")
                    || path.contains("strongbox")
                    || path.contains("backpack")
                    || path.contains("vault")
                    || path.contains("storage_unit")
                    || path.contains("bin")) {
                return true;
            }
        }
        return false;
    }

    public static String storageSubtype(Block block) {
        if (block instanceof EnderChestBlock) return "Ender";
        if (block instanceof TrappedChestBlock) return "Trapped";
        BlockState state = block.defaultBlockState();
        if (block instanceof AbstractChestBlock<?> || hasTag(state, COMMON_CHESTS)) return "Chest";
        if (block instanceof ShulkerBoxBlock || hasTag(state, BlockTags.SHULKER_BOXES)) return "Shulker";
        if (block instanceof BarrelBlock || hasTag(state, COMMON_BARRELS)) return "Barrel";
        if (block instanceof AbstractFurnaceBlock) return "Furnace";
        if (block instanceof HopperBlock) return "Hopper";
        if (block instanceof DispenserBlock || block instanceof DropperBlock) return "Redstone";
        if (block instanceof SpawnerBlock || block instanceof TrialSpawnerBlock || block instanceof VaultBlock) return "Dungeon";
        return "Container";
    }

    public static boolean isDefaultStorageEnabled(Block block) {
        // Highlight key containers out of the box; noisy/common decor blocks start optional.
        return !(block instanceof DecoratedPotBlock
                || block instanceof ChiseledBookShelfBlock
                || block instanceof JukeboxBlock);
    }

    public static Set<Block> getDiscoveredStorageBlocks() {
        return DISCOVERED_STORAGE_BLOCKS;
    }

    public static void clearDiscovered() {
        DISCOVERED_STORAGE_BLOCKS.clear();
    }
}
