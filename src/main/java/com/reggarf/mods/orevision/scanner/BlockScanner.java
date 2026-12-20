package com.reggarf.mods.orevision.scanner;

import com.reggarf.mods.orevision.config.EspCategory;
import com.reggarf.mods.orevision.config.ModSettings;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import com.reggarf.mods.orevision.config.TargetEntry;
import com.reggarf.mods.orevision.util.BlockClassifier;
import com.reggarf.mods.orevision.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

public final class BlockScanner {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "orevision-scanner");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        return t;
    });

    private static final AtomicBoolean SCANNING = new AtomicBoolean(false);

    private static volatile List<ScannedBlock> voxelResults = List.of();
    private static volatile List<ScannedBlock> storageResults = List.of();

    private static volatile int oreCount = 0;
    private static volatile int storageCount = 0;
    private static volatile int blockCount = 0;
    private static volatile int entityCount = 0;
    private static volatile int playerCount = 0;
    private static volatile double lastScanDurationMs = 0.0;
    private static volatile boolean truncated = false;

    private static volatile boolean rescanRequested = true;
    private static volatile long lastScanStartMs = 0L;
    private static volatile int lastConfigRevision = -1;
    private static volatile BlockPos lastPlayerPos = BlockPos.ZERO;
    private static volatile ClientLevel lastLevel = null;

    private BlockScanner() {
    }

    public static void requestImmediateRescan() {
        rescanRequested = true;
    }

    public static void clear() {
        voxelResults = List.of();
        storageResults = List.of();
        oreCount = 0;
        storageCount = 0;
        blockCount = 0;
        entityCount = 0;
        playerCount = 0;
        lastScanDurationMs = 0.0;
        truncated = false;
        lastLevel = null;
        rescanRequested = true;
    }

    public static void shutdown() {
        clear();
        rescanRequested = false;
        EXECUTOR.shutdownNow();
    }

    public static List<ScannedBlock> getVoxelResults() {
        return voxelResults;
    }

    public static List<ScannedBlock> getStorageResults() {
        return storageResults;
    }

    public static int getOreCount() {
        return oreCount;
    }

    public static int getStorageCount() {
        return storageCount;
    }

    public static int getBlockCount() {
        return blockCount;
    }

    public static int getEntityCount() {
        return entityCount;
    }

    public static int getPlayerCount() {
        return playerCount;
    }

    public static void setEntityCount(int count) {
        entityCount = count;
    }

    public static void setPlayerCount(int count) {
        playerCount = count;
    }

    public static double getLastScanDurationMs() {
        return lastScanDurationMs;
    }

    public static boolean isTruncated() {
        return truncated;
    }

    public static void tick(Minecraft mc) {
        if (OreVisionConfig.isKilled()) return;
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            if (lastLevel != null) {
                clear();
            }
            return;
        }
        if (level != lastLevel) {
            clear();
            lastLevel = level;
        }

        ModSettings s = OreVisionConfig.settings();
        if (!s.masterEnabled) {
            if (!voxelResults.isEmpty() || !storageResults.isEmpty()) {
                voxelResults = List.of();
                storageResults = List.of();
                oreCount = 0;
                storageCount = 0;
                blockCount = 0;
            }
            entityCount = 0;
            playerCount = 0;
            return;
        }

        long now = System.currentTimeMillis();
        BlockPos playerPos = mc.player.blockPosition();
        int rev = OreVisionConfig.revision();
        boolean movedFar = playerPos.distSqr(lastPlayerPos) >= 16.0;
        boolean configChanged = rev != lastConfigRevision;
        boolean timerDue = now - lastScanStartMs >= s.scanIntervalMs;

        if (!rescanRequested && !movedFar && !configChanged && !timerDue) {
            return;
        }

        rescanRequested = false;
        lastScanStartMs = now;
        lastConfigRevision = rev;
        lastPlayerPos = playerPos;

        // 1. Ultra-fast main-thread scan for Storage BlockEntities
        if (s.storageEnabled) {
            scanStorageBlockEntities(level, playerPos, s);
        } else {
            storageResults = List.of();
            storageCount = 0;
        }

        // 2. Async chunk-section voxel scan for Ores, Custom Blocks, and non-BE storage blocks
        if (!s.oresEnabled && !s.blocksEnabled && !s.storageEnabled) {
            voxelResults = List.of();
            oreCount = 0;
            blockCount = 0;
            return;
        }

        if (!SCANNING.compareAndSet(false, true)) {
            // Previous scan still finishing; request another pass next tick if config changed
            if (configChanged) {
                rescanRequested = true;
            }
            return;
        }

        Map<Block, TargetSpec> lookup = buildVoxelLookup(s);
        if (lookup.isEmpty()) {
            voxelResults = List.of();
            oreCount = 0;
            blockCount = 0;
            lastScanDurationMs = 0.0;
            truncated = false;
            SCANNING.set(false);
            return;
        }

        int radius = s.scanRadius;
        //? if >=26.1 {
        /*int minY = Math.max(level.getMinY(), s.minY);
        int maxY = Math.min(level.getMaxY(), s.maxY);
        *///?} else {
        int minY = Math.max(level.getMinBuildHeight(), s.minY);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, s.maxY);
        //?}
        int maxBlocks = s.maxRenderedBlocks;
        int minChunkX = (playerPos.getX() - radius) >> 4;
        int maxChunkX = (playerPos.getX() + radius) >> 4;
        int minChunkZ = (playerPos.getZ() - radius) >> 4;
        int maxChunkZ = (playerPos.getZ() + radius) >> 4;
        int minSec = level.getSectionIndex(minY);
        int maxSec = level.getSectionIndex(maxY);

        List<SectionSnapshot> snapshots = new ArrayList<>();
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int secIdx = Math.max(0, minSec); secIdx <= Math.min(sections.length - 1, maxSec); secIdx++) {
                    LevelChunkSection sec = sections[secIdx];
                    if (sec == null || sec.hasOnlyAir()) continue;
                    int baseY = level.getSectionYFromSectionIndex(secIdx) << 4;
                    snapshots.add(new SectionSnapshot(cx << 4, baseY, cz << 4, sec));
                }
            }
        }

        int px = playerPos.getX();
        int py = playerPos.getY();
        int pz = playerPos.getZ();

        EXECUTOR.execute(() -> {
            long startNs = System.nanoTime();
            try {
                runVoxelScan(snapshots, lookup, px, py, pz, radius, minY, maxY, maxBlocks);
            } catch (Throwable ignored) {
            } finally {
                lastScanDurationMs = (System.nanoTime() - startNs) / 1_000_000.0;
                SCANNING.set(false);
            }
        });
    }

    private static void scanStorageBlockEntities(ClientLevel level, BlockPos center, ModSettings s) {
        int radius = s.storageRadius;
        int rSq = radius * radius;
        //? if >=26.1 {
        /*int minY = Math.max(level.getMinY(), s.minY);
        int maxY = Math.min(level.getMaxY(), s.maxY);
        *///?} else {
        int minY = Math.max(level.getMinBuildHeight(), s.minY);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, s.maxY);
        //?}

        int minChunkX = (center.getX() - radius) >> 4;
        int maxChunkX = (center.getX() + radius) >> 4;
        int minChunkZ = (center.getZ() - radius) >> 4;
        int maxChunkZ = (center.getZ() + radius) >> 4;

        List<ScannedBlock> found = new ArrayList<>();
        boolean discoveredNew = false;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos pos = be.getBlockPos();
                    int y = pos.getY();
                    if (y < minY || y > maxY) continue;
                    double dx = pos.getX() - center.getX();
                    double dy = y - center.getY();
                    double dz = pos.getZ() - center.getZ();
                    if (dx * dx + dy * dy + dz * dz > rSq) continue;

                    Block block = be.getBlockState().getBlock();
                    if (!BlockClassifier.isStorageBlock(block, be)) continue;

                    ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                    if (id == null) continue;

                    boolean existed = OreVisionConfig.storage().containsKey(id);
                    TargetEntry entry = OreVisionConfig.storage().computeIfAbsent(id, k -> new TargetEntry(
                            BlockClassifier.isDefaultStorageEnabled(block),
                            ColorUtil.defaultBlockColor(k, block)
                    ));
                    if (!existed) {
                        discoveredNew = true;
                    }
                    if (!entry.enabled) continue;

                    found.add(new ScannedBlock(
                            pos.getX(), y, pos.getZ(),
                            block,
                            EspCategory.STORAGE,
                            entry.color,
                            entry.tracer || s.storageTracers,
                            entry.label || s.storageLabels,
                            entry.styleOverride
                    ));
                }
            }
        }

        if (discoveredNew) {
            OreVisionConfig.markDirty();
        }
        storageResults = found;
        storageCount = found.size();
    }

    private static Map<Block, TargetSpec> buildVoxelLookup(ModSettings s) {
        Map<Block, TargetSpec> map = new IdentityHashMap<>();

        if (s.oresEnabled) {
            OreVisionConfig.ores().forEach((id, entry) -> {
                if (!entry.enabled) return;
                if (!BuiltInRegistries.BLOCK.containsKey(id)) return;
                Block b = BuiltInRegistries.BLOCK.get(id);
                if (b == Blocks.AIR) return;
                map.put(b, new TargetSpec(EspCategory.ORES, entry.color, entry.tracer, entry.label, entry.styleOverride));
            });
        }

        if (s.blocksEnabled) {
            OreVisionConfig.blocks().forEach((id, entry) -> {
                if (!entry.enabled) return;
                if (!BuiltInRegistries.BLOCK.containsKey(id)) return;
                Block b = BuiltInRegistries.BLOCK.get(id);
                if (b == Blocks.AIR) return;
                // Custom Blocks tab entries take precedence over default Ore/Storage colors if explicitly added
                map.put(b, new TargetSpec(EspCategory.BLOCKS, entry.color, entry.tracer, entry.label, entry.styleOverride));
            });
        }

        if (s.storageEnabled) {
            OreVisionConfig.storage().forEach((id, entry) -> {
                if (!entry.enabled) return;
                if (!BuiltInRegistries.BLOCK.containsKey(id)) return;
                Block b = BuiltInRegistries.BLOCK.get(id);
                if (b == Blocks.AIR) return;
                // BlockEntity storage blocks are scanned much faster via chunk.getBlockEntities()
                if (b.defaultBlockState().hasBlockEntity()) return;
                map.putIfAbsent(b, new TargetSpec(
                        EspCategory.STORAGE,
                        entry.color,
                        entry.tracer || s.storageTracers,
                        entry.label || s.storageLabels,
                        entry.styleOverride
                ));
            });
        }

        return map;
    }

    private static void runVoxelScan(
            List<SectionSnapshot> snapshots,
            Map<Block, TargetSpec> lookup,
            int px, int py, int pz,
            int radius, int minY, int maxY,
            int maxBlocks
    ) {
        int rSq = radius * radius;
        int minX = px - radius;
        int maxX = px + radius;
        int minZ = pz - radius;
        int maxZ = pz + radius;
        int clampedMinY = Math.max(minY, py - radius);
        int clampedMaxY = Math.min(maxY, py + radius);

        Predicate<BlockState> palettePredicate = state -> lookup.containsKey(state.getBlock());
        List<ScannedBlock> found = new ArrayList<>(Math.min(512, maxBlocks));
        int ores = 0;
        int blocks = 0;
        boolean hitLimit = false;

        for (SectionSnapshot snap : snapshots) {
            try {
                if (!snap.section.maybeHas(palettePredicate)) continue;

                int xStart = Math.max(0, minX - snap.baseX);
                int xEnd = Math.min(15, maxX - snap.baseX);
                int yStart = Math.max(0, clampedMinY - snap.baseY);
                int yEnd = Math.min(15, clampedMaxY - snap.baseY);
                int zStart = Math.max(0, minZ - snap.baseZ);
                int zEnd = Math.min(15, maxZ - snap.baseZ);

                if (xStart > xEnd || yStart > yEnd || zStart > zEnd) continue;

                for (int y = yStart; y <= yEnd; y++) {
                    int wy = snap.baseY + y;
                    int dy = wy - py;
                    int dySq = dy * dy;
                    for (int z = zStart; z <= zEnd; z++) {
                        int wz = snap.baseZ + z;
                        int dz = wz - pz;
                        int dyzSq = dySq + dz * dz;
                        if (dyzSq > rSq) continue;
                        for (int x = xStart; x <= xEnd; x++) {
                            int wx = snap.baseX + x;
                            int dx = wx - px;
                            if (dyzSq + dx * dx > rSq) continue;

                            BlockState state = snap.section.getBlockState(x, y, z);
                            Block block = state.getBlock();
                            TargetSpec spec = lookup.get(block);
                            if (spec == null) continue;

                            found.add(new ScannedBlock(
                                    wx, wy, wz,
                                    block,
                                    spec.category,
                                    spec.color,
                                    spec.tracer,
                                    spec.label,
                                    spec.styleOverride
                            ));
                            if (spec.category == EspCategory.ORES) ores++;
                            else if (spec.category == EspCategory.BLOCKS) blocks++;
                        }
                    }
                }
            } catch (RuntimeException ignored) {
                // Palette may momentarily resize if a chunk packet updates concurrently; next cycle recovers cleanly.
            }
        }

        if (found.size() > maxBlocks) {
            hitLimit = true;
            found.sort(Comparator.comparingDouble(sb -> {
                double dx = sb.x - px;
                double dy = sb.y - py;
                double dz = sb.z - pz;
                return dx * dx + dy * dy + dz * dz;
            }));
            found = new ArrayList<>(found.subList(0, maxBlocks));
            ores = 0;
            blocks = 0;
            for (ScannedBlock sb : found) {
                if (sb.category == EspCategory.ORES) ores++;
                else if (sb.category == EspCategory.BLOCKS) blocks++;
            }
        }

        voxelResults = found;
        oreCount = ores;
        blockCount = blocks;
        truncated = hitLimit;
    }

    private record SectionSnapshot(int baseX, int baseY, int baseZ, LevelChunkSection section) {
    }

    private record TargetSpec(
            EspCategory category,
            int color,
            boolean tracer,
            boolean label,
            BoxRenderMode styleOverride
    ) {
    }
}
