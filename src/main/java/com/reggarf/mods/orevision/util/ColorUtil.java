package com.reggarf.mods.orevision.util;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.awt.Color;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class ColorUtil {

    private static final Map<ResourceLocation, Integer> BLOCK_COLOR_CACHE = new ConcurrentHashMap<>();

    public static final int[] PRESET_PALETTE = new int[]{
            0xFF38E8FF, 0xFF0EA5E9, 0xFF3D7BFF, 0xFF818CF8,
            0xFFB05CFF, 0xFFEC4899, 0xFFFF4D6D, 0xFFFF3B3B,
            0xFFF97316, 0xFFF59E0B, 0xFFFFD84D, 0xFFA3E635,
            0xFF2EE86C, 0xFF14B8A6, 0xFFE2E8F0, 0xFF94A3B8
    };

    private ColorUtil() {
    }

    public static int defaultBlockColor(ResourceLocation id, Block block) {
        if (id == null) return 0xFFE2E8F0;
        Integer cached = BLOCK_COLOR_CACHE.get(id);
        if (cached != null) return cached;

        int resolved = resolveBlockColor(id, block);
        BLOCK_COLOR_CACHE.put(id, resolved);
        return resolved;
    }

    public static int resolveBlockColor(ResourceLocation id, Block block) {
        if (block instanceof ShulkerBoxBlock shulker) {
            DyeColor dye = shulker.getColor();
            if (dye != null) {
                return boostVisibility(0xFF000000 | dye.getFireworkColor());
            }
            return 0xFFC084FC;
        }

        String path = id.getPath();

        // Curated high-contrast ore palette
        if (path.contains("diamond")) return 0xFF38E8FF;
        if (path.contains("emerald")) return 0xFF2EE86C;
        if (path.contains("ancient_debris") || path.contains("netherite")) return 0xFFD9825B;
        if (path.contains("gilded_blackstone")) return 0xFFF5B82E;
        if (path.contains("gold")) return 0xFFFFD84D;
        if (path.contains("iron")) return 0xFFE8C6AD;
        if (path.contains("copper")) return 0xFFF08A4B;
        if (path.contains("redstone")) return 0xFFFF3B3B;
        if (path.contains("lapis")) return 0xFF4285FF;
        if (path.contains("coal")) return 0xFF8B949E;
        if (path.contains("quartz")) return 0xFFF1ECE6;
        if (path.contains("amethyst")) return 0xFFC084FC;

        // Curated storage palette
        if (path.equals("ender_chest")) return 0xFFB05CFF;
        if (path.equals("trapped_chest")) return 0xFFFF6242;
        if (path.contains("chest")) return 0xFFF5B041;
        if (path.contains("barrel")) return 0xFFD49253;
        if (path.equals("trial_spawner")) return 0xFFFB7185;
        if (path.contains("spawner")) return 0xFF22D3EE;
        if (path.equals("vault")) return 0xFFFBBF24;
        if (path.contains("blast_furnace")) return 0xFF94A3B8;
        if (path.contains("smoker")) return 0xFFC2783A;
        if (path.contains("furnace")) return 0xFFF97316;
        if (path.contains("hopper")) return 0xFFCBD5E1;
        if (path.contains("brewing_stand")) return 0xFFE879F9;
        if (path.contains("crafter")) return 0xFFA78BFA;
        if (path.contains("dispenser") || path.contains("dropper")) return 0xFFCBD5E1;
        if (path.contains("chiseled_bookshelf")) return 0xFFD9A066;
        if (path.contains("decorated_pot")) return 0xFFE07A5F;
        if (path.contains("jukebox")) return 0xFFEC4899;

        // Dynamic extraction from inferred drop item or block texture
        if (block != null) {
            Item inferred = inferDropItem(id);
            if (inferred != Items.AIR) {
                int extracted = extractItemColor(inferred);
                if (extracted != 0) return extracted;
            }
            Item blockItem = block.asItem();
            if (blockItem != Items.AIR) {
                int extracted = extractItemColor(blockItem);
                if (extracted != 0) return extracted;
            }
        }

        return stableColorFromId(id);
    }

    public static int defaultEntityColor(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        String path = id != null ? id.getPath() : "";
        if (path.equals("item")) return 0xFF38BDF8;
        if (path.equals("experience_orb")) return 0xFFA3E635;
        if (path.equals("wither") || path.equals("ender_dragon") || path.equals("warden")) {
            return 0xFFE879F9;
        }
        if (path.equals("villager") || path.equals("wandering_trader")) {
            return 0xFF34D399;
        }
        if (path.equals("iron_golem") || path.equals("snow_golem")) {
            return 0xFFE2E8F0;
        }
        if (path.contains("chest") || path.contains("hopper")) {
            return 0xFFF59E0B;
        }
        MobCategory cat = type.getCategory();
        return switch (cat) {
            case MONSTER -> 0xFFFF4D6D;
            case CREATURE -> 0xFF4ADE80;
            case AMBIENT -> 0xFF94A3B8;
            case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> 0xFF22D3EE;
            case MISC -> stableColorFromId(id);
        };
    }

    private static Item inferDropItem(ResourceLocation blockId) {
        String ns = blockId.getNamespace();
        String path = blockId.getPath();

        String base = path
                .replace("deepslate_", "")
                .replace("nether_", "")
                .replace("netherrack_", "")
                .replace("endstone_", "")
                .replace("end_", "")
                .replace("_ore", "")
                .replace("_ores", "");

        if (base.equals(path)) return Items.AIR;

        String[] candidates = new String[]{"raw_" + base, base + "_ingot", base + "_gem", base};
        for (String candidate : candidates) {
            Item item = lookupItem(ns, candidate);
            if (item != Items.AIR) return item;
            if (!ns.equals("minecraft")) {
                item = lookupItem("minecraft", candidate);
                if (item != Items.AIR) return item;
            }
        }
        return Items.AIR;
    }

    private static Item lookupItem(String namespace, String path) {
        ResourceLocation id = ResourceLocation.tryBuild(namespace, path);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return Items.AIR;
        return BuiltInRegistries.ITEM.get(id);
    }

    private static int extractItemColor(Item item) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null) return 0;

            //? if >=26.1 {
            /*Block block = Block.byItem(item);
            if (block == net.minecraft.world.level.block.Blocks.AIR) return 0;
            TextureAtlasSprite sprite = mc.getModelManager()
                    .getBlockStateModelSet()
                    .getParticleMaterial(block.defaultBlockState())
                    .sprite();
            *///?} else {
            if (mc.getItemRenderer() == null) return 0;
            TextureAtlasSprite sprite = mc.getItemRenderer()
                    .getModel(new ItemStack(item), null, null, 0)
                    .getParticleIcon();
            //?}
            if (sprite == null || sprite.contents() == null) return 0;

            ResourceLocation spriteId = sprite.contents().name();
            ResourceLocation texLoc = spriteId.withPath(p -> "textures/" + p + ".png");
            Optional<Resource> res = mc.getResourceManager().getResource(texLoc);
            if (res.isEmpty()) return 0;

            try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                if (img.format() != NativeImage.Format.RGBA) return 0;

                int[] hueCount = new int[360];
                int[][] rgbSum = new int[360][3];
                int totalR = 0, totalG = 0, totalB = 0, totalCount = 0;

                int w = img.getWidth();
                int h = img.getHeight();
                for (int x = 0; x < w; x++) {
                    for (int y = 0; y < h; y++) {
                        //? if >=26.1 {
                        /*int argb = img.getPixel(x, y);
                        int a = (argb >>> 24) & 0xFF;
                        int r = (argb >> 16) & 0xFF;
                        int g = (argb >> 8) & 0xFF;
                        int b = argb & 0xFF;
                        *///?} else {
                        // NativeImage.getPixelRGBA stores little-endian RGBA bytes: 0xAABBGGRR
                        int abgr = img.getPixelRGBA(x, y);
                        int a = (abgr >>> 24) & 0xFF;
                        int r = abgr & 0xFF;
                        int g = (abgr >> 8) & 0xFF;
                        int b = (abgr >> 16) & 0xFF;
                        //?}
                        if (a < 40) continue;

                        if (r + g + b < 90) continue;
                        totalR += r;
                        totalG += g;
                        totalB += b;
                        totalCount++;

                        float[] hsv = Color.RGBtoHSB(r, g, b, null);
                        if (hsv[1] < 0.28f || hsv[2] < 0.35f) continue;

                        int hue = Math.min(359, (int) (hsv[0] * 359));
                        hueCount[hue]++;
                        rgbSum[hue][0] += r;
                        rgbSum[hue][1] += g;
                        rgbSum[hue][2] += b;
                    }
                }

                int bestHue = -1;
                int bestCount = 0;
                for (int i = 0; i < 360; i++) {
                    if (hueCount[i] > bestCount) {
                        bestCount = hueCount[i];
                        bestHue = i;
                    }
                }

                if (bestHue != -1 && bestCount >= 3) {
                    int r = rgbSum[bestHue][0] / bestCount;
                    int g = rgbSum[bestHue][1] / bestCount;
                    int b = rgbSum[bestHue][2] / bestCount;
                    return boostVisibility(0xFF000000 | (r << 16) | (g << 8) | b);
                }

                if (totalCount > 0) {
                    int r = totalR / totalCount;
                    int g = totalG / totalCount;
                    int b = totalB / totalCount;
                    return boostVisibility(0xFF000000 | (r << 16) | (g << 8) | b);
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    public static int stableColorFromId(ResourceLocation id) {
        if (id == null) return 0xFFE2E8F0;
        int h = Math.abs(id.toString().hashCode());
        float hue = (h % 360) / 360.0f;
        float sat = 0.62f + ((h >> 8) & 0x1F) / 100.0f;
        float val = 0.92f;
        return 0xFF000000 | (Color.HSBtoRGB(hue, Math.min(0.88f, sat), val) & 0xFFFFFF);
    }

    public static int boostVisibility(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        float[] hsv = Color.RGBtoHSB(r, g, b, null);
        float s = hsv[1] < 0.08f ? hsv[1] : Math.max(0.45f, Math.min(0.95f, hsv[1] * 1.15f));
        float v = Math.max(0.75f, Math.min(1.0f, hsv[2] * 1.2f));
        return (a << 24) | (Color.HSBtoRGB(hsv[0], s, v) & 0xFFFFFF);
    }

    public static int healthColor(float ratio) {
        float t = Math.max(0.0f, Math.min(1.0f, ratio));
        float hue = t * 0.34f; // 0.0 red -> 0.17 yellow -> 0.34 green
        return 0xFF000000 | (Color.HSBtoRGB(hue, 0.85f, 1.0f) & 0xFFFFFF);
    }

    public static int withAlpha(int argb, float alphaMultiplier) {
        int baseA = (argb >>> 24) & 0xFF;
        int a = Math.max(0, Math.min(255, Math.round(baseA * alphaMultiplier)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static int packArgb(int a, int r, int g, int b) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int hsvToRgb(float h, float s, float v) {
        return Color.HSBtoRGB(h, s, v) & 0xFFFFFF;
    }

    public static float[] rgbToHsv(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return Color.RGBtoHSB(r, g, b, null);
    }

    public static String formatHex(int argb, boolean includeAlpha) {
        if (includeAlpha) {
            return String.format("#%08X", argb);
        }
        return String.format("#%06X", argb & 0xFFFFFF);
    }

    public static Integer parseHex(String text, int fallbackAlpha) {
        if (text == null) return null;
        String clean = text.trim();
        if (clean.startsWith("#")) clean = clean.substring(1);
        if (clean.startsWith("0x") || clean.startsWith("0X")) clean = clean.substring(2);
        try {
            if (clean.length() == 6) {
                int rgb = Integer.parseInt(clean, 16);
                return ((fallbackAlpha & 0xFF) << 24) | rgb;
            }
            if (clean.length() == 8) {
                return (int) Long.parseLong(clean, 16);
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    public static void clearCache() {
        BLOCK_COLOR_CACHE.clear();
    }
}
