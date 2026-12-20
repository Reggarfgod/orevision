package com.reggarf.mods.orevision.scanner;

import com.reggarf.mods.orevision.util.BlockClassifier;
import com.reggarf.mods.orevision.util.ClientCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tracks known item contents inside nearby storage containers.
 * <ul>
 *   <li>On singleplayer (integrated server), snapshots loaded storage block entities on the server thread.</li>
 *   <li>On multiplayer (and singleplayer for ender chests / immediate edits), caches containers the player opens.</li>
 * </ul>
 */
public final class StorageItemCache {

    private static final long SINGLEPLAYER_REFRESH_MS = 750L;
    private static final long OPEN_SCREEN_REFRESH_MS = 250L;

    /** BlockPos -> (Item ID -> total count in that single block entity or opened container). */
    private static final Map<BlockPos, Map<ResourceLocation, Integer>> CACHE = new ConcurrentHashMap<>();
    /** Tracks the sibling half of opened double chests so filtering matches both halves without double-counting totals. */
    private static final Map<BlockPos, BlockPos> DOUBLE_CHEST_PAIR = new ConcurrentHashMap<>();

    private static final AtomicBoolean SP_REFRESH_IN_FLIGHT = new AtomicBoolean(false);

    @Nullable
    private static ResourceKey<Level> lastDimension = null;
    @Nullable
    private static BlockPos lastLookedStoragePos = null;
    private static long lastLookedTimeMs = 0L;
    @Nullable
    private static BlockPos activeOpenPos = null;
    @Nullable
    private static BlockPos activeOpenSiblingPos = null;
    private static long lastOpenCaptureMs = 0L;
    private static long lastSingleplayerRefreshMs = 0L;

    private StorageItemCache() {
    }

    public static void clear() {
        CACHE.clear();
        DOUBLE_CHEST_PAIR.clear();
        lastDimension = null;
        lastLookedStoragePos = null;
        lastLookedTimeMs = 0L;
        activeOpenPos = null;
        activeOpenSiblingPos = null;
        lastOpenCaptureMs = 0L;
        lastSingleplayerRefreshMs = 0L;
        SP_REFRESH_IN_FLIGHT.set(false);
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            if (!CACHE.isEmpty()) clear();
            return;
        }

        ResourceKey<Level> dim = level.dimension();
        if (lastDimension != dim) {
            clear();
            lastDimension = dim;
        }

        long now = System.currentTimeMillis();
        Screen screen = ClientCompat.getScreen(mc);

