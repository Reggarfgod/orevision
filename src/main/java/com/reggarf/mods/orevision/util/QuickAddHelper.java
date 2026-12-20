package com.reggarf.mods.orevision.util;

import com.reggarf.mods.orevision.config.EspCategory;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.config.TargetEntry;
import com.reggarf.mods.orevision.scanner.BlockScanner;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class QuickAddHelper {

    private QuickAddHelper() {
    }

    public static void addFromHand(Minecraft mc) {
        if (mc.player == null) return;
        ItemStack stack = mc.player.getMainHandItem();
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            stack = mc.player.getOffhandItem();
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem offBlockItem)) {
                notify(mc, Component.literal("Hold a block in your hand to add it.").withStyle(ChatFormatting.YELLOW));
                return;
            }
            addBlock(mc, offBlockItem.getBlock());
            return;
        }
        addBlock(mc, blockItem.getBlock());
    }

    public static void addLookingAt(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult bhr) || hit.getType() != HitResult.Type.BLOCK) {
            hit = mc.player.pick(96.0, 0.0f, false);
        }
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            Block block = mc.level.getBlockState(bhr.getBlockPos()).getBlock();
            addBlock(mc, block);
            return;
        }
        notify(mc, Component.literal("Look at a block to add it.").withStyle(ChatFormatting.YELLOW));
    }

    public static EspCategory addBlock(Minecraft mc, Block block) {
        if (block == null || block == Blocks.AIR) {
            notify(mc, Component.literal("Cannot add air.").withStyle(ChatFormatting.RED));
            return null;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id == null) return null;

        EspCategory target;
        TargetEntry entry;
        if (BlockClassifier.isOre(block)) {
            target = EspCategory.ORES;
            entry = OreVisionConfig.getOre(id);
            entry.enabled = true;
            OreVisionConfig.settings().oresEnabled = true;
        } else if (BlockClassifier.isStorageBlock(block)) {
            target = EspCategory.STORAGE;
            entry = OreVisionConfig.getStorage(id);
            entry.enabled = true;
            OreVisionConfig.settings().storageEnabled = true;
        } else {
            target = EspCategory.BLOCKS;
            entry = OreVisionConfig.getOrCreateTrackedBlock(id);
            entry.enabled = true;
            OreVisionConfig.settings().blocksEnabled = true;
        }

        OreVisionConfig.markDirty();
        OreVisionConfig.save();
        BlockScanner.requestImmediateRescan();

        notify(mc, Component.literal("OreVision: Enabled ")
                .withStyle(ChatFormatting.AQUA)
                .append(block.getName().copy().withStyle(ChatFormatting.WHITE))
                .append(Component.literal(" (" + target.label() + ")").withStyle(ChatFormatting.GRAY)));
        return target;
    }

    public static void notify(Minecraft mc, Component message) {
        if (mc.player != null) {
            mc.player.displayClientMessage(message, true);
        }
    }
}
