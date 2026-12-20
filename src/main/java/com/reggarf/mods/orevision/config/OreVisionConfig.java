package com.reggarf.mods.orevision.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import com.reggarf.mods.orevision.client.ZoomController;
import com.reggarf.mods.orevision.scanner.BlockScanner;
import com.reggarf.mods.orevision.scanner.BoxRenderMode;
import com.reggarf.mods.orevision.scanner.EspRenderer;
import com.reggarf.mods.orevision.scanner.StorageItemCache;
import com.reggarf.mods.orevision.screen.OreVisionScreen;
import com.reggarf.mods.orevision.screen.StyleEditorScreen;
import com.reggarf.mods.orevision.util.BlockClassifier;
import com.reggarf.mods.orevision.util.ClientCompat;
import com.reggarf.mods.orevision.util.ColorUtil;
import com.reggarf.mods.orevision.util.EntityClassifier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

public final class OreVisionConfig {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Map<ResourceLocation, TargetEntry> ORES = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, TargetEntry> STORAGE = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, TargetEntry> BLOCKS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, TargetEntry> ENTITIES = new ConcurrentHashMap<>();
    private static final Map<String, PlayerEntry> PLAYERS = new ConcurrentHashMap<>();
    private static final Set<ResourceLocation> STORAGE_ITEM_FILTER = ConcurrentHashMap.newKeySet();

    private static volatile ModSettings settings = new ModSettings();
    private static volatile boolean dirty = false;
    private static volatile long lastSaveCheckMs = 0L;
    private static volatile int configRevision = 1;
    private static volatile boolean loaded = false;
    private static volatile boolean killed = false;

    private OreVisionConfig() {
    }

    public static Path getConfigDir() {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config")
                .resolve("orevision");
    }

    private static Path getConfigFile() {
        return getConfigDir().resolve("config.json");
    }

    private static Path getLegacyOresFile() {
        return getConfigDir().resolve("orevision_ores.json");
    }

    public static ModSettings settings() {
        return settings;
    }

    public static int revision() {
        return configRevision;
    }

    public static boolean isKilled() {
        return killed;
    }

    public static void markDirty() {
        if (killed) return;
        dirty = true;
        configRevision++;
    }

    public static void markDirtyAndBumpRevision() {
        markDirty();
    }

    public static void flushIfDirty(boolean force) {
        if (killed || !dirty) return;
        long now = System.currentTimeMillis();
        if (!force && now - lastSaveCheckMs < 750L) return;
        lastSaveCheckMs = now;
        save();
    }