        if (screen instanceof AbstractContainerScreen<?> containerScreen) {
            // Latch onto the storage block the player was looking at right before opening the container.
            if (activeOpenPos == null && lastLookedStoragePos != null && now - lastLookedTimeMs < 3000L) {
                activeOpenPos = lastLookedStoragePos;
                activeOpenSiblingPos = findConnectedChestHalf(level, activeOpenPos);
            }
            if (activeOpenPos != null && now - lastOpenCaptureMs >= OPEN_SCREEN_REFRESH_MS) {
                captureOpenContainer(containerScreen.getMenu(), activeOpenPos, activeOpenSiblingPos);
                lastOpenCaptureMs = now;
            }
        } else {
            activeOpenPos = null;
            activeOpenSiblingPos = null;
            lastOpenCaptureMs = 0L;
            if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
                BlockPos hitPos = bhr.getBlockPos();
                BlockState state = level.getBlockState(hitPos);
                BlockEntity be = level.getBlockEntity(hitPos);
                if (BlockClassifier.isStorageBlock(state.getBlock(), be)) {
                    lastLookedStoragePos = hitPos.immutable();
                    lastLookedTimeMs = now;
                }
            }
        }

        if (mc.hasSingleplayerServer() && now - lastSingleplayerRefreshMs >= SINGLEPLAYER_REFRESH_MS) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null && SP_REFRESH_IN_FLIGHT.compareAndSet(false, true)) {
                lastSingleplayerRefreshMs = now;
                refreshFromIntegratedServer(server, dim, level);
            }
        }
    }

    private static void captureOpenContainer(AbstractContainerMenu menu, BlockPos pos, @Nullable BlockPos siblingPos) {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory) continue;
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id == null) continue;
            counts.merge(id, stack.getCount(), Integer::sum);
        }

        Map<ResourceLocation, Integer> snapshot = counts.isEmpty() ? Map.of() : Collections.unmodifiableMap(counts);
        CACHE.put(pos, snapshot);
        if (siblingPos != null) {
            // Link the second half of a double chest so ESP filters match either half without double-counting totals.
            DOUBLE_CHEST_PAIR.put(pos, siblingPos);
            DOUBLE_CHEST_PAIR.put(siblingPos, pos);
        } else {
            DOUBLE_CHEST_PAIR.remove(pos);
        }
    }

    private static void refreshFromIntegratedServer(IntegratedServer server, ResourceKey<Level> dim, ClientLevel clientLevel) {
        List<ScannedBlock> storage = BlockScanner.getStorageResults();
        if (storage.isEmpty()) {
            SP_REFRESH_IN_FLIGHT.set(false);
            return;
        }
        List<BlockPos> positions = new ArrayList<>(storage.size());
        for (ScannedBlock sb : storage) {
            positions.add(sb.pos);
            BlockPos sibling = findConnectedChestHalf(clientLevel, sb.pos);
            if (sibling != null) {
                DOUBLE_CHEST_PAIR.put(sb.pos, sibling);
                DOUBLE_CHEST_PAIR.put(sibling, sb.pos);
            } else {
                DOUBLE_CHEST_PAIR.remove(sb.pos);
            }
        }

        server.execute(() -> {
            try {
                ServerLevel serverLevel = server.getLevel(dim);
                if (serverLevel == null) return;
                for (BlockPos pos : positions) {
                    BlockEntity be = serverLevel.getBlockEntity(pos);
                    if (!(be instanceof Container container)) {
                        CACHE.remove(pos);
                        continue;
                    }

                    Map<ResourceLocation, Integer> counts = new HashMap<>();
                    int size = container.getContainerSize();
                    for (int i = 0; i < size; i++) {
                        ItemStack stack = container.getItem(i);
                        if (stack.isEmpty()) continue;
                        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                        if (id == null) continue;
                        counts.merge(id, stack.getCount(), Integer::sum);
                    }
                    CACHE.put(pos, counts.isEmpty() ? Map.of() : Collections.unmodifiableMap(counts));
                }
            } finally {
                SP_REFRESH_IN_FLIGHT.set(false);
            }
        });
    }

    @Nullable
    private static BlockPos findConnectedChestHalf(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.hasProperty(ChestBlock.TYPE)) {
            ChestType type = state.getValue(ChestBlock.TYPE);
            if (type != ChestType.SINGLE) {
                Direction dir = ChestBlock.getConnectedDirection(state);
                return pos.relative(dir).immutable();
            }
        }
        return null;
    }

    @Nullable
    public static Map<ResourceLocation, Integer> getContents(BlockPos pos) {
        return CACHE.get(pos);
    }

    /**
     * Checks whether this storage block (or its paired double-chest half) contains any item in {@code filter}.
     * Returns {@code true} when {@code filter} is empty.
     */
    public static boolean matchesFilter(BlockPos pos, Set<ResourceLocation> filter) {
        if (filter == null || filter.isEmpty()) return true;
        if (mapMatches(CACHE.get(pos), filter)) return true;
        BlockPos sibling = DOUBLE_CHEST_PAIR.get(pos);
        return sibling != null && mapMatches(CACHE.get(sibling), filter);
    }

    private static boolean mapMatches(@Nullable Map<ResourceLocation, Integer> items, Set<ResourceLocation> filter) {
        if (items == null || items.isEmpty()) return false;
        for (ResourceLocation id : filter) {
            Integer c = items.get(id);
            if (c != null && c > 0) return true;
        }
        return false;
    }

    /**
     * Returns {@code true} when {@code pos} is the higher-coordinate half of a double chest whose sibling half
     * is also cached, allowing floating item lists to render once per double chest instead of overlapping.
     */
    public static boolean isDuplicateDoubleChestLabel(BlockPos pos) {
        BlockPos sibling = DOUBLE_CHEST_PAIR.get(pos);
        return sibling != null && CACHE.containsKey(sibling) && pos.asLong() > sibling.asLong();
    }

    /**
     * Returns one formatted line per stored item for vertical top-to-bottom floating labels.
     * When {@code filter} is non-empty, returns all matching filtered items (with combined double-chest counts).
     * Otherwise returns every unique item in the container (combined for double chests), sorted by count descending.
     */
    public static List<String> formatItemLines(BlockPos pos, @Nullable Set<ResourceLocation> filter) {
        Map<ResourceLocation, Integer> combined = combinedForDisplay(pos);
        if (combined.isEmpty()) return List.of();

        List<Map.Entry<ResourceLocation, Integer>> entries = new ArrayList<>();
        if (filter != null && !filter.isEmpty()) {
            for (ResourceLocation id : filter) {
                Integer c = combined.get(id);
                if (c != null && c > 0) {
                    entries.add(Map.entry(id, c));
                }
            }
        } else {
            entries.addAll(combined.entrySet());
        }
        if (entries.isEmpty()) return List.of();

        entries.sort(Comparator.<Map.Entry<ResourceLocation, Integer>>comparingInt(Map.Entry::getValue)
                .reversed()
                .thenComparing(e -> itemName(e.getKey()), String.CASE_INSENSITIVE_ORDER));

        List<String> lines = new ArrayList<>(entries.size());
        for (Map.Entry<ResourceLocation, Integer> e : entries) {
            lines.add(itemName(e.getKey()) + " x" + e.getValue());
        }
        return lines;
    }

    @Nullable
    public static String formatMatchSummary(BlockPos pos, Set<ResourceLocation> filter) {
        if (filter == null || filter.isEmpty()) return null;
        Map<ResourceLocation, Integer> combined = combinedForDisplay(pos);
        if (combined.isEmpty()) return null;

        List<Map.Entry<ResourceLocation, Integer>> matches = new ArrayList<>();
        for (ResourceLocation id : filter) {
            Integer c = combined.get(id);
            if (c != null && c > 0) {
                matches.add(Map.entry(id, c));
            }
        }
        if (matches.isEmpty()) return null;
        matches.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        StringBuilder sb = new StringBuilder();
        int shown = Math.min(2, matches.size());
        for (int i = 0; i < shown; i++) {
            if (i > 0) sb.append(", ");
            Map.Entry<ResourceLocation, Integer> e = matches.get(i);
            sb.append(itemName(e.getKey())).append(" x").append(e.getValue());
        }
        if (matches.size() > shown) {
            sb.append(" +").append(matches.size() - shown);
        }
        return sb.toString();
    }

    @Nullable
    public static String formatTopItemsSummary(BlockPos pos, int maxItems) {
        Map<ResourceLocation, Integer> items = CACHE.get(pos);
        if (items == null || items.isEmpty()) return null;

        List<Map.Entry<ResourceLocation, Integer>> sorted = new ArrayList<>(items.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        StringBuilder sb = new StringBuilder();
        int shown = Math.min(maxItems, sorted.size());
        for (int i = 0; i < shown; i++) {
            if (i > 0) sb.append(", ");
            Map.Entry<ResourceLocation, Integer> e = sorted.get(i);
            sb.append(itemName(e.getKey())).append(" x").append(e.getValue());
        }
        if (sorted.size() > shown) {
            sb.append(" +").append(sorted.size() - shown);
        }
        return sb.toString();
    }

    private static Map<ResourceLocation, Integer> combinedForDisplay(BlockPos pos) {
        Map<ResourceLocation, Integer> primary = CACHE.get(pos);
        BlockPos sibling = DOUBLE_CHEST_PAIR.get(pos);
        Map<ResourceLocation, Integer> secondary = sibling != null ? CACHE.get(sibling) : null;
        if (primary == null && secondary == null) return Map.of();
        if (secondary == null || secondary.isEmpty()) return primary != null ? primary : Map.of();
        if (primary == null || primary.isEmpty()) return secondary;

        Map<ResourceLocation, Integer> merged = new HashMap<>(primary);
        secondary.forEach((k, v) -> merged.merge(k, v, Integer::sum));
        return merged;
    }

    public static int getIndexedContainerCount(Collection<ScannedBlock> storageResults) {
        int count = 0;
        for (ScannedBlock sb : storageResults) {
            if (CACHE.containsKey(sb.pos)) {
                count++;
            }
        }
        return count;
    }

    public static List<AggregatedItem> aggregateInRange(Collection<ScannedBlock> storageResults) {
        Map<ResourceLocation, Integer> totals = new HashMap<>();
        Map<ResourceLocation, Integer> containers = new HashMap<>();
        Set<BlockPos> seenPositions = new HashSet<>();

        // Include every scanned storage container currently in range (plus any extra cached positions nearby).
        for (ScannedBlock sb : storageResults) {
            if (!seenPositions.add(sb.pos)) continue;
            Map<ResourceLocation, Integer> items = CACHE.get(sb.pos);
            if (items == null || items.isEmpty()) continue;
            for (Map.Entry<ResourceLocation, Integer> e : items.entrySet()) {
                totals.merge(e.getKey(), e.getValue(), Integer::sum);
                containers.merge(e.getKey(), 1, Integer::sum);
            }
        }

        // Also include cached multiplayer containers even if a block type was temporarily toggled off in Storage ESP.
        for (Map.Entry<BlockPos, Map<ResourceLocation, Integer>> entry : CACHE.entrySet()) {
            if (!seenPositions.add(entry.getKey())) continue;
            Map<ResourceLocation, Integer> items = entry.getValue();
            if (items == null || items.isEmpty()) continue;
            for (Map.Entry<ResourceLocation, Integer> e : items.entrySet()) {
                totals.merge(e.getKey(), e.getValue(), Integer::sum);
                containers.merge(e.getKey(), 1, Integer::sum);
            }
        }

        List<AggregatedItem> list = new ArrayList<>(totals.size());
        for (Map.Entry<ResourceLocation, Integer> e : totals.entrySet()) {
            ResourceLocation id = e.getKey();
            if (!BuiltInRegistries.ITEM.containsKey(id)) continue;
            Item item = BuiltInRegistries.ITEM.get(id);
            ItemStack icon = new ItemStack(item);
            String name = icon.getHoverName().getString();
            list.add(new AggregatedItem(id, item, icon, name, e.getValue(), containers.getOrDefault(id, 1)));
        }
        return list;
    }

    private static String itemName(ResourceLocation id) {
        if (BuiltInRegistries.ITEM.containsKey(id)) {
            return new ItemStack(BuiltInRegistries.ITEM.get(id)).getHoverName().getString();
        }
        return id.getPath();
    }

    public record AggregatedItem(
            ResourceLocation id,
            Item item,
            ItemStack icon,
            String displayName,
            int totalCount,
            int containerCount
    ) {
    }
}
