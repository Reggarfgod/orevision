package com.reggarf.mods.orevision.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.reggarf.mods.orevision.config.*;
import com.reggarf.mods.orevision.keybinds.Keybinds;
import com.reggarf.mods.orevision.scanner.BlockScanner;
import com.reggarf.mods.orevision.scanner.BoxRenderMode;
import com.reggarf.mods.orevision.scanner.StorageItemCache;
import com.reggarf.mods.orevision.util.BlockClassifier;
import com.reggarf.mods.orevision.util.ClientCompat;
import com.reggarf.mods.orevision.util.ColorUtil;
import com.reggarf.mods.orevision.util.EntityClassifier;
import com.reggarf.mods.orevision.util.QuickAddHelper;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
//? if >=26.1 {
/*import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?} else {
import net.minecraft.client.gui.components.PlayerFaceRenderer;
//?}

import java.util.*;

public class OreVisionScreen extends Screen {

    public enum Tab {
        ORES("Ores", UiTheme.ACCENT, EspCategory.ORES, "Ore blocks (includes modded ores)"),
        STORAGE("Storage", UiTheme.ACCENT, EspCategory.STORAGE, "Chests, barrels, shulkers, spawners & containers"),
        BLOCKS("Blocks", UiTheme.ACCENT, EspCategory.BLOCKS, "Browse & track any block in the game"),
        ENTITIES("Entities", UiTheme.ACCENT, EspCategory.ENTITIES, "Mobs, dropped items, vehicles & modded entities"),
        PLAYERS("Players", UiTheme.ACCENT, EspCategory.PLAYERS, "Player ESP, health, friends, tracers & armor"),
        SETTINGS("Settings", UiTheme.ACCENT, null, "Brightness, rendering, scanning, profiles & controls");

        final String label;
        final int accent;
        final EspCategory category;
        final String description;

        Tab(String label, int accent, EspCategory category, String description) {
            this.label = label;
            this.accent = accent;
            this.category = category;
            this.description = description;
        }
    }

    private enum FilterMode {
        ALL("All"), ON("On"), OFF("Off"), CONTENTS("Contents"),
        CHESTS("Chests"), SHULKERS("Shulkers"), DUNGEON("Dungeon"),
        TRACKED("Tracked"), ALL_BLOCKS("All Blocks"), VANILLA("Vanilla"), MODDED("Modded"),
        HOSTILE("Hostile"), PASSIVE("Passive"), ITEMS("Items"), VEHICLES("Vehicles"), MISC("Misc");

        final String label;

        FilterMode(String label) {
            this.label = label;
        }
    }

    private enum SliderId {
        BRIGHTNESS,
        SCAN_RADIUS, STORAGE_RADIUS, ENTITY_RANGE, SPECTATOR_RANGE,
        MIN_Y, MAX_Y, MAX_BLOCKS, SCAN_INTERVAL,
        LINE_WIDTH, FILL_OPACITY, OUTLINE_OPACITY, LABEL_SCALE
    }

    private static final int ROW_HEIGHT = 24;
    private static final int ROW_GAP = 2;
    private static final int ROW_STEP = ROW_HEIGHT + ROW_GAP;
    private static final int HEADER_H = 28;
    private static final int FOOTER_H = 30;

    private static Tab lastTab = Tab.ORES;

    private final Screen parent;
    private Tab activeTab = lastTab;
    private FilterMode activeFilter = FilterMode.ALL;

    private EditBox searchBox;
    private String lastSearch = "";

    private final List<BlockRow> blockRows = new ArrayList<>();
    private final List<StorageItemCache.AggregatedItem> storageItemRows = new ArrayList<>();
    private final List<EntityRow> entityRows = new ArrayList<>();
    private final List<PlayerRow> playerRows = new ArrayList<>();
    private final List<SettingItem> settingItems = new ArrayList<>();

    private double scrollOffset = 0.0;
    private int contentTotalHeight = 0;
    private boolean draggingScrollbar = false;
    private double scrollbarGrabOffset = 0.0;
    private SliderId draggingSlider = null;
    private int dragSliderX = 0;
    private int dragSliderW = 80;

    // Live floating inspector info (Sodium-inspired contextual card on right side)
    private InspectorInfo hoveredInspector = null;

    // Computed layout coordinates
    private int marginX;
    private int mainX, mainW;
    private boolean showInspector;
    private int inspX, inspW;
    private int topBarBottom;
    private int catY;
    private int listTop, listBottom, listLeft, listRight;
    private int searchX, searchY, searchW;
    private int footerY;

    // Header hitboxes computed cleanly in one place
    private final int[] tabX = new int[Tab.values().length];
    private final int[] tabW = new int[Tab.values().length];
    private int closeX, closeW;
    private int masterX, masterW;
    private int brightX, brightW;
    private int killX, killW;

    public OreVisionScreen(Screen parent) {
        super(Component.literal("OreVision"));
        this.parent = parent;
        this.activeFilter = defaultFilterFor(activeTab);
    }

    private static FilterMode defaultFilterFor(Tab tab) {
        return tab == Tab.BLOCKS ? FilterMode.TRACKED : FilterMode.ALL;
    }

    @Override
    protected void init() {
        OreVisionConfig.ensureDefaultsPopulated();
        computeLayout();

        searchBox = new EditBox(font, searchX + 5, searchY + 4, Math.max(60, searchW - 10), 12, Component.literal("Search"));
        searchBox.setBordered(false);
        searchBox.setHint(Component.literal("Search name or mod:id..."));
        searchBox.setMaxLength(80);
        searchBox.setValue(lastSearch);
        searchBox.setTextColor(UiTheme.TEXT_PRIMARY);
        searchBox.setTextColorUneditable(UiTheme.TEXT_MUTED);
        searchBox.setResponder(text -> {
            lastSearch = text;
            scrollOffset = 0.0;
            rebuildRows();
        });
        addRenderableWidget(searchBox);
        updateSearchVisibility();
        rebuildRows();
    }

    private void computeLayout() {
        marginX = width >= 640 ? 22 : 10;
        topBarBottom = HEADER_H;
        footerY = height - FOOTER_H;

        showInspector = width >= 520;
        if (showInspector) {
            inspW = Mth.clamp(width / 4, 152, 206);
            int maxMainW = width - marginX * 2 - inspW - 12;
            mainW = Math.min(540, Math.max(260, maxMainW));
            int totalW = mainW + 12 + inspW;
            mainX = (width - totalW) / 2;
            inspX = mainX + mainW + 12;
        } else {
            mainW = Math.min(540, Math.max(280, width - marginX * 2));
            mainX = (width - mainW) / 2;
            inspX = 0;
            inspW = 0;
        }

        catY = topBarBottom + 8;
        listLeft = mainX;
        listRight = mainX + mainW - 8;

        if (isSearchTab()) {
            searchX = mainX;
            searchY = catY + 21;
            int bulkSpace = 148;
            searchW = Math.max(80, mainW - bulkSpace - 20);
            listTop = catY + 62;
        } else {
            searchX = mainX;
            searchY = catY + 21;
            searchW = 100;
            listTop = catY + 22;
        }
        listBottom = footerY - 8;

        // Compute top bar tab & right-side action pill positions
        boolean compactTop = width < 500;
        closeW = 18;
        closeX = width - marginX - closeW;
        masterW = compactTop ? 46 : 64;
        masterX = closeX - masterW - 4;
        brightW = compactTop ? 44 : 60;
        brightX = masterX - brightW - 4;
        killW = compactTop ? 30 : 36;
        killX = brightX - killW - 4;

        int tx = marginX;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            boolean showDot = !compactTop && t.category != null;
            int w = font.width(t.label) + (showDot ? 19 : 12);
            tabX[i] = tx;
            tabW[i] = w;
            tx += w + (compactTop ? 1 : 2);
        }
    }

    private boolean isSearchTab() {
        return activeTab == Tab.ORES || activeTab == Tab.STORAGE || activeTab == Tab.BLOCKS || activeTab == Tab.ENTITIES;
    }

    private boolean isStorageContentsMode() {
        return activeTab == Tab.STORAGE && activeFilter == FilterMode.CONTENTS;
    }

    private void updateSearchVisibility() {
        if (searchBox != null) {
            boolean show = isSearchTab();
            searchBox.visible = show;
            searchBox.active = show;
            searchBox.setX(searchX + 5);
            searchBox.setY(searchY + 4);
            searchBox.setWidth(Math.max(60, searchW - 10));
            if (!show) searchBox.setFocused(false);
        }
    }

    private void switchTab(Tab tab) {
        if (activeTab == tab) return;
        activeTab = tab;
        lastTab = tab;
        activeFilter = defaultFilterFor(tab);
        scrollOffset = 0.0;
        lastSearch = "";
        if (searchBox != null) {
            searchBox.setValue("");
        }
        computeLayout();
        updateSearchVisibility();
        rebuildRows();
    }

    private FilterMode[] filtersFor(Tab tab) {
        return switch (tab) {
            case ORES -> new FilterMode[]{FilterMode.ALL, FilterMode.ON, FilterMode.OFF};
            case STORAGE -> new FilterMode[]{FilterMode.ALL, FilterMode.ON, FilterMode.OFF, FilterMode.CONTENTS, FilterMode.CHESTS, FilterMode.SHULKERS, FilterMode.DUNGEON};
            case BLOCKS -> new FilterMode[]{FilterMode.TRACKED, FilterMode.ALL_BLOCKS, FilterMode.VANILLA, FilterMode.MODDED};
            case ENTITIES -> new FilterMode[]{FilterMode.ALL, FilterMode.TRACKED, FilterMode.HOSTILE, FilterMode.PASSIVE, FilterMode.ITEMS, FilterMode.VEHICLES, FilterMode.MISC};
            default -> new FilterMode[0];
        };
    }

    private void rebuildRows() {
        blockRows.clear();
        storageItemRows.clear();
        entityRows.clear();
        playerRows.clear();
        settingItems.clear();

        String filter = (searchBox == null ? "" : searchBox.getValue()).toLowerCase(Locale.ROOT).trim();

        switch (activeTab) {
            case ORES -> buildBlockRows(EspCategory.ORES, filter);
            case STORAGE -> {
                if (activeFilter == FilterMode.CONTENTS) {
                    buildStorageItemRows(filter);
                } else {
                    buildBlockRows(EspCategory.STORAGE, filter);
                }
            }
            case BLOCKS -> buildAllBlocksRows(filter);
            case ENTITIES -> buildEntityRows(filter);
            case PLAYERS -> buildPlayerRows();
            case SETTINGS -> buildSettingsItems();
        }

        updateTotalHeight();
        clampScroll();
    }

    private void buildBlockRows(EspCategory category, String filter) {
        Map<ResourceLocation, TargetEntry> map = OreVisionConfig.mapFor(category);
        for (Map.Entry<ResourceLocation, TargetEntry> e : map.entrySet()) {
            ResourceLocation id = e.getKey();
            TargetEntry entry = e.getValue();
            if (!BuiltInRegistries.BLOCK.containsKey(id)) continue;
            Block block = BuiltInRegistries.BLOCK.get(id);
            if (block == Blocks.AIR) continue;

            String name = block.getName().getString();
            String idStr = id.toString();
            if (!filter.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(filter) && !idStr.toLowerCase(Locale.ROOT).contains(filter)) {
                continue;
            }
            if (activeFilter == FilterMode.ON && !entry.enabled) continue;
            if (activeFilter == FilterMode.OFF && entry.enabled) continue;
            if (category == EspCategory.STORAGE) {
                String sub = BlockClassifier.storageSubtype(block);
                if (activeFilter == FilterMode.CHESTS && !sub.equals("Chest") && !sub.equals("Trapped") && !sub.equals("Ender") && !sub.equals("Barrel")) continue;
                if (activeFilter == FilterMode.SHULKERS && !sub.equals("Shulker")) continue;
                if (activeFilter == FilterMode.DUNGEON && !sub.equals("Dungeon")) continue;
            }

            String badge = category == EspCategory.STORAGE ? BlockClassifier.storageSubtype(block)
                    : (id.getNamespace().equals("minecraft") ? null : id.getNamespace());
            blockRows.add(new BlockRow(id, block, new ItemStack(block), name, badge, category, true));
        }

        blockRows.sort(Comparator
                .comparing((BlockRow r) -> {
                    TargetEntry te = OreVisionConfig.mapFor(category).get(r.id);
                    return te != null && te.enabled ? 0 : 1;
                })
                .thenComparing(r -> r.displayName, String.CASE_INSENSITIVE_ORDER));
    }

    private void buildStorageItemRows(String filter) {
        for (StorageItemCache.AggregatedItem item : StorageItemCache.aggregateInRange(BlockScanner.getStorageResults())) {
            String idStr = item.id().toString();
            if (!filter.isEmpty()
                    && !item.displayName().toLowerCase(Locale.ROOT).contains(filter)
                    && !idStr.toLowerCase(Locale.ROOT).contains(filter)) {
                continue;
            }
            storageItemRows.add(item);
        }

        storageItemRows.sort(Comparator
                .comparing((StorageItemCache.AggregatedItem it) -> OreVisionConfig.isStorageItemFiltered(it.id()) ? 0 : 1)
                .thenComparing(Comparator.comparingInt(StorageItemCache.AggregatedItem::totalCount).reversed())
                .thenComparing(StorageItemCache.AggregatedItem::displayName, String.CASE_INSENSITIVE_ORDER));
    }

    private void buildAllBlocksRows(String filter) {
        Map<ResourceLocation, TargetEntry> tracked = OreVisionConfig.blocks();
        if (activeFilter == FilterMode.TRACKED) {
            for (ResourceLocation id : tracked.keySet()) {
                if (!BuiltInRegistries.BLOCK.containsKey(id)) continue;
                Block block = BuiltInRegistries.BLOCK.get(id);
                if (block == Blocks.AIR) continue;
                String name = block.getName().getString();
                if (!filter.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(filter) && !id.toString().toLowerCase(Locale.ROOT).contains(filter)) continue;
                blockRows.add(new BlockRow(id, block, new ItemStack(block), name, "Tracked", EspCategory.BLOCKS, true));
            }
        } else {
            for (Block block : BuiltInRegistries.BLOCK) {
                if (block == Blocks.AIR) continue;
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                if (id == null) continue;
                if (activeFilter == FilterMode.VANILLA && !id.getNamespace().equals("minecraft")) continue;
                if (activeFilter == FilterMode.MODDED && id.getNamespace().equals("minecraft")) continue;

                String name = block.getName().getString();
                if (!filter.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(filter) && !id.toString().toLowerCase(Locale.ROOT).contains(filter)) continue;
                boolean isTracked = tracked.containsKey(id);
                String badge = isTracked ? "Tracked" : (id.getNamespace().equals("minecraft") ? null : id.getNamespace());
                blockRows.add(new BlockRow(id, block, new ItemStack(block), name, badge, EspCategory.BLOCKS, isTracked));
            }
        }

        blockRows.sort(Comparator
                .comparing((BlockRow r) -> r.tracked ? 0 : 1)
                .thenComparing(r -> {
                    if (!r.tracked) return 2;
                    TargetEntry te = OreVisionConfig.blocks().get(r.id);
                    return te != null && te.enabled ? 0 : 1;
                })
                .thenComparing(r -> r.displayName, String.CASE_INSENSITIVE_ORDER));
    }

    private void buildEntityRows(String filter) {
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (ClientCompat.isPlayerEntity(type)) continue;
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (id == null) continue;

            TargetEntry entry = OreVisionConfig.getEntity(id);
            EntityClassifier.Group group = EntityClassifier.classify(type);

            if (activeFilter == FilterMode.TRACKED && !entry.enabled) continue;
            if (activeFilter == FilterMode.HOSTILE && group != EntityClassifier.Group.HOSTILE) continue;
            if (activeFilter == FilterMode.PASSIVE && group != EntityClassifier.Group.PASSIVE) continue;
            if (activeFilter == FilterMode.ITEMS && group != EntityClassifier.Group.ITEM) continue;
            if (activeFilter == FilterMode.VEHICLES && group != EntityClassifier.Group.VEHICLE) continue;
            if (activeFilter == FilterMode.MISC && group != EntityClassifier.Group.MISC) continue;

            String name = type.getDescription().getString();
            if (!filter.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(filter) && !id.toString().toLowerCase(Locale.ROOT).contains(filter)) continue;

            //? if >=26.1 {
            /*ItemStack icon = SpawnEggItem.byId(type).map(h -> new ItemStack(h.value())).orElse(ItemStack.EMPTY);
            *///?} else {
            SpawnEggItem egg = SpawnEggItem.byId(type);
            ItemStack icon = egg != null ? new ItemStack(egg) : ItemStack.EMPTY;
            //?}
            entityRows.add(new EntityRow(id, type, icon, name, group));
        }

        entityRows.sort(Comparator
                .comparing((EntityRow r) -> OreVisionConfig.getEntity(r.id).enabled ? 0 : 1)
                .thenComparing(r -> r.group.ordinal())
                .thenComparing(r -> r.displayName, String.CASE_INSENSITIVE_ORDER));
    }

    private void buildPlayerRows() {
        Set<String> seen = new HashSet<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (AbstractClientPlayer p : mc.level.players()) {
                String name = p.getGameProfile().getName();
                seen.add(name.toLowerCase(Locale.ROOT));
                double dist = mc.player == null ? 0.0 : p.distanceTo(mc.player);
                playerRows.add(new PlayerRow(name, p, true, dist, p.getHealth(), p.getMaxHealth()));
            }
        }
        playerRows.sort(Comparator.comparing(r -> r.username, String.CASE_INSENSITIVE_ORDER));

        List<PlayerRow> offline = new ArrayList<>();
        for (String savedKey : OreVisionConfig.players().keySet()) {
            if (seen.contains(savedKey)) continue;
            offline.add(new PlayerRow(savedKey, null, false, 0, 0, 0));
        }
        offline.sort(Comparator.comparing(r -> r.username, String.CASE_INSENSITIVE_ORDER));
        playerRows.addAll(offline);
    }

    private void buildSettingsItems() {
        settingItems.add(SettingItem.header("Brightness"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_BRIGHTNESS, "Fullbright / Brightness",
                "Boosts the client lightmap across all dimensions (vanilla & Sodium safe).", "Low"));
        settingItems.add(SettingItem.slider("Brightness Level", SliderId.BRIGHTNESS,
                "0% keeps vanilla lighting; 100% makes caves fully lit. Dragging above 0% enables it.", "Low"));

        settingItems.add(SettingItem.header("Rendering"));
        settingItems.add(SettingItem.cycle(SettingKind.RENDER_MODE, "Box Style",
                "Shape used for highlights: Outline, Filled, Both, or sleek Corner brackets.", "Low"));
        settingItems.add(SettingItem.cycle(SettingKind.DEPTH_MODE, "Depth Mode",
                "X-Ray draws straight through solid walls; Depth hides occluded targets.", "Low"));
        settingItems.add(SettingItem.slider("Line Width", SliderId.LINE_WIDTH,
                "Screen-space thickness of outlines, corners, and tracer lines.", "Low"));
        settingItems.add(SettingItem.slider("Fill Opacity", SliderId.FILL_OPACITY,
                "Transparency of translucent box faces when style is Filled or Both.", "Low"));
        settingItems.add(SettingItem.slider("Outline Opacity", SliderId.OUTLINE_OPACITY,
                "Transparency of box edges, corners, and tracer lines.", "Low"));

        settingItems.add(SettingItem.header("Scanning"));
        settingItems.add(SettingItem.slider("Block / Ore Radius", SliderId.SCAN_RADIUS,
                "Async chunk-section scan distance in blocks around the player.", "High"));
        settingItems.add(SettingItem.slider("Storage Radius", SliderId.STORAGE_RADIUS,
                "Scan range for chests, shulkers, barrels, spawners & container block entities.", "Medium"));
        settingItems.add(SettingItem.slider("Entity / Player Range", SliderId.ENTITY_RANGE,
                "Maximum distance for entity and player ESP boxes, tracers & labels.", "Medium"));
        settingItems.add(SettingItem.slider("Min Y Level", SliderId.MIN_Y,
                "Lowest block height included in ore, storage, and custom block scans.", "Low"));
        settingItems.add(SettingItem.slider("Max Y Level", SliderId.MAX_Y,
                "Highest block height included in ore, storage, and custom block scans.", "Low"));
        settingItems.add(SettingItem.slider("Max Rendered Blocks", SliderId.MAX_BLOCKS,
                "Safety cap (sorted closest-first) so common blocks like stone never freeze rendering.", "High"));
        settingItems.add(SettingItem.slider("Scan Interval", SliderId.SCAN_INTERVAL,
                "Delay between background rescans. Higher values reduce CPU usage.", "Medium"));

        settingItems.add(SettingItem.header("Tracers & Labels"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_BLOCK_TRACERS, "Custom Block Tracers",
                "Draw tracer lines to tracked custom blocks (and non-ore entries).", "Medium"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_STORAGE_TRACERS, "Storage Tracers",
                "Draw tracer lines to all enabled storage containers.", "Medium"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_ENTITY_TRACERS, "Entity Tracers",
                "Draw tracer lines to all enabled entities within range.", "Medium"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_PLAYER_TRACERS, "Player Tracers",
                "Draw tracer lines to visible/tracked players.", "Low"));
        settingItems.add(SettingItem.cycle(SettingKind.TRACER_ORIGIN, "Tracer Origin",
                "Where tracer lines start: Crosshair center or Bottom of view.", "Low"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_LABELS, "Show World Labels",
                "Master toggle for floating name & distance tags in the world.", "Low"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_DISTANCE, "Show Distance",
                "Appends distance in meters (e.g. 24m) to floating labels.", "Low"));
        settingItems.add(SettingItem.slider("Label Scale", SliderId.LABEL_SCALE,
                "Size multiplier for floating world labels.", "Low"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_STORAGE_LABELS, "Storage Labels",
                "Show floating block name tags above storage containers.", "Medium"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_ENTITY_LABELS, "Entity Labels",
                "Show floating name & dropped-item tags above enabled entities.", "Low"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_ENTITY_HEALTH, "Entity Health Tag",
                "Adds current/max HP under living entity labels.", "Low"));

        settingItems.add(SettingItem.header("Spectator Alert"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_SPECTATOR_WARNING, "Spectator Nearby Warning",
                "Shows a warning banner when another player in Spectator mode is within alert range.", "Low"));
        settingItems.add(SettingItem.slider("Spectator Alert Range", SliderId.SPECTATOR_RANGE,
                "Distance in blocks to check for nearby Spectator players (requires server-visible gamemode).", "Low"));

        settingItems.add(SettingItem.header("HUD & Profiles"));
        settingItems.add(SettingItem.toggle(SettingKind.TOGGLE_HUD, "Corner Status HUD",
                "Displays a compact top-left overlay when X-Ray or Brightness is active.", "Low"));
        settingItems.add(SettingItem.cycle(SettingKind.HUD_STYLE, "HUD Style",
                "Layout of the top-left overlay: Card (vertical), Chips (horizontal pills), or Minimal (text only).", "Low"));
        settingItems.add(new SettingItem(SettingKind.PROFILES, "Quick Profiles", null,
                "One-click preset layouts for Default, Mining, Storage, or PvP.", "Low"));
        settingItems.add(new SettingItem(SettingKind.CONFIG_ACTIONS, "Config Files", null,
                "Open config/orevision/ in Explorer or reset all global settings.", "Low"));
        settingItems.add(new SettingItem(SettingKind.KILL_MOD, "Kill Mod & Delete Config", null,
                "Stops OreVision for this session and deletes config/orevision/.", "Low"));

        settingItems.add(SettingItem.header("Keybinds"));
        settingItems.add(new SettingItem(SettingKind.KEYBIND_INFO, "", null,
                "Hold [" + keyName(Keybinds.ZOOM, "C") + "] to zoom and scroll up/down for farther/closer. Rebind keys in Options > Controls.", "Low"));
    }

    private void updateTotalHeight() {
        contentTotalHeight = switch (activeTab) {
            case ORES, BLOCKS -> Math.max(ROW_STEP, blockRows.size() * ROW_STEP);
            case STORAGE -> Math.max(ROW_STEP, (isStorageContentsMode() ? storageItemRows.size() : blockRows.size()) * ROW_STEP);
            case ENTITIES -> Math.max(ROW_STEP, entityRows.size() * ROW_STEP);
            case PLAYERS -> 112 + Math.max(ROW_STEP, playerRows.size() * ROW_STEP) + 8;
            case SETTINGS -> {
                int total = 0;
                for (SettingItem item : settingItems) {
                    total += item.kind == SettingKind.HEADER ? 20 : ROW_STEP;
                }
                yield Math.max(ROW_STEP, total + 8);
            }
        };
    }

    private void clampScroll() {
        int viewH = Math.max(1, listBottom - listTop);
        int maxScroll = Math.max(0, contentTotalHeight - viewH);
        scrollOffset = Mth.clamp(scrollOffset, 0.0, maxScroll);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    //? if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        // Skip vanilla blur so the UI stays crisp and the live world remains readable behind it.
    }

    @Override
    public void extractRenderState(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        renderScreenContent(gfx, mouseX, mouseY, partialTick);
        super.extractRenderState(gfx, mouseX, mouseY, partialTick);
    }
    *///?} else {
    @Override
    public void renderBackground(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        // Skip vanilla 1.21 blur so the UI stays crisp and the live world remains readable behind it.
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        renderScreenContent(gfx, mouseX, mouseY, partialTick);
        super.render(gfx, mouseX, mouseY, partialTick);
    }
    //?}

    private void renderScreenContent(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        hoveredInspector = null;

        if (minecraft != null && minecraft.level == null) {
            //? if >=26.1 {
            /*extractPanorama(gfx, partialTick);
            *///?} else {
            renderPanorama(gfx, partialTick);
            //?}
        }
        // Airy Sodium-style translucent dark gradient over the live world
        gfx.fillGradient(0, 0, width, height, UiTheme.BACKDROP_TOP, UiTheme.BACKDROP_BOTTOM);

        renderTopBar(gfx, mouseX, mouseY);
        renderContextStrip(gfx, mouseX, mouseY);

        // Scissor-clipped main floating row stack
        gfx.enableScissor(mainX, listTop, mainX + mainW, listBottom);
        switch (activeTab) {
            case ORES, BLOCKS -> renderBlockRows(gfx, mouseX, mouseY);
            case STORAGE -> {
                if (isStorageContentsMode()) {
                    renderStorageItemRows(gfx, mouseX, mouseY);
                } else {
                    renderBlockRows(gfx, mouseX, mouseY);
                }
            }
            case ENTITIES -> renderEntityRows(gfx, mouseX, mouseY);
            case PLAYERS -> renderPlayersTab(gfx, mouseX, mouseY);
            case SETTINGS -> renderSettingsTab(gfx, mouseX, mouseY);
        }
        gfx.disableScissor();

        renderScrollbar(gfx, mouseX, mouseY);
        if (showInspector) {
            renderInspector(gfx);
        }
        renderFooter(gfx, mouseX, mouseY);
    }

    private void renderTopBar(GuiGraphics gfx, int mouseX, int mouseY) {
        gfx.fill(0, 0, width, HEADER_H, UiTheme.BAR_BG);
        gfx.fill(0, HEADER_H - 1, width, HEADER_H, UiTheme.DIVIDER);

        ModSettings s = OreVisionConfig.settings();
        boolean compact = width < 500;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab tab = tabs[i];
            boolean selected = tab == activeTab;
            boolean hover = UiTheme.inside(mouseX, mouseY, tabX[i], 0, tabW[i], HEADER_H);
            boolean dotOn = tab.category != null && s.isCategoryEnabled(tab.category);
            UiTheme.drawUnderlineTab(gfx, font, tabX[i], 0, tabW[i], HEADER_H, tab.label,
                    selected, hover, tab.accent, !compact && tab.category != null, dotOn);
        }

        // Right-side floating header controls
        boolean killHover = UiTheme.inside(mouseX, mouseY, killX, 6, killW, 16);
        UiTheme.drawPill(gfx, font, killX, 6, killW, 16, compact ? "Kill" : "KILL", false, killHover, UiTheme.DANGER);
        if (killHover) {
            hoveredInspector = InspectorInfo.simple("Kill Mod & Delete Config",
                    "Stops OreVision for this session and deletes config/orevision/.",
                    UiTheme.DANGER, "Click for instant shutdown");
        }

        boolean brightHover = UiTheme.inside(mouseX, mouseY, brightX, 6, brightW, 16);
        String brightLabel = compact
                ? (s.brightnessEnabled ? "B: ON" : "B: OFF")
                : (s.brightnessEnabled ? "Bright ON" : "Bright");
        UiTheme.drawPill(gfx, font, brightX, 6, brightW, 16, brightLabel, s.brightnessEnabled, brightHover, UiTheme.ACCENT);
        if (brightHover) {
            hoveredInspector = InspectorInfo.simple("Brightness / Fullbright",
                    "Current level: " + Math.round(s.brightnessLevel * 100) + "% (" + (s.brightnessEnabled ? "Enabled" : "Disabled") + ")",
                    UiTheme.ACCENT, "Click to toggle · Slider in Settings");
        }

        boolean masterHover = UiTheme.inside(mouseX, mouseY, masterX, 6, masterW, 16);
        String masterLabel = compact
                ? (s.masterEnabled ? "X: ON" : "X: OFF")
                : (s.masterEnabled ? "X-Ray ON" : "X-Ray");
        UiTheme.drawPill(gfx, font, masterX, 6, masterW, 16, masterLabel, s.masterEnabled, masterHover,
                s.masterEnabled ? UiTheme.ACCENT : UiTheme.DANGER);
        if (masterHover) {
            hoveredInspector = InspectorInfo.simple("Master X-Ray Toggle",
                    s.masterEnabled ? "All enabled modules are actively scanning & rendering." : "OreVision rendering is paused.",
                    s.masterEnabled ? UiTheme.ACCENT : UiTheme.DANGER, "Shortcut: [" + keyName(Keybinds.TOGGLE, "O") + "]");
        }

        boolean closeHover = UiTheme.inside(mouseX, mouseY, closeX, 6, closeW, 16);
        UiTheme.drawButton(gfx, font, closeX, 6, closeW, 16, "x", closeHover, false, UiTheme.TEXT_SECONDARY);
    }

    private void renderContextStrip(GuiGraphics gfx, int mouseX, int mouseY) {
        ModSettings s = OreVisionConfig.settings();

        // Thin category title + master category square checkbox right above the rows
        gfx.drawString(font, activeTab.label, mainX + 2, catY + 3, activeTab.accent, true);
        int descX = mainX + 10 + font.width(activeTab.label);
        if (mainW >= 320) {
            int filterCount = activeTab == Tab.STORAGE ? OreVisionConfig.storageItemFilter().size() : 0;
            String desc = filterCount > 0
                    ? "Item filter active (" + filterCount + ") — showing matching containers only"
                    : activeTab.description;
            int maxDescW = mainW - (descX - mainX) - 72;
            gfx.drawString(font, UiTheme.clip(font, desc, maxDescW), descX, catY + 3,
                    filterCount > 0 ? UiTheme.ACCENT : UiTheme.TEXT_MUTED, true);
        }

        if (activeTab.category != null) {
            boolean on = s.isCategoryEnabled(activeTab.category);
            int boxSize = 12;
            int bx = mainX + mainW - boxSize - 8;
            int by = catY + 1;
            boolean hover = UiTheme.inside(mouseX, mouseY, bx - 38, catY - 1, boxSize + 42, 16);
            String stateText = on ? "Active" : "Off";
            gfx.drawString(font, stateText, bx - font.width(stateText) - 5, catY + 3,
                    on ? activeTab.accent : UiTheme.TEXT_MUTED, true);
            UiTheme.drawSquareToggle(gfx, bx, by, boxSize, on, activeTab.accent, hover);
        }

        gfx.fill(mainX, catY + 16, mainX + mainW, catY + 17, UiTheme.DIVIDER);

        if (isSearchTab()) {
            // Minimal hairline translucent search field with glowing bottom underline when focused
            boolean focused = searchBox.isFocused();
            gfx.fill(searchX, searchY, searchX + searchW, searchY + 16, UiTheme.INPUT_BG);
            gfx.fill(searchX, searchY + 15, searchX + searchW, searchY + 16, focused ? activeTab.accent : UiTheme.BORDER_STRONG);

            int clearX = searchX + searchW + 3;
            UiTheme.drawButton(gfx, font, clearX, searchY, 16, 16, "x",
                    UiTheme.inside(mouseX, mouseY, clearX, searchY, 16, 16), false, UiTheme.DANGER);

            // Bulk action buttons right-aligned
            int bx = mainX + mainW - 8;
            if (isStorageContentsMode()) {
                int filterCount = OreVisionConfig.storageItemFilter().size();
                bx -= 48;
                UiTheme.drawButton(gfx, font, bx, searchY, 48, 16, "Clear",
                        UiTheme.inside(mouseX, mouseY, bx, searchY, 48, 16), filterCount > 0, UiTheme.DANGER);
                bx -= 82;
                int indexed = StorageItemCache.getIndexedContainerCount(BlockScanner.getStorageResults());
                int totalStorage = BlockScanner.getStorageResults().size();
                String status = filterCount > 0 ? filterCount + " filtered" : indexed + "/" + totalStorage + " idx";
                gfx.drawString(font, UiTheme.clip(font, status, 78),
                        bx + Math.max(0, 78 - font.width(status)), searchY + 4,
                        filterCount > 0 ? UiTheme.ACCENT : UiTheme.TEXT_MUTED, false);
            } else {
                bx -= 42;
                UiTheme.drawButton(gfx, font, bx, searchY, 42, 16, "Reset",
                        UiTheme.inside(mouseX, mouseY, bx, searchY, 42, 16), false, UiTheme.WARNING);
                bx -= 46;
                UiTheme.drawButton(gfx, font, bx, searchY, 43, 16, "All Off",
                        UiTheme.inside(mouseX, mouseY, bx, searchY, 43, 16), false, UiTheme.DANGER);
                bx -= 43;
                UiTheme.drawButton(gfx, font, bx, searchY, 40, 16, "All On",
                        UiTheme.inside(mouseX, mouseY, bx, searchY, 40, 16), false, UiTheme.SUCCESS);
            }

            // Clean underline filter tabs (Sodium minimal style)
            int fy = catY + 41;
            int fx = mainX;
            for (FilterMode mode : filtersFor(activeTab)) {
                int fw = font.width(mode.label) + 12;
                if (fx + fw > mainX + mainW - 4) break;
                boolean hover = UiTheme.inside(mouseX, mouseY, fx, fy, fw, 16);
                UiTheme.drawUnderlineTab(gfx, font, fx, fy, fw, 16, mode.label,
                        mode == activeFilter, hover, activeTab.accent, false, false);
                fx += fw + 2;
            }
        }
    }

    private void renderBlockRows(GuiGraphics gfx, int mouseX, int mouseY) {
        if (blockRows.isEmpty()) {
            String empty = activeTab == Tab.BLOCKS && activeFilter == FilterMode.TRACKED
                    ? "No custom blocks yet — switch to 'All Blocks' or click '+ Hand' / '+ Look'."
                    : "No matching blocks found.";
            gfx.drawCenteredString(font, UiTheme.clip(font, empty, listRight - listLeft - 12),
                    (listLeft + listRight) / 2, listTop + 26, UiTheme.TEXT_MUTED);
            return;
        }

        int y = listTop - (int) scrollOffset;
        int rowW = listRight - listLeft;

        for (BlockRow row : blockRows) {
            if (y + ROW_HEIGHT < listTop) {
                y += ROW_STEP;
                continue;
            }
            if (y > listBottom) break;

            TargetEntry entry = row.tracked ? OreVisionConfig.mapFor(row.category).get(row.id) : null;
            boolean enabled = entry != null && entry.enabled;
            int color = entry != null ? entry.color : ColorUtil.defaultBlockColor(row.id, row.block);
            boolean tracer = entry != null && entry.tracer;
            boolean label = entry != null && entry.label;
            int rowAccent = enabled ? (color | 0xFF000000) : activeTab.accent;

            boolean rowHover = mouseY >= listTop && mouseY < listBottom
                    && UiTheme.inside(mouseX, mouseY, listLeft, y, rowW, ROW_HEIGHT);

            UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover, enabled, rowAccent);

            // Icon
            if (!row.icon.isEmpty()) {
                gfx.renderItem(row.icon, listLeft + 6, y + 4);
            } else {
                gfx.fill(listLeft + 8, y + 6, listLeft + 20, y + 18, color);
            }

            // Right-aligned minimal controls
            int rx = listLeft + rowW - 8;
            int toggleSize = 12;
            rx -= toggleSize;
            int toggleX = rx;
            UiTheme.drawSquareToggle(gfx, toggleX, y + 6, toggleSize, enabled, rowAccent,
                    rowHover && UiTheme.inside(mouseX, mouseY, toggleX - 2, y, toggleSize + 4, ROW_HEIGHT));

            rx -= 19;
            int swatchX = rx;
            UiTheme.drawColorSwatch(gfx, swatchX, y + 6, 13, 12, color,
                    rowHover && UiTheme.inside(mouseX, mouseY, swatchX, y + 6, 13, 12));

            if (rowW >= 245) {
                rx -= 18;
                UiTheme.drawPill(gfx, font, rx, y + 5, 14, 14, "L", label,
                        rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 5, 14, 14), UiTheme.WARNING);

                rx -= 17;
                UiTheme.drawPill(gfx, font, rx, y + 5, 14, 14, "T", tracer,
                        rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 5, 14, 14), UiTheme.ACCENT);
            }
            if (activeTab == Tab.BLOCKS && row.tracked && rowW >= 285) {
                rx -= 17;
                UiTheme.drawButton(gfx, font, rx, y + 5, 14, 14, "x",
                        rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 5, 14, 14), false, UiTheme.DANGER);
            }

            // Label (single crisp horizontal line, Sodium aesthetic)
            int textX = listLeft + 27;
            int maxW = rx - textX - 8;
            int nameColor = enabled ? UiTheme.TEXT_PRIMARY : UiTheme.TEXT_SECONDARY;
            String nameShown = UiTheme.clip(font, row.displayName, maxW);
            gfx.drawString(font, nameShown, textX, y + 8, nameColor, true);

            int afterName = textX + font.width(nameShown) + 6;
            if (row.badge != null && maxW - (afterName - textX) > 28) {
                gfx.drawString(font, UiTheme.clip(font, row.badge, maxW - (afterName - textX)),
                        afterName, y + 8, UiTheme.TEXT_MUTED, false);
            }

            if (rowHover) {
                String styleTxt = (entry != null && entry.styleOverride != null) ? entry.styleOverride.label() : "Global";
                String hint = activeTab == Tab.STORAGE
                        ? "Click to toggle · Right-click to edit · Contents filters by item"
                        : "Click to toggle · Right-click to edit color & style";
                hoveredInspector = new InspectorInfo(
                        row.displayName,
                        row.id.toString(),
                        row.icon,
                        color,
                        enabled ? "Enabled" : "Disabled",
                        "Hex: " + ColorUtil.formatHex(color, true)
                                + "\nTracer: " + (tracer ? "On" : "Off")
                                + "  ·  Label: " + (label ? "On" : "Off")
                                + "\nStyle: " + styleTxt,
                        null,
                        hint,
                        rowAccent
                );
            }

            y += ROW_STEP;
        }
    }

    private void renderStorageItemRows(GuiGraphics gfx, int mouseX, int mouseY) {
        if (storageItemRows.isEmpty()) {
            boolean sp = minecraft != null && minecraft.hasSingleplayerServer();
            String empty = lastSearch != null && !lastSearch.isBlank()
                    ? "No stored items match your search."
                    : (sp
                        ? "No stored items found in range — enable Storage ESP, move closer, or click Rescan."
                        : "No stored items cached yet — open any chest, barrel, or shulker to index it.");
            gfx.drawCenteredString(font, UiTheme.clip(font, empty, listRight - listLeft - 12),
                    (listLeft + listRight) / 2, listTop + 26, UiTheme.TEXT_MUTED);
            return;
        }

        int y = listTop - (int) scrollOffset;
        int rowW = listRight - listLeft;
        int indexed = StorageItemCache.getIndexedContainerCount(BlockScanner.getStorageResults());
        int totalStorage = BlockScanner.getStorageResults().size();
        int activeFilterCount = OreVisionConfig.storageItemFilter().size();

        for (StorageItemCache.AggregatedItem item : storageItemRows) {
            if (y + ROW_HEIGHT < listTop) {
                y += ROW_STEP;
                continue;
            }
            if (y > listBottom) break;

            boolean filtered = OreVisionConfig.isStorageItemFiltered(item.id());
            int rowAccent = filtered ? UiTheme.ACCENT : UiTheme.TEXT_MUTED;
            boolean rowHover = mouseY >= listTop && mouseY < listBottom
                    && UiTheme.inside(mouseX, mouseY, listLeft, y, rowW, ROW_HEIGHT);

            UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover, filtered, UiTheme.ACCENT);

            if (!item.icon().isEmpty()) {
                gfx.renderItem(item.icon(), listLeft + 6, y + 4);
            } else {
                gfx.fill(listLeft + 8, y + 6, listLeft + 20, y + 18, UiTheme.ACCENT);
            }

            int rx = listLeft + rowW - 8;
            int toggleSize = 12;
            rx -= toggleSize;
            int toggleX = rx;
            UiTheme.drawSquareToggle(gfx, toggleX, y + 6, toggleSize, filtered, UiTheme.ACCENT,
                    rowHover && UiTheme.inside(mouseX, mouseY, toggleX - 2, y, toggleSize + 4, ROW_HEIGHT));

            String countTxt = "x" + item.totalCount();
            int countW = font.width(countTxt);
            rx -= countW + 8;
            gfx.drawString(font, countTxt, rx, y + 8, filtered ? UiTheme.ACCENT : UiTheme.TEXT_PRIMARY, true);

            int textX = listLeft + 27;
            int maxW = rx - textX - 8;
            String nameShown = UiTheme.clip(font, item.displayName(), maxW);
            gfx.drawString(font, nameShown, textX, y + 8, filtered ? UiTheme.TEXT_PRIMARY : UiTheme.TEXT_SECONDARY, true);

            int afterName = textX + font.width(nameShown) + 6;
            String chestBadge = item.containerCount() + (item.containerCount() == 1 ? " box" : " boxes");
            if (maxW - (afterName - textX) > 28) {
                gfx.drawString(font, UiTheme.clip(font, chestBadge, maxW - (afterName - textX)),
                        afterName, y + 8, UiTheme.TEXT_MUTED, false);
            }

            if (rowHover) {
                hoveredInspector = new InspectorInfo(
                        item.displayName(),
                        item.id().toString(),
                        item.icon(),
                        rowAccent,
                        filtered ? "Filtered (ESP Active)" : "Not Filtered",
                        "Total found: x" + item.totalCount()
                                + "\nContainers: " + item.containerCount()
                                + "\nIndexed: " + indexed + "/" + totalStorage
                                + "\nActive filters: " + activeFilterCount,
                        null,
                        "Click to " + (filtered ? "remove from" : "add to") + " Storage ESP item filter.",
                        rowAccent
                );
            }

            y += ROW_STEP;
        }
    }

    private void renderEntityRows(GuiGraphics gfx, int mouseX, int mouseY) {
        if (entityRows.isEmpty()) {
            gfx.drawCenteredString(font, "No matching entities found.", (listLeft + listRight) / 2, listTop + 26, UiTheme.TEXT_MUTED);
            return;
        }

        int y = listTop - (int) scrollOffset;
        int rowW = listRight - listLeft;

        for (EntityRow row : entityRows) {
            if (y + ROW_HEIGHT < listTop) {
                y += ROW_STEP;
                continue;
            }
            if (y > listBottom) break;

            TargetEntry entry = OreVisionConfig.getEntity(row.id);
            int rowAccent = entry.enabled ? (entry.color | 0xFF000000) : activeTab.accent;
            boolean rowHover = mouseY >= listTop && mouseY < listBottom
                    && UiTheme.inside(mouseX, mouseY, listLeft, y, rowW, ROW_HEIGHT);

            UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover, entry.enabled, rowAccent);

            if (!row.icon.isEmpty()) {
                gfx.renderItem(row.icon, listLeft + 6, y + 4);
            } else {
                gfx.fill(listLeft + 7, y + 5, listLeft + 21, y + 19, UiTheme.withAlpha(entry.color, 0x44));
                UiTheme.drawBorder(gfx, listLeft + 7, y + 5, 14, 14, entry.color | 0xFF000000);
                String initial = row.displayName.isEmpty() ? "?" : row.displayName.substring(0, 1).toUpperCase(Locale.ROOT);
                gfx.drawString(font, initial, listLeft + 11, y + 8, UiTheme.TEXT_PRIMARY, true);
            }

            int rx = listLeft + rowW - 8;
            rx -= 12;
            UiTheme.drawSquareToggle(gfx, rx, y + 6, 12, entry.enabled, rowAccent,
                    rowHover && UiTheme.inside(mouseX, mouseY, rx - 2, y, 16, ROW_HEIGHT));

            rx -= 19;
            UiTheme.drawColorSwatch(gfx, rx, y + 6, 13, 12, entry.color,
                    rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 6, 13, 12));

            if (rowW >= 245) {
                rx -= 18;
                UiTheme.drawPill(gfx, font, rx, y + 5, 14, 14, "L", entry.label,
                        rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 5, 14, 14), UiTheme.WARNING);

                rx -= 17;
                UiTheme.drawPill(gfx, font, rx, y + 5, 14, 14, "T", entry.tracer,
                        rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 5, 14, 14), UiTheme.ACCENT);
            }

            int textX = listLeft + 27;
            int maxW = rx - textX - 8;
            String nameShown = UiTheme.clip(font, row.displayName, maxW);
            gfx.drawString(font, nameShown, textX, y + 8,
                    entry.enabled ? UiTheme.TEXT_PRIMARY : UiTheme.TEXT_SECONDARY, true);
            int afterName = textX + font.width(nameShown) + 6;
            if (maxW - (afterName - textX) > 30) {
                gfx.drawString(font, row.group.label(), afterName, y + 8, UiTheme.TEXT_MUTED, false);
            }

            if (rowHover) {
                hoveredInspector = new InspectorInfo(
                        row.displayName,
                        row.id.toString(),
                        row.icon,
                        entry.color,
                        entry.enabled ? "Enabled" : "Disabled",
                        "Group: " + row.group.label()
                                + "\nHex: " + ColorUtil.formatHex(entry.color, true)
                                + "\nTracer: " + (entry.tracer ? "On" : "Off")
                                + "  ·  Label: " + (entry.label ? "On" : "Off"),
                        null,
                        "Click to toggle · Right-click to edit color & style",
                        rowAccent
                );
            }

            y += ROW_STEP;
        }
    }

    private void renderPlayersTab(GuiGraphics gfx, int mouseX, int mouseY) {
        ModSettings s = OreVisionConfig.settings();
        int rowW = listRight - listLeft;
        int y = listTop - (int) scrollOffset;

        // Clean Sodium-style grouped option panel
        gfx.fill(listLeft, y, listLeft + rowW, y + 88, UiTheme.SURFACE_BG);
        gfx.fill(listLeft, y, listLeft + 2, y + 88, Tab.PLAYERS.accent);

        int colW = Math.max(70, (rowW - 20) / 4);
        int oy1 = y + 7;
        drawMiniSquareOption(gfx, mouseX, mouseY, listLeft + 8, oy1, colW - 4, "Self", s.playerShowSelf, UiTheme.ACCENT);
        drawMiniSquareOption(gfx, mouseX, mouseY, listLeft + 8 + colW, oy1, colW - 4, "Health", s.playerShowHealth, UiTheme.ACCENT);
        drawMiniSquareOption(gfx, mouseX, mouseY, listLeft + 8 + colW * 2, oy1, colW - 4, "Armor", s.playerShowArmor, UiTheme.ACCENT);
        drawMiniSquareOption(gfx, mouseX, mouseY, listLeft + 8 + colW * 3, oy1, colW - 4, "Invis", s.playerShowInvisible, UiTheme.ACCENT);

        int oy2 = y + 26;
        drawMiniSquareOption(gfx, mouseX, mouseY, listLeft + 8, oy2, colW - 4, "Tracers", s.playerTracers, UiTheme.ACCENT);
        drawMiniSquareOption(gfx, mouseX, mouseY, listLeft + 8 + colW, oy2, colW - 4, "Labels", s.playerLabels, UiTheme.ACCENT);
        drawMiniSquareOption(gfx, mouseX, mouseY, listLeft + 8 + colW * 2, oy2, colW - 4, "Sneak", s.playerUseSneakColor, UiTheme.ACCENT);
        drawMiniSquareOption(gfx, mouseX, mouseY, listLeft + 8 + colW * 3, oy2, colW - 4, "Skeleton", s.playerSkeleton, UiTheme.ACCENT);

        int oy3 = y + 46;
        int halfW = Math.max(100, (rowW - 20) / 2);
        UiTheme.drawCycleControl(gfx, font, listLeft + 8, oy3, halfW - 4, 15, s.playerBoxMode.label(),
                UiTheme.inside(mouseX, mouseY, listLeft + 8, oy3, halfW - 4, 15), UiTheme.ACCENT);
        int modeX = listLeft + 8 + halfW;
        UiTheme.drawCycleControl(gfx, font, modeX, oy3, halfW - 4, 15, "Color: " + s.playerColorMode.label(),
                UiTheme.inside(mouseX, mouseY, modeX, oy3, halfW - 4, 15), UiTheme.ACCENT);

        int oy4 = y + 67;
        int sx = listLeft + 10;
        gfx.drawString(font, "Default", sx, oy4 + 3, UiTheme.TEXT_SECONDARY, false);
        sx += font.width("Default") + 5;
        UiTheme.drawColorSwatch(gfx, sx, oy4, 14, 13, s.playerDefaultColor, UiTheme.inside(mouseX, mouseY, sx, oy4, 14, 13));
        sx += 24;
        gfx.drawString(font, "Friend", sx, oy4 + 3, UiTheme.TEXT_SECONDARY, false);
        sx += font.width("Friend") + 5;
        UiTheme.drawColorSwatch(gfx, sx, oy4, 14, 13, s.playerFriendColor, UiTheme.inside(mouseX, mouseY, sx, oy4, 14, 13));
        sx += 24;
        gfx.drawString(font, "Sneak", sx, oy4 + 3, UiTheme.TEXT_SECONDARY, false);
        sx += font.width("Sneak") + 5;
        UiTheme.drawColorSwatch(gfx, sx, oy4, 14, 13, s.playerSneakColor, UiTheme.inside(mouseX, mouseY, sx, oy4, 14, 13));

        if (rowW >= 260) {
            int sw = 74;
            int specX = listLeft + rowW - sw - 6;
            drawMiniSquareOption(gfx, mouseX, mouseY, specX, oy4 - 1, sw, "Spec Alert", s.spectatorWarningEnabled, UiTheme.DANGER);
        }

        y += 96;
        gfx.drawString(font, "PLAYERS (" + playerRows.size() + ")", listLeft + 2, y + 3, UiTheme.TEXT_MUTED, true);
        y += 16;

        if (playerRows.isEmpty()) {
            gfx.drawCenteredString(font, "No players in world.", (listLeft + listRight) / 2, y + 18, UiTheme.TEXT_MUTED);
            return;
        }

        for (PlayerRow pr : playerRows) {
            if (y + ROW_HEIGHT < listTop) {
                y += ROW_STEP;
                continue;
            }
            if (y > listBottom) break;

            PlayerEntry entry = OreVisionConfig.getPlayer(pr.username);
            boolean enabled = entry == null || entry.enabled;
            boolean friend = entry != null && entry.friend;
            boolean tracer = entry != null && entry.tracer;
            int color = (entry != null && entry.color != 0) ? entry.color : (friend ? s.playerFriendColor : s.playerDefaultColor);

            boolean rowHover = UiTheme.inside(mouseX, mouseY, listLeft, y, rowW, ROW_HEIGHT);
            UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover, enabled || friend, friend ? s.playerFriendColor : color);

            if (pr.player != null) {
                //? if >=26.1 {
                /*PlayerFaceExtractor.extractRenderState(gfx, pr.player.getSkin(), listLeft + 6, y + 4, 16);
                *///?} else {
                PlayerFaceRenderer.draw(gfx, pr.player.getSkin(), listLeft + 6, y + 4, 16);
                //?}
            } else {
                gfx.fill(listLeft + 6, y + 4, listLeft + 22, y + 20, 0xFF262626);
                gfx.drawString(font, pr.username.substring(0, 1).toUpperCase(Locale.ROOT), listLeft + 11, y + 8, UiTheme.TEXT_MUTED, false);
            }

            int rx = listLeft + rowW - 8;
            rx -= 12;
            UiTheme.drawSquareToggle(gfx, rx, y + 6, 12, enabled, color | 0xFF000000,
                    rowHover && UiTheme.inside(mouseX, mouseY, rx - 2, y, 16, ROW_HEIGHT));

            rx -= 19;
            UiTheme.drawColorSwatch(gfx, rx, y + 6, 13, 12, color,
                    rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 6, 13, 12));

            rx -= 18;
            UiTheme.drawPill(gfx, font, rx, y + 5, 14, 14, "T", tracer,
                    rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 5, 14, 14), UiTheme.ACCENT);

            rx -= 19;
            UiTheme.drawPill(gfx, font, rx, y + 5, 16, 14, "★", friend,
                    rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 5, 16, 14), s.playerFriendColor);

            if (!pr.online) {
                rx -= 17;
                UiTheme.drawButton(gfx, font, rx, y + 5, 14, 14, "x",
                        rowHover && UiTheme.inside(mouseX, mouseY, rx, y + 5, 14, 14), false, UiTheme.DANGER);
            }

            int textX = listLeft + 28;
            int maxW = rx - textX - 8;
            String title = (friend ? "[F] " : "") + pr.username;
            gfx.drawString(font, UiTheme.clip(font, title, maxW), textX, y + 8,
                    enabled ? UiTheme.TEXT_PRIMARY : UiTheme.TEXT_SECONDARY, true);
            String sub = pr.online ? String.format("%.0fm · %.0f HP", pr.distance, pr.hp) : "offline";
            int afterName = textX + font.width(UiTheme.clip(font, title, maxW)) + 6;
            if (maxW - (afterName - textX) > 36) {
                gfx.drawString(font, sub, afterName, y + 8, UiTheme.TEXT_MUTED, false);
            }

            if (rowHover) {
                hoveredInspector = new InspectorInfo(
                        pr.username,
                        pr.online ? "Online Player" : "Saved Offline Rule",
                        ItemStack.EMPTY,
                        color,
                        enabled ? (friend ? "Friend · Tracked" : "Tracked") : "Hidden",
                        pr.online
                                ? String.format("Distance: %.0fm\nHealth: %.0f / %.0f HP\nTracer: %s", pr.distance, pr.hp, pr.maxHp, tracer ? "On" : "Off")
                                : "Friend: " + (friend ? "Yes" : "No") + "\nTracer: " + (tracer ? "On" : "Off"),
                        null,
                        "Click to toggle · Right-click to customize",
                        friend ? s.playerFriendColor : color
                );
            }

            y += ROW_STEP;
        }
    }

    private void renderSettingsTab(GuiGraphics gfx, int mouseX, int mouseY) {
        ModSettings s = OreVisionConfig.settings();
        int rowW = listRight - listLeft;
        int y = listTop - (int) scrollOffset;

        for (SettingItem item : settingItems) {
            int h = item.kind == SettingKind.HEADER ? 20 : ROW_STEP;
            if (y + h < listTop) {
                y += h;
                continue;
            }
            if (y > listBottom) break;

            boolean rowHover = mouseY >= listTop && mouseY < listBottom
                    && UiTheme.inside(mouseX, mouseY, listLeft, y, rowW, ROW_HEIGHT);

            switch (item.kind) {
                case HEADER -> {
                    gfx.drawString(font, item.label.toUpperCase(Locale.ROOT), listLeft + 2, y + 7, UiTheme.ACCENT, true);
                    gfx.fill(listLeft, y + 17, listLeft + rowW, y + 18, UiTheme.DIVIDER);
                }
                case SLIDER -> {
                    int accent = UiTheme.ACCENT;
                    boolean dragging = draggingSlider == item.sliderId;
                    UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover || dragging, dragging, accent);
                    gfx.drawString(font, item.label, listLeft + 8, y + 8, UiTheme.TEXT_PRIMARY, true);

                    int valW = 42;
                    int valX = listLeft + rowW - valW - 8;
                    int trackW = Mth.clamp(rowW / 3, 64, 140);
                    int trackX = valX - trackW - 8;
                    UiTheme.drawThinSlider(gfx, font, trackX, y + ROW_HEIGHT / 2, trackW,
                            sliderText(item.sliderId, s), valX, valW,
                            sliderNorm(item.sliderId, s), rowHover, dragging, accent);
                }
                case RENDER_MODE -> drawSettingCycle(gfx, rowHover, y, rowW, item.label, s.renderMode.label(), UiTheme.ACCENT);
                case DEPTH_MODE -> drawSettingCycle(gfx, rowHover, y, rowW, item.label, s.depthMode.label(),
                        s.depthMode == DepthMode.THROUGH_WALLS ? UiTheme.ACCENT : UiTheme.TEXT_SECONDARY);
                case TRACER_ORIGIN -> drawSettingCycle(gfx, rowHover, y, rowW, item.label, s.tracerOrigin.label(), UiTheme.ACCENT);
                case TOGGLE_BRIGHTNESS -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.brightnessEnabled, UiTheme.ACCENT);
                case TOGGLE_BLOCK_TRACERS -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.tracersEnabled, UiTheme.ACCENT);
                case TOGGLE_STORAGE_TRACERS -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.storageTracers, UiTheme.ACCENT);
                case TOGGLE_ENTITY_TRACERS -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.entityTracers, UiTheme.ACCENT);
                case TOGGLE_PLAYER_TRACERS -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.playerTracers, UiTheme.ACCENT);
                case TOGGLE_LABELS -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.labelsEnabled, UiTheme.ACCENT);
                case TOGGLE_DISTANCE -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.showDistance, UiTheme.ACCENT);
                case TOGGLE_STORAGE_LABELS -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.storageLabels, UiTheme.ACCENT);
                case TOGGLE_ENTITY_LABELS -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.entityLabels, UiTheme.ACCENT);
                case TOGGLE_ENTITY_HEALTH -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.entityShowHealth, UiTheme.ACCENT);
                case TOGGLE_SPECTATOR_WARNING -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.spectatorWarningEnabled, UiTheme.DANGER);
                case TOGGLE_HUD -> drawSettingToggle(gfx, rowHover, y, rowW, item.label, s.hudEnabled, UiTheme.ACCENT);
                case HUD_STYLE -> drawSettingCycle(gfx, rowHover, y, rowW, item.label,
                        (s.hudStyle != null ? s.hudStyle : HudStyle.CARD).label(), UiTheme.ACCENT);
                case PROFILES -> {
                    UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover, false, UiTheme.ACCENT);
                    gfx.drawString(font, item.label, listLeft + 8, y + 8, UiTheme.TEXT_PRIMARY, true);
                    String[] names = {"Default", "Mining", "Storage", "PvP"};
                    int bx = listLeft + rowW - 6;
                    for (int i = names.length - 1; i >= 0; i--) {
                        int bw = font.width(names[i]) + 12;
                        bx -= bw;
                        UiTheme.drawPill(gfx, font, bx, y + 4, bw, 16, names[i], false,
                                rowHover && UiTheme.inside(mouseX, mouseY, bx, y + 4, bw, 16), UiTheme.ACCENT);
                        bx -= 3;
                    }
                }
                case CONFIG_ACTIONS -> {
                    UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover, false, UiTheme.ACCENT);
                    gfx.drawString(font, item.label, listLeft + 8, y + 8, UiTheme.TEXT_PRIMARY, true);
                    int bx = listLeft + rowW - 6;
                    bx -= 80;
                    UiTheme.drawButton(gfx, font, bx, y + 4, 80, 16, "Reset Defaults",
                            rowHover && UiTheme.inside(mouseX, mouseY, bx, y + 4, 80, 16), false, UiTheme.WARNING);
                    bx -= 80;
                    UiTheme.drawButton(gfx, font, bx, y + 4, 76, 16, "Open Folder",
                            rowHover && UiTheme.inside(mouseX, mouseY, bx, y + 4, 76, 16), false, UiTheme.ACCENT);
                }
                case KILL_MOD -> {
                    UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover, true, UiTheme.DANGER);
                    gfx.drawString(font, item.label, listLeft + 8, y + 8, UiTheme.DANGER, true);
                    int kw = 64;
                    int kx = listLeft + rowW - kw - 6;
                    UiTheme.drawButton(gfx, font, kx, y + 4, kw, 16, "Kill Now",
                            rowHover && UiTheme.inside(mouseX, mouseY, kx, y + 4, kw, 16), true, UiTheme.DANGER);
                }
                case KEYBIND_INFO -> {
                    UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, rowHover, false, UiTheme.ACCENT);
                    String info = String.format("X-Ray [%s]  GUI [%s]  Zoom [%s]  Bright [%s]  Kill [%s]",
                            keyName(Keybinds.TOGGLE, "O"),
                            keyName(Keybinds.OPEN, "I"),
                            keyName(Keybinds.ZOOM, "C"),
                            keyName(Keybinds.TOGGLE_BRIGHTNESS, "Unbound"),
                            keyName(Keybinds.KILL_MOD, "Unbound"));
                    gfx.drawString(font, UiTheme.clip(font, info, rowW - 14), listLeft + 8, y + 8, UiTheme.TEXT_SECONDARY, false);
                }
            }

            if (rowHover && item.kind != SettingKind.HEADER) {
                hoveredInspector = new InspectorInfo(
                        item.label.isEmpty() ? "Keybinds" : item.label,
                        "Setting",
                        ItemStack.EMPTY,
                        0,
                        null,
                        item.description,
                        item.impact,
                        item.kind == SettingKind.SLIDER ? "Click or drag slider to adjust"
                                : (item.kind == SettingKind.RENDER_MODE || item.kind == SettingKind.DEPTH_MODE || item.kind == SettingKind.TRACER_ORIGIN)
                                ? "Left-click next · Right-click previous"
                                : "Click to apply",
                        item.kind == SettingKind.KILL_MOD ? UiTheme.DANGER
                                : (item.sliderId == SliderId.BRIGHTNESS || item.kind == SettingKind.TOGGLE_BRIGHTNESS) ? UiTheme.WARNING
                                : UiTheme.ACCENT
                );
            }

            y += h;
        }
    }

    private void drawSettingToggle(GuiGraphics gfx, boolean hover, int y, int rowW, String label, boolean on, int accent) {
        UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, hover, false, accent);
        gfx.drawString(font, label, listLeft + 8, y + 8, UiTheme.TEXT_PRIMARY, true);
        int bx = listLeft + rowW - 20;
        UiTheme.drawSquareToggle(gfx, bx, y + 6, 12, on, accent, hover);
    }

    private void drawSettingCycle(GuiGraphics gfx, boolean hover, int y, int rowW, String label, String value, int accent) {
        UiTheme.drawOptionRow(gfx, listLeft, y, rowW, ROW_HEIGHT, hover, false, accent);
        gfx.drawString(font, label, listLeft + 8, y + 8, UiTheme.TEXT_PRIMARY, true);
        int cw = Math.max(76, font.width(value) + 26);
        int cx = listLeft + rowW - cw - 6;
        UiTheme.drawCycleControl(gfx, font, cx, y + 4, cw, 16, value, hover, accent);
    }

    private void drawMiniSquareOption(GuiGraphics gfx, int mouseX, int mouseY, int x, int y, int w, String label, boolean on, int accent) {
        boolean hover = UiTheme.inside(mouseX, mouseY, x, y, w, 15);
        UiTheme.drawSquareToggle(gfx, x, y + 1, 12, on, accent, hover);
        gfx.drawString(font, UiTheme.clip(font, label, w - 18), x + 16, y + 3,
                on ? UiTheme.TEXT_PRIMARY : UiTheme.TEXT_SECONDARY, true);
    }

    /** Sodium-inspired contextual side card showing preview, details & performance impact. */
    private void renderInspector(GuiGraphics gfx) {
        int cardY = catY;
        int cardMaxH = Math.min(240, footerY - cardY - 12);
        int innerW = inspW - 18;
        int x = inspX + 9;

        InspectorInfo info = hoveredInspector;
        int accent = info != null ? info.accent : activeTab.accent;
        UiTheme.drawPanel(gfx, inspX, cardY, inspW, cardMaxH, UiTheme.CARD_BG, UiTheme.BORDER);
        gfx.fill(inspX, cardY, inspX + inspW, cardY + 2, accent);

        int cy = cardY + 10;

        if (info == null) {
            ModSettings s = OreVisionConfig.settings();
            gfx.drawString(font, "OreVision", x, cy, UiTheme.TEXT_PRIMARY, true);
            gfx.drawString(font, "LIVE OVERVIEW", x, cy + 12, UiTheme.ACCENT, true);
            cy += 28;
            gfx.fill(x, cy, x + innerW, cy + 1, UiTheme.DIVIDER);
            cy += 7;

            cy = drawStatLine(gfx, x, innerW, cy, "Status", s.masterEnabled ? "Active" : "Paused",
                    s.masterEnabled ? UiTheme.SUCCESS : UiTheme.DANGER);
            cy = drawStatLine(gfx, x, innerW, cy, "Brightness",
                    s.brightnessEnabled ? Math.round(s.brightnessLevel * 100) + "%" : "Off",
                    s.brightnessEnabled ? UiTheme.WARNING : UiTheme.TEXT_MUTED);
            cy = drawStatLine(gfx, x, innerW, cy, "Style", s.renderMode.label() + " / " + s.depthMode.label(), UiTheme.TEXT_PRIMARY);
            cy = drawStatLine(gfx, x, innerW, cy, "Radius", s.scanRadius + "m (" + String.format("%.1fms", BlockScanner.getLastScanDurationMs()) + ")", UiTheme.TEXT_PRIMARY);
            cy += 4;
            gfx.fill(x, cy, x + innerW, cy + 1, UiTheme.DIVIDER);
            cy += 7;

            cy = drawStatLine(gfx, x, innerW, cy, "Ores", String.valueOf(BlockScanner.getOreCount()), Tab.ORES.accent);
            cy = drawStatLine(gfx, x, innerW, cy, "Storage", String.valueOf(BlockScanner.getStorageCount()), Tab.STORAGE.accent);
            cy = drawStatLine(gfx, x, innerW, cy, "Blocks", String.valueOf(BlockScanner.getBlockCount()), Tab.BLOCKS.accent);
            cy = drawStatLine(gfx, x, innerW, cy, "Entities", String.valueOf(BlockScanner.getEntityCount()), Tab.ENTITIES.accent);
            cy = drawStatLine(gfx, x, innerW, cy, "Players", String.valueOf(BlockScanner.getPlayerCount()), Tab.PLAYERS.accent);

            int hintY = cardY + cardMaxH - 26;
            gfx.fill(x, hintY - 5, x + innerW, hintY - 4, UiTheme.DIVIDER);
            gfx.drawString(font, UiTheme.clip(font, "Hover any row for details", innerW), x, hintY, UiTheme.TEXT_MUTED, false);
            gfx.drawString(font, UiTheme.clip(font, "[" + keyName(Keybinds.TOGGLE, "O") + "] X-Ray · [" + keyName(Keybinds.OPEN, "I") + "] Menu · [" + keyName(Keybinds.ZOOM, "C") + "] Zoom", innerW),
                    x, hintY + 11, UiTheme.TEXT_SECONDARY, false);
            return;
        }

        // Header with optional icon / color swatch
        int titleX = x;
        if (info.icon != null && !info.icon.isEmpty()) {
            gfx.renderItem(info.icon, x, cy + 1);
            titleX = x + 22;
        } else if (info.swatchColor != 0) {
            UiTheme.drawColorSwatch(gfx, x, cy + 1, 16, 16, info.swatchColor, false);
            titleX = x + 22;
        }
        gfx.drawString(font, UiTheme.clip(font, info.title, x + innerW - titleX), titleX, cy + 1, UiTheme.TEXT_PRIMARY, true);
        gfx.drawString(font, UiTheme.clip(font, info.subtitle, x + innerW - titleX), titleX, cy + 11, UiTheme.TEXT_MUTED, false);
        cy += 24;

        gfx.fill(x, cy, x + innerW, cy + 1, UiTheme.DIVIDER);
        cy += 8;

        if (info.status != null) {
            gfx.drawString(font, info.status, x, cy, accent, true);
            cy += 14;
        }

        if (info.body != null && !info.body.isEmpty()) {
            for (String para : info.body.split("\n")) {
                List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(para), innerW);
                for (var line : lines) {
                    if (cy > cardY + cardMaxH - 42) break;
                    gfx.drawString(font, line, x, cy, UiTheme.TEXT_SECONDARY, false);
                    cy += 10;
                }
                cy += 2;
            }
        }

        if (info.impact != null && cy < cardY + cardMaxH - 36) {
            cy += 4;
            int impactColor = switch (info.impact) {
                case "High" -> UiTheme.DANGER;
                case "Medium" -> UiTheme.WARNING;
                default -> UiTheme.SUCCESS;
            };
            gfx.drawString(font, "Performance Impact: ", x, cy, UiTheme.TEXT_MUTED, false);
            int ix = x + font.width("Performance Impact: ");
            if (ix + font.width(info.impact) <= x + innerW) {
                gfx.drawString(font, info.impact, ix, cy, impactColor, true);
            } else {
                gfx.drawString(font, info.impact, x, cy + 10, impactColor, true);
            }
        }

        if (info.hint != null) {
            int hintY = cardY + cardMaxH - 22;
            gfx.fill(x, hintY - 5, x + innerW, hintY - 4, UiTheme.DIVIDER);
            List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(info.hint), innerW);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                gfx.drawString(font, lines.get(i), x, hintY + i * 10 - (lines.size() > 1 ? 6 : 0), UiTheme.TEXT_MUTED, false);
            }
        }
    }

    private int drawStatLine(GuiGraphics gfx, int x, int w, int y, String label, String value, int valueColor) {
        gfx.drawString(font, label, x, y, UiTheme.TEXT_MUTED, false);
        int vw = font.width(value);
        gfx.drawString(font, value, x + w - vw, y, valueColor, true);
        return y + 12;
    }

    private void renderScrollbar(GuiGraphics gfx, int mouseX, int mouseY) {
        int viewH = Math.max(1, listBottom - listTop);
        if (contentTotalHeight <= viewH) return;

        int trackX = mainX + mainW - 4;
        int trackW = 3;
        gfx.fill(trackX, listTop, trackX + trackW, listBottom, 0x552A2A2A);

        double ratio = viewH / (double) contentTotalHeight;
        int thumbH = Math.max(18, (int) Math.round(viewH * ratio));
        int maxScroll = Math.max(1, contentTotalHeight - viewH);
        int thumbY = listTop + (int) Math.round((scrollOffset / maxScroll) * (viewH - thumbH));
        boolean hover = UiTheme.inside(mouseX, mouseY, trackX - 3, thumbY, trackW + 6, thumbH);
        gfx.fill(trackX, thumbY, trackX + trackW, thumbY + thumbH,
                (draggingScrollbar || hover) ? activeTab.accent : UiTheme.BORDER_STRONG);
    }

    private void renderFooter(GuiGraphics gfx, int mouseX, int mouseY) {
        gfx.fill(0, footerY, width, footerY + 1, UiTheme.DIVIDER);
        gfx.fill(0, footerY + 1, width, height, 0xC8000000);

        ModSettings s = OreVisionConfig.settings();
        String stats = String.format("%dm · %.1fms · %dO %dS %dB %dE %dP%s",
                s.scanRadius,
                BlockScanner.getLastScanDurationMs(),
                BlockScanner.getOreCount(),
                BlockScanner.getStorageCount(),
                BlockScanner.getBlockCount(),
                BlockScanner.getEntityCount(),
                BlockScanner.getPlayerCount(),
                BlockScanner.isTruncated() ? " (CAP)" : "");

        int by = footerY + 6;
        int bx = width - marginX;
        bx -= 54;
        UiTheme.drawAccentButton(gfx, font, bx, by, 54, 18, "Done",
                UiTheme.inside(mouseX, mouseY, bx, by, 54, 18), UiTheme.ACCENT);

        bx -= 50;
        UiTheme.drawButton(gfx, font, bx, by, 46, 18, "Rescan",
                UiTheme.inside(mouseX, mouseY, bx, by, 46, 18), false, UiTheme.ACCENT);

        bx -= 50;
        UiTheme.drawButton(gfx, font, bx, by, 46, 18, "+ Look",
                UiTheme.inside(mouseX, mouseY, bx, by, 46, 18), false, UiTheme.SUCCESS);

        bx -= 50;
        UiTheme.drawButton(gfx, font, bx, by, 46, 18, "+ Hand",
                UiTheme.inside(mouseX, mouseY, bx, by, 46, 18), false, UiTheme.SUCCESS);

        int maxStatsW = bx - marginX - 10;
        if (maxStatsW > 40) {
            gfx.drawString(font, UiTheme.clip(font, stats, maxStatsW), marginX, by + 5,
                    BlockScanner.isTruncated() ? UiTheme.WARNING : UiTheme.TEXT_MUTED, true);
        }
    }

    //? if >=26.1 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (handleMouseClick(event.x(), event.y(), event.button(), event, doubleClick)) return true;
        return super.mouseClicked(event, doubleClick);
    }

    private boolean handleMouseClick(double mouseX, double mouseY, int button, MouseButtonEvent rawEvent, boolean doubleClick) {
    *///?} else {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (handleMouseClick(mouseX, mouseY, button)) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleMouseClick(double mouseX, double mouseY, int button) {
    //?}
        ModSettings s = OreVisionConfig.settings();

        // Top bar tabs & controls
        if (mouseY < HEADER_H) {
            Tab[] tabs = Tab.values();
            for (int i = 0; i < tabs.length; i++) {
                if (UiTheme.inside(mouseX, mouseY, tabX[i], 0, tabW[i], HEADER_H)) {
                    switchTab(tabs[i]);
                    return true;
                }
            }
            if (UiTheme.inside(mouseX, mouseY, killX, 6, killW, 16)) {
                OreVisionConfig.killModAndDeleteConfig(minecraft);
                return true;
            }
            if (UiTheme.inside(mouseX, mouseY, brightX, 6, brightW, 16)) {
                s.brightnessEnabled = !s.brightnessEnabled;
                OreVisionConfig.markDirty();
                return true;
            }
            if (UiTheme.inside(mouseX, mouseY, masterX, 6, masterW, 16)) {
                s.masterEnabled = !s.masterEnabled;
                OreVisionConfig.markDirty();
                BlockScanner.requestImmediateRescan();
                return true;
            }
            if (UiTheme.inside(mouseX, mouseY, closeX, 6, closeW, 16)) {
                onClose();
                return true;
            }
            return true;
        }

        // Category master checkbox
        if (activeTab.category != null) {
            int bx = mainX + mainW - 20;
            if (UiTheme.inside(mouseX, mouseY, bx - 38, catY - 1, 58, 16)) {
                boolean next = !s.isCategoryEnabled(activeTab.category);
                s.setCategoryEnabled(activeTab.category, next);
                OreVisionConfig.markDirty();
                BlockScanner.requestImmediateRescan();
                return true;
            }
        }

        // Floating footer buttons
        int by = footerY + 6;
        if (mouseY >= footerY) {
            int bx = width - marginX;
            bx -= 54;
            if (UiTheme.inside(mouseX, mouseY, bx, by, 54, 18)) {
                onClose();
                return true;
            }
            bx -= 50;
            if (UiTheme.inside(mouseX, mouseY, bx, by, 46, 18)) {
                BlockScanner.requestImmediateRescan();
                if (activeTab == Tab.PLAYERS) rebuildRows();
                return true;
            }
            bx -= 50;
            if (UiTheme.inside(mouseX, mouseY, bx, by, 46, 18)) {
                QuickAddHelper.addLookingAt(minecraft);
                rebuildRows();
                return true;
            }
            bx -= 50;
            if (UiTheme.inside(mouseX, mouseY, bx, by, 46, 18)) {
                QuickAddHelper.addFromHand(minecraft);
                rebuildRows();
                return true;
            }
            return true;
        }

        // Search toolbar & underline filters
        if (isSearchTab()) {
            if (UiTheme.inside(mouseX, mouseY, searchX, searchY, searchW, 16)) {
                setFocused(searchBox);
                searchBox.setFocused(true);
                //? if >=26.1 {
                /*searchBox.mouseClicked(rawEvent, doubleClick);
                *///?} else {
                searchBox.mouseClicked(mouseX, mouseY, button);
                //?}
                return true;
            }
            int clearX = searchX + searchW + 3;
            if (UiTheme.inside(mouseX, mouseY, clearX, searchY, 16, 16)) {
                searchBox.setValue("");
                lastSearch = "";
                scrollOffset = 0;
                rebuildRows();
                return true;
            }

            int ax = mainX + mainW - 8;
            if (isStorageContentsMode()) {
                ax -= 48;
                if (UiTheme.inside(mouseX, mouseY, ax, searchY, 48, 16)) {
                    OreVisionConfig.clearStorageItemFilter();
                    OreVisionConfig.save();
                    rebuildRows();
                    return true;
                }
            } else {
                ax -= 42;
                if (UiTheme.inside(mouseX, mouseY, ax, searchY, 42, 16)) {
                    handleBulkReset();
                    return true;
                }
                ax -= 46;
                if (UiTheme.inside(mouseX, mouseY, ax, searchY, 43, 16)) {
                    handleBulkSet(false);
                    return true;
                }
                ax -= 43;
                if (UiTheme.inside(mouseX, mouseY, ax, searchY, 40, 16)) {
                    handleBulkSet(true);
                    return true;
                }
            }

            int fy = catY + 41;
            int fx = mainX;
            for (FilterMode mode : filtersFor(activeTab)) {
                int fw = font.width(mode.label) + 12;
                if (fx + fw > mainX + mainW - 4) break;
                if (UiTheme.inside(mouseX, mouseY, fx, fy, fw, 16)) {
                    activeFilter = mode;
                    scrollOffset = 0.0;
                    rebuildRows();
                    return true;
                }
                fx += fw + 2;
            }
        }

        // Scrollbar drag
        int viewH = Math.max(1, listBottom - listTop);
        if (contentTotalHeight > viewH) {
            int trackX = mainX + mainW - 8;
            if (UiTheme.inside(mouseX, mouseY, trackX, listTop, 10, viewH)) {
                double ratio = viewH / (double) contentTotalHeight;
                int thumbH = Math.max(18, (int) Math.round(viewH * ratio));
                int maxScroll = Math.max(1, contentTotalHeight - viewH);
                int thumbY = listTop + (int) Math.round((scrollOffset / maxScroll) * (viewH - thumbH));
                draggingScrollbar = true;
                if (mouseY >= thumbY && mouseY < thumbY + thumbH) {
                    scrollbarGrabOffset = mouseY - thumbY;
                } else {
                    scrollbarGrabOffset = thumbH * 0.5;
                    scrollFromMouseY(mouseY);
                }
                return true;
            }
        }

        // Viewport clicks
        if (UiTheme.inside(mouseX, mouseY, mainX, listTop, mainW - 6, listBottom - listTop)) {
            boolean handled = switch (activeTab) {
                case ORES, BLOCKS -> clickBlockRow(mouseX, mouseY, button);
                case STORAGE -> isStorageContentsMode()
                        ? clickStorageItemRow(mouseX, mouseY)
                        : clickBlockRow(mouseX, mouseY, button);
                case ENTITIES -> clickEntityRow(mouseX, mouseY, button);
                case PLAYERS -> clickPlayersTab(mouseX, mouseY, button);
                case SETTINGS -> clickSettingsTab(mouseX, mouseY, button);
            };
            if (handled) return true;
        }

        return false;
    }

    private void handleBulkSet(boolean enable) {
        if (activeTab == Tab.ENTITIES) {
            for (EntityRow row : entityRows) {
                OreVisionConfig.getEntity(row.id).enabled = enable;
            }
        } else if (activeTab == Tab.ORES || activeTab == Tab.STORAGE) {
            EspCategory cat = activeTab.category;
            for (BlockRow row : blockRows) {
                OreVisionConfig.mapFor(cat).computeIfAbsent(row.id, k ->
                        new TargetEntry(enable, ColorUtil.defaultBlockColor(k, row.block))).enabled = enable;
            }
        } else if (activeTab == Tab.BLOCKS) {
            for (BlockRow row : blockRows) {
                if (row.tracked || enable) {
                    TargetEntry entry = OreVisionConfig.getOrCreateTrackedBlock(row.id);
                    entry.enabled = enable;
                    row.tracked = true;
                }
            }
        }
        OreVisionConfig.markDirty();
        OreVisionConfig.save();
        BlockScanner.requestImmediateRescan();
        rebuildRows();
    }

    private void handleBulkReset() {
        if (activeTab.category != null) {
            OreVisionConfig.resetCategory(activeTab.category);
            OreVisionConfig.save();
            BlockScanner.requestImmediateRescan();
            rebuildRows();
        }
    }

    private boolean clickStorageItemRow(double mx, double my) {
        int y = listTop - (int) scrollOffset;
        int rowW = listRight - listLeft;

        for (StorageItemCache.AggregatedItem item : storageItemRows) {
            if (y + ROW_HEIGHT >= listTop && y <= listBottom && UiTheme.inside(mx, my, listLeft, y, rowW, ROW_HEIGHT)) {
                OreVisionConfig.toggleStorageItemFilter(item.id());
                OreVisionConfig.save();
                rebuildRows();
                return true;
            }
            y += ROW_STEP;
        }
        return false;
    }

    private boolean clickBlockRow(double mx, double my, int button) {
        int y = listTop - (int) scrollOffset;
        int rowW = listRight - listLeft;

        for (BlockRow row : blockRows) {
            if (y + ROW_HEIGHT >= listTop && y <= listBottom && UiTheme.inside(mx, my, listLeft, y, rowW, ROW_HEIGHT)) {
                if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    openBlockEditor(row);
                    return true;
                }
                int rx = listLeft + rowW - 8;
                rx -= 12;
                int toggleX = rx;
                rx -= 19;
                int swatchX = rx;
                int labelX = -1, tracerX = -1, removeX = -1;
                if (rowW >= 245) {
                    rx -= 18;
                    labelX = rx;
                    rx -= 17;
                    tracerX = rx;
                }
                if (activeTab == Tab.BLOCKS && row.tracked && rowW >= 285) {
                    rx -= 17;
                    removeX = rx;
                }

                if (UiTheme.inside(mx, my, swatchX, y + 6, 13, 12)) {
                    openBlockEditor(row);
                    return true;
                }
                if (removeX >= 0 && UiTheme.inside(mx, my, removeX, y + 5, 14, 14)) {
                    OreVisionConfig.removeTrackedBlock(row.id);
                    BlockScanner.requestImmediateRescan();
                    rebuildRows();
                    return true;
                }
                if (tracerX >= 0 && UiTheme.inside(mx, my, tracerX, y + 5, 14, 14)) {
                    TargetEntry entry = ensureBlockEntry(row);
                    entry.tracer = !entry.tracer;
                    OreVisionConfig.markDirty();
                    BlockScanner.requestImmediateRescan();
                    return true;
                }
                if (labelX >= 0 && UiTheme.inside(mx, my, labelX, y + 5, 14, 14)) {
                    TargetEntry entry = ensureBlockEntry(row);
                    entry.label = !entry.label;
                    OreVisionConfig.markDirty();
                    BlockScanner.requestImmediateRescan();
                    return true;
                }
                if (UiTheme.inside(mx, my, toggleX - 4, y, 22, ROW_HEIGHT) || button == InputConstants.MOUSE_BUTTON_LEFT) {
                    TargetEntry entry = ensureBlockEntry(row);
                    entry.enabled = !entry.enabled;
                    OreVisionConfig.markDirty();
                    BlockScanner.requestImmediateRescan();
                    return true;
                }
            }
            y += ROW_STEP;
        }
        return false;
    }

    private TargetEntry ensureBlockEntry(BlockRow row) {
        if (row.category == EspCategory.BLOCKS && !row.tracked) {
            row.tracked = true;
            return OreVisionConfig.getOrCreateTrackedBlock(row.id);
        }
        return OreVisionConfig.mapFor(row.category).computeIfAbsent(row.id,
                k -> new TargetEntry(false, ColorUtil.defaultBlockColor(k, row.block)));
    }

    private void openBlockEditor(BlockRow row) {
        TargetEntry entry = ensureBlockEntry(row);
        int defColor = ColorUtil.defaultBlockColor(row.id, row.block);
        StyleEditorScreen.RemoveCallback removeCb = activeTab == Tab.BLOCKS
                ? () -> {
            OreVisionConfig.removeTrackedBlock(row.id);
            BlockScanner.requestImmediateRescan();
            rebuildRows();
        }
                : null;
        ClientCompat.setScreen(minecraft, new StyleEditorScreen(
                this, row.displayName, row.id.toString(), row.icon,
                entry.color, defColor, true, true,
                entry.enabled, entry.tracer, entry.label, entry.styleOverride,
                (color, en, tr, lb, style) -> {
                    entry.color = color;
                    entry.enabled = en;
                    entry.tracer = tr;
                    entry.label = lb;
                    entry.styleOverride = style;
                    BlockScanner.requestImmediateRescan();
                },
                removeCb
        ));
    }

    private boolean clickEntityRow(double mx, double my, int button) {
        int y = listTop - (int) scrollOffset;
        int rowW = listRight - listLeft;

        for (EntityRow row : entityRows) {
            if (y + ROW_HEIGHT >= listTop && y <= listBottom && UiTheme.inside(mx, my, listLeft, y, rowW, ROW_HEIGHT)) {
                TargetEntry entry = OreVisionConfig.getEntity(row.id);
                if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    openEntityEditor(row, entry);
                    return true;
                }
                int rx = listLeft + rowW - 8;
                rx -= 12;
                rx -= 19;
                int swatchX = rx;
                int labelX = -1, tracerX = -1;
                if (rowW >= 245) {
                    rx -= 18;
                    labelX = rx;
                    rx -= 17;
                    tracerX = rx;
                }
                if (UiTheme.inside(mx, my, swatchX, y + 6, 13, 12)) {
                    openEntityEditor(row, entry);
                    return true;
                }
                if (tracerX >= 0 && UiTheme.inside(mx, my, tracerX, y + 5, 14, 14)) {
                    entry.tracer = !entry.tracer;
                    OreVisionConfig.markDirty();
                    return true;
                }
                if (labelX >= 0 && UiTheme.inside(mx, my, labelX, y + 5, 14, 14)) {
                    entry.label = !entry.label;
                    OreVisionConfig.markDirty();
                    return true;
                }
                entry.enabled = !entry.enabled;
                OreVisionConfig.markDirty();
                return true;
            }
            y += ROW_STEP;
        }
        return false;
    }

    private void openEntityEditor(EntityRow row, TargetEntry entry) {
        ClientCompat.setScreen(minecraft, new StyleEditorScreen(
                this, row.displayName, row.id.toString(), row.icon,
                entry.color, ColorUtil.defaultEntityColor(row.type),
                true, true, entry.enabled, entry.tracer, entry.label, entry.styleOverride,
                (color, en, tr, lb, style) -> {
                    entry.color = color;
                    entry.enabled = en;
                    entry.tracer = tr;
                    entry.label = lb;
                    entry.styleOverride = style;
                },
                null
        ));
    }

    private boolean clickPlayersTab(double mx, double my, int button) {
        ModSettings s = OreVisionConfig.settings();
        int rowW = listRight - listLeft;
        int y = listTop - (int) scrollOffset;

        int colW = Math.max(70, (rowW - 20) / 4);
        int oy1 = y + 7;
        if (UiTheme.inside(mx, my, listLeft + 8, oy1, colW - 4, 15)) { s.playerShowSelf = !s.playerShowSelf; OreVisionConfig.markDirty(); return true; }
        if (UiTheme.inside(mx, my, listLeft + 8 + colW, oy1, colW - 4, 15)) { s.playerShowHealth = !s.playerShowHealth; OreVisionConfig.markDirty(); return true; }
        if (UiTheme.inside(mx, my, listLeft + 8 + colW * 2, oy1, colW - 4, 15)) { s.playerShowArmor = !s.playerShowArmor; OreVisionConfig.markDirty(); return true; }
        if (UiTheme.inside(mx, my, listLeft + 8 + colW * 3, oy1, colW - 4, 15)) { s.playerShowInvisible = !s.playerShowInvisible; OreVisionConfig.markDirty(); return true; }

        int oy2 = y + 26;
        if (UiTheme.inside(mx, my, listLeft + 8, oy2, colW - 4, 15)) { s.playerTracers = !s.playerTracers; OreVisionConfig.markDirty(); return true; }
        if (UiTheme.inside(mx, my, listLeft + 8 + colW, oy2, colW - 4, 15)) { s.playerLabels = !s.playerLabels; OreVisionConfig.markDirty(); return true; }
        if (UiTheme.inside(mx, my, listLeft + 8 + colW * 2, oy2, colW - 4, 15)) { s.playerUseSneakColor = !s.playerUseSneakColor; OreVisionConfig.markDirty(); return true; }
        if (UiTheme.inside(mx, my, listLeft + 8 + colW * 3, oy2, colW - 4, 15)) { s.playerSkeleton = !s.playerSkeleton; OreVisionConfig.markDirty(); return true; }

        int oy3 = y + 46;
        int halfW = Math.max(100, (rowW - 20) / 2);
        if (UiTheme.inside(mx, my, listLeft + 8, oy3, halfW - 4, 15)) {
            s.playerBoxMode = button == InputConstants.MOUSE_BUTTON_RIGHT ? s.playerBoxMode.prev() : s.playerBoxMode.next();
            OreVisionConfig.markDirty();
            return true;
        }
        int modeX = listLeft + 8 + halfW;
        if (UiTheme.inside(mx, my, modeX, oy3, halfW - 4, 15)) {
            s.playerColorMode = button == InputConstants.MOUSE_BUTTON_RIGHT ? s.playerColorMode.next().next() : s.playerColorMode.next();
            OreVisionConfig.markDirty();
            return true;
        }

        int oy4 = y + 67;
        int sx = listLeft + 10 + font.width("Default") + 5;
        if (UiTheme.inside(mx, my, sx, oy4, 14, 13)) {
            openGlobalColorEditor("Default Player Color", s.playerDefaultColor, 0xFFFF4D6D, c -> s.playerDefaultColor = c);
            return true;
        }
        sx += 24 + font.width("Friend") + 5;
        if (UiTheme.inside(mx, my, sx, oy4, 14, 13)) {
            openGlobalColorEditor("Friend Color", s.playerFriendColor, 0xFF38BDF8, c -> s.playerFriendColor = c);
            return true;
        }
        sx += 24 + font.width("Sneak") + 5;
        if (UiTheme.inside(mx, my, sx, oy4, 14, 13)) {
            openGlobalColorEditor("Sneaking Player Color", s.playerSneakColor, 0xFFFFC857, c -> s.playerSneakColor = c);
            return true;
        }
        if (rowW >= 260) {
            int sw = 74;
            int specX = listLeft + rowW - sw - 6;
            if (UiTheme.inside(mx, my, specX, oy4 - 1, sw, 15)) {
                s.spectatorWarningEnabled = !s.spectatorWarningEnabled;
                OreVisionConfig.markDirty();
                return true;
            }
        }

        y += 112;
        for (PlayerRow pr : playerRows) {
            if (UiTheme.inside(mx, my, listLeft, y, rowW, ROW_HEIGHT)) {
                PlayerEntry entry = OreVisionConfig.getOrCreatePlayer(pr.username);
                if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    openPlayerEditor(pr, entry);
                    return true;
                }
                int rx = listLeft + rowW - 8;
                rx -= 12;
                int toggleX = rx;
                rx -= 19;
                int swatchX = rx;
                rx -= 18;
                int tracerX = rx;
                rx -= 19;
                int friendX = rx;
                int removeX = -1;
                if (!pr.online) {
                    rx -= 17;
                    removeX = rx;
                }

                if (removeX >= 0 && UiTheme.inside(mx, my, removeX, y + 5, 14, 14)) {
                    OreVisionConfig.players().remove(pr.username.toLowerCase(Locale.ROOT));
                    OreVisionConfig.markDirty();
                    rebuildRows();
                    return true;
                }
                if (UiTheme.inside(mx, my, friendX, y + 5, 16, 14)) {
                    entry.friend = !entry.friend;
                    OreVisionConfig.markDirty();
                    return true;
                }
                if (UiTheme.inside(mx, my, tracerX, y + 5, 14, 14)) {
                    entry.tracer = !entry.tracer;
                    OreVisionConfig.markDirty();
                    return true;
                }
                if (UiTheme.inside(mx, my, swatchX, y + 6, 13, 12)) {
                    openPlayerEditor(pr, entry);
                    return true;
                }
                if (UiTheme.inside(mx, my, toggleX - 4, y, 22, ROW_HEIGHT) || button == InputConstants.MOUSE_BUTTON_LEFT) {
                    entry.enabled = !entry.enabled;
                    OreVisionConfig.markDirty();
                    return true;
                }
            }
            y += ROW_STEP;
        }
        return false;
    }

    private void openGlobalColorEditor(String label, int current, int def, java.util.function.IntConsumer setter) {
        ClientCompat.setScreen(minecraft, new StyleEditorScreen(
                this, label, "Global Player ESP Color", null,
                current, def, false, false, true, false, false, null,
                (color, en, tr, lb, style) -> setter.accept(color),
                null
        ));
    }

    private void openPlayerEditor(PlayerRow pr, PlayerEntry entry) {
        ModSettings s = OreVisionConfig.settings();
        int initial = entry.color != 0 ? entry.color : (entry.friend ? s.playerFriendColor : s.playerDefaultColor);
        ClientCompat.setScreen(minecraft, new StyleEditorScreen(
                this, pr.username, entry.friend ? "Friend Player" : "Player Rule", null,
                initial, entry.friend ? s.playerFriendColor : s.playerDefaultColor,
                true, false, entry.enabled, entry.tracer, entry.label, null,
                (color, en, tr, lb, style) -> {
                    entry.color = color;
                    entry.enabled = en;
                    entry.tracer = tr;
                    entry.label = lb;
                },
                () -> {
                    OreVisionConfig.players().remove(pr.username.toLowerCase(Locale.ROOT));
                    rebuildRows();
                }
        ));
    }

    private boolean clickSettingsTab(double mx, double my, int button) {
        ModSettings s = OreVisionConfig.settings();
        int rowW = listRight - listLeft;
        int y = listTop - (int) scrollOffset;

        for (SettingItem item : settingItems) {
            int h = item.kind == SettingKind.HEADER ? 20 : ROW_STEP;
            if (item.kind != SettingKind.HEADER && UiTheme.inside(mx, my, listLeft, y, rowW, ROW_HEIGHT)) {
                switch (item.kind) {
                    case SLIDER -> {
                        int valW = 42;
                        int valX = listLeft + rowW - valW - 8;
                        int trackW = Mth.clamp(rowW / 3, 64, 140);
                        int trackX = valX - trackW - 8;
                        draggingSlider = item.sliderId;
                        dragSliderX = trackX;
                        dragSliderW = trackW;
                        applySliderDrag(mx);
                        return true;
                    }
                    case TOGGLE_BRIGHTNESS -> { s.brightnessEnabled = !s.brightnessEnabled; OreVisionConfig.markDirty(); return true; }
                    case RENDER_MODE -> {
                        BoxRenderMode[] vals = BoxRenderMode.values();
                        s.renderMode = button == InputConstants.MOUSE_BUTTON_RIGHT ? vals[(s.renderMode.ordinal() + vals.length - 1) % vals.length] : s.renderMode.next();
                        OreVisionConfig.markDirty();
                        return true;
                    }
                    case DEPTH_MODE -> { s.depthMode = s.depthMode.next(); OreVisionConfig.markDirty(); return true; }
                    case TRACER_ORIGIN -> { s.tracerOrigin = s.tracerOrigin.next(); OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_BLOCK_TRACERS -> { s.tracersEnabled = !s.tracersEnabled; OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_STORAGE_TRACERS -> { s.storageTracers = !s.storageTracers; OreVisionConfig.markDirty(); BlockScanner.requestImmediateRescan(); return true; }
                    case TOGGLE_ENTITY_TRACERS -> { s.entityTracers = !s.entityTracers; OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_PLAYER_TRACERS -> { s.playerTracers = !s.playerTracers; OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_LABELS -> { s.labelsEnabled = !s.labelsEnabled; OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_DISTANCE -> { s.showDistance = !s.showDistance; OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_STORAGE_LABELS -> { s.storageLabels = !s.storageLabels; OreVisionConfig.markDirty(); BlockScanner.requestImmediateRescan(); return true; }
                    case TOGGLE_ENTITY_LABELS -> { s.entityLabels = !s.entityLabels; OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_ENTITY_HEALTH -> { s.entityShowHealth = !s.entityShowHealth; OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_SPECTATOR_WARNING -> { s.spectatorWarningEnabled = !s.spectatorWarningEnabled; OreVisionConfig.markDirty(); return true; }
                    case TOGGLE_HUD -> { s.hudEnabled = !s.hudEnabled; OreVisionConfig.markDirty(); return true; }
                    case HUD_STYLE -> {
                        HudStyle cur = s.hudStyle != null ? s.hudStyle : HudStyle.CARD;
                        s.hudStyle = button == InputConstants.MOUSE_BUTTON_RIGHT ? cur.prev() : cur.next();
                        OreVisionConfig.markDirty();
                        return true;
                    }
                    case PROFILES -> {
                        String[] names = {"Default", "Mining", "Storage", "PvP"};
                        String[] ids = {"default", "mining", "storage", "pvp"};
                        int bx = listLeft + rowW - 6;
                        for (int i = names.length - 1; i >= 0; i--) {
                            int bw = font.width(names[i]) + 12;
                            bx -= bw;
                            if (UiTheme.inside(mx, my, bx, y + 4, bw, 16)) {
                                OreVisionConfig.applyProfile(ids[i]);
                                BlockScanner.requestImmediateRescan();
                                return true;
                            }
                            bx -= 3;
                        }
                    }
                    case CONFIG_ACTIONS -> {
                        int bx = listLeft + rowW - 6;
                        bx -= 80;
                        if (UiTheme.inside(mx, my, bx, y + 4, 80, 16)) {
                            OreVisionConfig.resetAllSettings();
                            BlockScanner.requestImmediateRescan();
                            return true;
                        }
                        bx -= 80;
                        if (UiTheme.inside(mx, my, bx, y + 4, 76, 16)) {
                            //? if >=26.3 {
                            /*com.mojang.blaze3d.Blaze3D.openPath(OreVisionConfig.getConfigDir());
                            *///?} else {
                            Util.getPlatform().openPath(OreVisionConfig.getConfigDir());
                            //?}
                            return true;
                        }
                    }
                    case KILL_MOD -> {
                        OreVisionConfig.killModAndDeleteConfig(minecraft);
                        return true;
                    }
                    default -> {
                    }
                }
            }
            y += h;
        }
        return false;
    }

    private double sliderNorm(SliderId id, ModSettings s) {
        return switch (id) {
            case BRIGHTNESS -> s.brightnessLevel;
            case SCAN_RADIUS -> (s.scanRadius - 8) / 88.0;
            case STORAGE_RADIUS -> (s.storageRadius - 8) / 120.0;
            case ENTITY_RANGE -> (s.entityRange - 16) / 240.0;
            case SPECTATOR_RANGE -> (s.spectatorRange - 8) / 248.0;
            case MIN_Y -> (s.minY + 64) / 384.0;
            case MAX_Y -> (s.maxY + 64) / 384.0;
            case MAX_BLOCKS -> (s.maxRenderedBlocks - 500) / 19500.0;
            case SCAN_INTERVAL -> (s.scanIntervalMs - 200) / 2300.0;
            case LINE_WIDTH -> (s.lineWidth - 1.0) / 5.0;
            case FILL_OPACITY -> s.fillOpacity;
            case OUTLINE_OPACITY -> s.outlineOpacity;
            case LABEL_SCALE -> (s.labelScale - 0.5) / 1.5;
        };
    }

    private String sliderText(SliderId id, ModSettings s) {
        return switch (id) {
            case BRIGHTNESS -> Math.round(s.brightnessLevel * 100) + "%";
            case SCAN_RADIUS -> s.scanRadius + "m";
            case STORAGE_RADIUS -> s.storageRadius + "m";
            case ENTITY_RANGE -> s.entityRange + "m";
            case SPECTATOR_RANGE -> s.spectatorRange + "m";
            case MIN_Y -> String.valueOf(s.minY);
            case MAX_Y -> String.valueOf(s.maxY);
            case MAX_BLOCKS -> String.valueOf(s.maxRenderedBlocks);
            case SCAN_INTERVAL -> s.scanIntervalMs + "ms";
            case LINE_WIDTH -> String.format("%.1fpx", s.lineWidth);
            case FILL_OPACITY -> Math.round(s.fillOpacity * 100) + "%";
            case OUTLINE_OPACITY -> Math.round(s.outlineOpacity * 100) + "%";
            case LABEL_SCALE -> String.format("%.2fx", s.labelScale);
        };
    }

    private void applySliderDrag(double mx) {
        if (draggingSlider == null) return;
        double t = Mth.clamp((mx - dragSliderX) / Math.max(1.0, dragSliderW), 0.0, 1.0);
        ModSettings s = OreVisionConfig.settings();
        switch (draggingSlider) {
            case BRIGHTNESS -> {
                s.brightnessLevel = (float) t;
                if (s.brightnessLevel > 0.01f && !s.brightnessEnabled) {
                    s.brightnessEnabled = true;
                }
            }
            case SCAN_RADIUS -> s.scanRadius = (int) Math.round(8 + t * 88);
            case STORAGE_RADIUS -> s.storageRadius = (int) Math.round(8 + t * 120);
            case ENTITY_RANGE -> s.entityRange = (int) Math.round(16 + t * 240);
            case SPECTATOR_RANGE -> s.spectatorRange = (int) Math.round(8 + t * 248);
            case MIN_Y -> s.minY = Math.min(s.maxY, (int) Math.round(-64 + t * 384));
            case MAX_Y -> s.maxY = Math.max(s.minY, (int) Math.round(-64 + t * 384));
            case MAX_BLOCKS -> s.maxRenderedBlocks = Math.round((float) (500 + t * 19500) / 250f) * 250;
            case SCAN_INTERVAL -> s.scanIntervalMs = Math.round((float) (200 + t * 2300) / 50f) * 50;
            case LINE_WIDTH -> s.lineWidth = Math.round((float) (1.0 + t * 5.0) * 2f) / 2f;
            case FILL_OPACITY -> s.fillOpacity = (float) t;
            case OUTLINE_OPACITY -> s.outlineOpacity = (float) t;
            case LABEL_SCALE -> s.labelScale = (float) (0.5 + t * 1.5);
        }
        s.clampAll();
        OreVisionConfig.markDirty();
        BlockScanner.requestImmediateRescan();
    }

    private void scrollFromMouseY(double my) {
        int viewH = Math.max(1, listBottom - listTop);
        int maxScroll = Math.max(0, contentTotalHeight - viewH);
        if (maxScroll <= 0) {
            scrollOffset = 0.0;
            return;
        }
        double ratio = viewH / (double) contentTotalHeight;
        int thumbH = Math.max(18, (int) Math.round(viewH * ratio));
        double trackSpace = Math.max(1, viewH - thumbH);
        double pos = Mth.clamp((my - scrollbarGrabOffset - listTop) / trackSpace, 0.0, 1.0);
        scrollOffset = pos * maxScroll;
    }

    private static String keyName(net.minecraft.client.KeyMapping mapping, String fallback) {
        return mapping != null ? mapping.getTranslatedKeyMessage().getString() : fallback;
    }

    //? if >=26.1 {
    /*@Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingScrollbar) {
            scrollFromMouseY(event.y());
            return true;
        }
        if (draggingSlider != null) {
            applySliderDrag(event.x());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingScrollbar || draggingSlider != null) {
            draggingScrollbar = false;
            draggingSlider = null;
            OreVisionConfig.flushIfDirty(true);
            return true;
        }
        return super.mouseReleased(event);
    }
    *///?} else {
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar) {
            scrollFromMouseY(mouseY);
            return true;
        }
        if (draggingSlider != null) {
            applySliderDrag(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingScrollbar || draggingSlider != null) {
            draggingScrollbar = false;
            draggingSlider = null;
            OreVisionConfig.flushIfDirty(true);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
    //?}

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrollOffset -= scrollY * 24.0;
        clampScroll();
        return true;
    }

    //? if >=26.1 {
    /*@Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            if (searchBox != null && searchBox.isFocused() && !searchBox.getValue().isEmpty()) {
                searchBox.setValue("");
                lastSearch = "";
                rebuildRows();
                return true;
            }
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
    *///?} else {
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) {
            if (searchBox != null && searchBox.isFocused() && !searchBox.getValue().isEmpty()) {
                searchBox.setValue("");
                lastSearch = "";
                rebuildRows();
                return true;
            }
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    //?}

    @Override
    public void onClose() {
        OreVisionConfig.flushIfDirty(true);
        if (minecraft != null) {
            ClientCompat.setScreen(minecraft, parent);
        }
    }

    private static final class BlockRow {
        final ResourceLocation id;
        final Block block;
        final ItemStack icon;
        final String displayName;
        final String badge;
        final EspCategory category;
        boolean tracked;

        BlockRow(ResourceLocation id, Block block, ItemStack icon, String displayName, String badge, EspCategory category, boolean tracked) {
            this.id = id;
            this.block = block;
            this.icon = icon;
            this.displayName = displayName;
            this.badge = badge;
            this.category = category;
            this.tracked = tracked;
        }
    }

    private record EntityRow(ResourceLocation id, EntityType<?> type, ItemStack icon, String displayName, EntityClassifier.Group group) {
    }

    private record PlayerRow(String username, AbstractClientPlayer player, boolean online, double distance, float hp, float maxHp) {
    }

    private enum SettingKind {
        HEADER, SLIDER,
        TOGGLE_BRIGHTNESS,
        RENDER_MODE, DEPTH_MODE, TRACER_ORIGIN,
        TOGGLE_BLOCK_TRACERS, TOGGLE_STORAGE_TRACERS, TOGGLE_ENTITY_TRACERS, TOGGLE_PLAYER_TRACERS,
        TOGGLE_LABELS, TOGGLE_DISTANCE, TOGGLE_STORAGE_LABELS, TOGGLE_ENTITY_LABELS, TOGGLE_ENTITY_HEALTH,
        TOGGLE_SPECTATOR_WARNING,
        TOGGLE_HUD, HUD_STYLE, PROFILES, CONFIG_ACTIONS, KILL_MOD, KEYBIND_INFO
    }

    private record SettingItem(SettingKind kind, String label, SliderId sliderId, String description, String impact) {
        static SettingItem header(String title) {
            return new SettingItem(SettingKind.HEADER, title, null, "", null);
        }

        static SettingItem toggle(SettingKind kind, String label, String description, String impact) {
            return new SettingItem(kind, label, null, description, impact);
        }

        static SettingItem cycle(SettingKind kind, String label, String description, String impact) {
            return new SettingItem(kind, label, null, description, impact);
        }

        static SettingItem slider(String label, SliderId id, String description, String impact) {
            return new SettingItem(SettingKind.SLIDER, label, id, description, impact);
        }
    }

    private record InspectorInfo(
            String title,
            String subtitle,
            ItemStack icon,
            int swatchColor,
            String status,
            String body,
            String impact,
            String hint,
            int accent
    ) {
        static InspectorInfo simple(String title, String body, int accent, String hint) {
            return new InspectorInfo(title, "Action", ItemStack.EMPTY, 0, null, body, null, hint, accent);
        }
    }
}