    public static synchronized void load() {
        ORES.clear();
        STORAGE.clear();
        BLOCKS.clear();
        ENTITIES.clear();
        PLAYERS.clear();
        STORAGE_ITEM_FILTER.clear();
        settings = new ModSettings();

        Path file = getConfigFile();
        if (Files.exists(file)) {
            try {
                String json = Files.readString(file);
                ConfigData data = GSON.fromJson(json, ConfigData.class);
                if (data != null) {
                    if (data.settings != null) {
                        settings = data.settings;
                        settings.clampAll();
                    }
                    readTargetMap(data.ores, ORES);
                    readTargetMap(data.storage, STORAGE);
                    readTargetMap(data.blocks, BLOCKS);
                    readTargetMap(data.entities, ENTITIES);
                    if (data.players != null) {
                        data.players.forEach((k, v) -> {
                            if (k != null && v != null) {
                                PLAYERS.put(k.toLowerCase(Locale.ROOT), v);
                            }
                        });
                    }
                    if (data.storageItemFilter != null) {
                        for (String raw : data.storageItemFilter) {
                            ResourceLocation id = ResourceLocation.tryParse(raw);
                            if (id != null) {
                                STORAGE_ITEM_FILTER.add(id);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to load OreVision config.json, using defaults", e);
            }
        } else {
            migrateLegacyOres();
        }

        loaded = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null) {
            ensureDefaultsPopulated();
        }
        dirty = false;
        configRevision++;
    }

    private static void migrateLegacyOres() {
        Path legacy = getLegacyOresFile();
        if (!Files.exists(legacy)) return;
        try {
            String json = Files.readString(legacy);
            Type type = new TypeToken<Map<String, LegacyOreEntry>>() {}.getType();
            Map<String, LegacyOreEntry> old = GSON.fromJson(json, type);
            if (old != null) {
                old.forEach((k, v) -> {
                    ResourceLocation id = ResourceLocation.tryParse(k);
                    if (id != null && v != null) {
                        int color = v.color == 0 ? 0xFFFFFFFF : (v.color | 0xFF000000);
                        ORES.put(id, new TargetEntry(v.enabled, color));
                    }
                });
                LOGGER.info("Migrated {} legacy ore entries from orevision_ores.json", old.size());
                dirty = true;
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to migrate legacy OreVision config", e);
        }
    }

    public static synchronized void save() {
        if (killed) return;
        try {
            Path file = getConfigFile();
            Files.createDirectories(file.getParent());

            ConfigData data = new ConfigData();
            settings.clampAll();
            data.settings = settings;
            data.ores = writeTargetMap(ORES);
            data.storage = writeTargetMap(STORAGE);
            data.blocks = writeTargetMap(BLOCKS);
            data.entities = writeTargetMap(ENTITIES);
            data.players = new TreeMap<>(PLAYERS);
            List<String> filterIds = new ArrayList<>(STORAGE_ITEM_FILTER.size());
            for (ResourceLocation id : STORAGE_ITEM_FILTER) {
                filterIds.add(id.toString());
            }
            Collections.sort(filterIds);
            data.storageItemFilter = filterIds;

            Files.writeString(file, GSON.toJson(data));
            dirty = false;
            lastSaveCheckMs = System.currentTimeMillis();
        } catch (Exception e) {
            LOGGER.error("Failed to save OreVision config", e);
        }
    }

    public static void ensureDefaultsPopulated() {
        if (killed || !loaded) return;

        for (Block block : BuiltInRegistries.BLOCK) {
            if (block == Blocks.AIR) continue;
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (id == null) continue;

            if (BlockClassifier.isOre(block)) {
                ORES.computeIfAbsent(id, k -> new TargetEntry(true, ColorUtil.defaultBlockColor(k, block)));
            } else if (BlockClassifier.isStorageBlock(block)) {
                STORAGE.computeIfAbsent(id, k -> new TargetEntry(
                        BlockClassifier.isDefaultStorageEnabled(block),
                        ColorUtil.defaultBlockColor(k, block)
                ));
            }
        }

        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (ClientCompat.isPlayerEntity(type)) continue;
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (id == null) continue;
            ENTITIES.computeIfAbsent(id, k -> new TargetEntry(
                    EntityClassifier.isDefaultEnabled(type),
                    ColorUtil.defaultEntityColor(type)
            ));
        }
    }

    public static Map<ResourceLocation, TargetEntry> mapFor(EspCategory category) {
        return switch (category) {
            case ORES -> ORES;
            case STORAGE -> STORAGE;
            case BLOCKS -> BLOCKS;
            case ENTITIES -> ENTITIES;
            case PLAYERS -> throw new IllegalArgumentException("Players use PlayerEntry map");
        };
    }

    public static TargetEntry getOre(ResourceLocation id) {
        return ORES.computeIfAbsent(id, k -> new TargetEntry(true,
                ColorUtil.defaultBlockColor(k, BuiltInRegistries.BLOCK.get(k))));
    }

    public static TargetEntry getStorage(ResourceLocation id) {
        return STORAGE.computeIfAbsent(id, k -> {
            Block b = BuiltInRegistries.BLOCK.get(k);
            return new TargetEntry(BlockClassifier.isDefaultStorageEnabled(b), ColorUtil.defaultBlockColor(k, b));
        });
    }

    public static TargetEntry getTrackedBlock(ResourceLocation id) {
        return BLOCKS.get(id);
    }

    public static TargetEntry getOrCreateTrackedBlock(ResourceLocation id) {
        return BLOCKS.computeIfAbsent(id, k -> new TargetEntry(true,
                ColorUtil.defaultBlockColor(k, BuiltInRegistries.BLOCK.get(k))));
    }

    public static void removeTrackedBlock(ResourceLocation id) {
        if (BLOCKS.remove(id) != null) {
            markDirty();
        }
    }

    public static TargetEntry getEntity(ResourceLocation id) {
        return ENTITIES.computeIfAbsent(id, k -> {
            EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.get(k);
            return new TargetEntry(EntityClassifier.isDefaultEnabled(t), ColorUtil.defaultEntityColor(t));
        });
    }

    public static PlayerEntry getPlayer(String username) {
        String key = username.toLowerCase(Locale.ROOT);
        return PLAYERS.get(key);
    }

    public static PlayerEntry getOrCreatePlayer(String username) {
        String key = username.toLowerCase(Locale.ROOT);
        return PLAYERS.computeIfAbsent(key, k -> new PlayerEntry(true, false, 0, false, true));
    }

    public static Map<ResourceLocation, TargetEntry> ores() {
        return ORES;
    }

    public static Map<ResourceLocation, TargetEntry> storage() {
        return STORAGE;
    }

    public static Map<ResourceLocation, TargetEntry> blocks() {
        return BLOCKS;
    }

    public static Map<ResourceLocation, TargetEntry> entities() {
        return ENTITIES;
    }

    public static Map<String, PlayerEntry> players() {
        return PLAYERS;
    }

    public static int defaultColorFor(EspCategory category, ResourceLocation id) {
        if (category == EspCategory.ENTITIES) {
            return ColorUtil.defaultEntityColor(BuiltInRegistries.ENTITY_TYPE.get(id));
        }
        return ColorUtil.defaultBlockColor(id, BuiltInRegistries.BLOCK.get(id));
    }

    public static void resetEntryColor(EspCategory category, ResourceLocation id) {
        Map<ResourceLocation, TargetEntry> map = mapFor(category);
        TargetEntry entry = map.get(id);
        if (entry != null) {
            entry.color = defaultColorFor(category, id);
            entry.styleOverride = null;
            entry.tracer = false;
            entry.label = false;
            markDirty();
        }
    }

    public static void resetCategory(EspCategory category) {
        switch (category) {
            case ORES -> ORES.forEach((id, e) -> {
                e.enabled = true;
                e.color = ColorUtil.defaultBlockColor(id, BuiltInRegistries.BLOCK.get(id));
                e.tracer = false;
                e.label = false;
                e.styleOverride = null;
            });
            case STORAGE -> STORAGE.forEach((id, e) -> {
                Block b = BuiltInRegistries.BLOCK.get(id);
                e.enabled = BlockClassifier.isDefaultStorageEnabled(b);
                e.color = ColorUtil.defaultBlockColor(id, b);
                e.tracer = false;
                e.label = false;
                e.styleOverride = null;
            });
            case BLOCKS -> BLOCKS.clear();
            case ENTITIES -> ENTITIES.forEach((id, e) -> {
                EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.get(id);
                e.enabled = EntityClassifier.isDefaultEnabled(t);
                e.color = ColorUtil.defaultEntityColor(t);
                e.tracer = false;
                e.label = false;
                e.styleOverride = null;
            });
            case PLAYERS -> {
                PLAYERS.clear();
                settings.playerShowSelf = false;
                settings.playerShowHealth = true;
                settings.playerShowArmor = true;
                settings.playerShowInvisible = true;
                settings.playerBoxMode = PlayerBoxMode.BOX_3D;
                settings.playerSkeleton = false;
                settings.playerTracers = false;
                settings.playerLabels = true;
                settings.playerColorMode = PlayerColorMode.CUSTOM;
                settings.playerDefaultColor = 0xFFFF4D6D;
                settings.playerFriendColor = 0xFF38BDF8;
                settings.playerUseSneakColor = true;
                settings.playerSneakColor = 0xFFFFC857;
            }
        }
        markDirty();
    }

    public static void resetAllSettings() {
        boolean master = settings.masterEnabled;
        settings = new ModSettings();
        settings.masterEnabled = master;
        markDirty();
        save();
    }

    public static void applyProfile(String profile) {
        switch (profile) {
            case "mining" -> {
                settings.oresEnabled = true;
                settings.storageEnabled = false;
                settings.blocksEnabled = false;
                settings.entitiesEnabled = false;
                settings.playersEnabled = false;
                settings.renderMode = BoxRenderMode.BOTH;
                settings.depthMode = DepthMode.THROUGH_WALLS;
                settings.scanRadius = 48;
                settings.fillOpacity = 0.22f;
                settings.outlineOpacity = 1.0f;
                settings.tracersEnabled = false;
            }
            case "storage" -> {
                settings.oresEnabled = false;
                settings.storageEnabled = true;
                settings.blocksEnabled = true;
                settings.entitiesEnabled = false;
                settings.playersEnabled = false;
                settings.renderMode = BoxRenderMode.BOTH;
                settings.storageRadius = 96;
                settings.storageLabels = true;
                settings.storageTracers = false;
                settings.fillOpacity = 0.28f;
            }
            case "pvp" -> {
                settings.oresEnabled = false;
                settings.storageEnabled = true;
                settings.blocksEnabled = false;
                settings.entitiesEnabled = false;
                settings.playersEnabled = true;
                settings.playerTracers = true;
                settings.playerLabels = true;
                settings.playerShowHealth = true;
                settings.playerShowArmor = true;
                settings.playerShowInvisible = true;
                settings.renderMode = BoxRenderMode.CORNER;
                settings.tracersEnabled = true;
            }
            default -> {
                settings.oresEnabled = true;
                settings.storageEnabled = true;
                settings.blocksEnabled = true;
                settings.entitiesEnabled = false;
                settings.playersEnabled = true;
                settings.renderMode = BoxRenderMode.BOTH;
                settings.depthMode = DepthMode.THROUGH_WALLS;
                settings.scanRadius = 40;
                settings.storageRadius = 64;
                settings.entityRange = 128;
                settings.fillOpacity = 0.20f;
                settings.outlineOpacity = 0.95f;
                settings.tracersEnabled = false;
                settings.storageLabels = false;
                settings.playerTracers = false;
            }
        }
        settings.clampAll();
        markDirty();
        save();
    }

    public static synchronized void killModAndDeleteConfig(Minecraft mc) {
        if (killed) return;
        killed = true;
        dirty = false;

        // Disable all runtime features immediately for the remainder of this session.
        settings.masterEnabled = false;
        settings.brightnessEnabled = false;
        settings.hudEnabled = false;
        settings.oresEnabled = false;
        settings.storageEnabled = false;
        settings.blocksEnabled = false;
        settings.entitiesEnabled = false;
        settings.playersEnabled = false;
        settings.spectatorWarningEnabled = false;

        ORES.clear();
        STORAGE.clear();
        BLOCKS.clear();
        ENTITIES.clear();
        PLAYERS.clear();
        STORAGE_ITEM_FILTER.clear();
        ColorUtil.clearCache();
        BlockClassifier.clearDiscovered();
        BlockScanner.shutdown();
        StorageItemCache.clear();
        ZoomController.reset();
        EspRenderer.clearScreenBoxes2D();

        deleteOwnConfigDirectory();

        if (mc != null) {
            net.minecraft.client.gui.screens.Screen screen = ClientCompat.getScreen(mc);
            if (screen instanceof OreVisionScreen || screen instanceof StyleEditorScreen) {
                ClientCompat.setScreen(mc, null);
            }
            ClientCompat.sendOverlay(
                    mc,
                    Component.literal("OreVision stopped and config deleted.").withStyle(ChatFormatting.RED)
            );
        }
    }

    private static void deleteOwnConfigDirectory() {
        try {
            Path gameConfigDir = Minecraft.getInstance().gameDirectory.toPath()
                    .resolve("config")
                    .toAbsolutePath()
                    .normalize();
            Path ownDir = getConfigDir().toAbsolutePath().normalize();

            // Strictly guard deletion to <gameDir>/config/orevision only.
            if (!ownDir.getParent().equals(gameConfigDir)
                    || !ownDir.getFileName().toString().equals("orevision")
                    || !Files.exists(ownDir)) {
                return;
            }

            try (Stream<Path> walk = Files.walk(ownDir)) {
                List<Path> paths = walk.sorted(Comparator.reverseOrder()).toList();
                for (Path p : paths) {
                    Files.deleteIfExists(p);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to delete OreVision config directory", e);
        }
    }

    public static Set<ResourceLocation> storageItemFilter() {
        return STORAGE_ITEM_FILTER;
    }

    public static boolean isStorageItemFiltered(ResourceLocation id) {
        return id != null && STORAGE_ITEM_FILTER.contains(id);
    }

    public static void toggleStorageItemFilter(ResourceLocation id) {
        if (id == null) return;
        if (!STORAGE_ITEM_FILTER.remove(id)) {
            STORAGE_ITEM_FILTER.add(id);
        }
        markDirty();
    }

    public static void clearStorageItemFilter() {
        if (STORAGE_ITEM_FILTER.isEmpty()) return;
        STORAGE_ITEM_FILTER.clear();
        markDirty();
    }

    public static long countEnabled(EspCategory category) {
        if (category == EspCategory.PLAYERS) {
            return PLAYERS.values().stream().filter(p -> p.enabled).count();
        }
        return mapFor(category).values().stream().filter(e -> e.enabled).count();
    }

    private static void readTargetMap(Map<String, TargetEntry> source, Map<ResourceLocation, TargetEntry> dest) {
        if (source == null) return;
        source.forEach((k, v) -> {
            if (k == null || v == null) return;
            ResourceLocation id = ResourceLocation.tryParse(k);
            if (id != null) {
                if ((v.color >>> 24) == 0 && (v.color & 0xFFFFFF) != 0) {
                    v.color |= 0xFF000000;
                }
                dest.put(id, v);
            }
        });
    }

    private static Map<String, TargetEntry> writeTargetMap(Map<ResourceLocation, TargetEntry> source) {
        Map<String, TargetEntry> out = new TreeMap<>();
        source.forEach((id, entry) -> out.put(id.toString(), entry));
        return out;
    }

    private static class ConfigData {
        ModSettings settings;
        Map<String, TargetEntry> ores;
        Map<String, TargetEntry> storage;
        Map<String, TargetEntry> blocks;
        Map<String, TargetEntry> entities;
        Map<String, PlayerEntry> players;
        List<String> storageItemFilter;
    }

    private static class LegacyOreEntry {
        boolean enabled;
        int color;
    }
}
