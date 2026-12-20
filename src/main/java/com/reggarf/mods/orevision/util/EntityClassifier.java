package com.reggarf.mods.orevision.util;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class EntityClassifier {

    public enum Group {
        ALL("All"),
        HOSTILE("Hostile"),
        PASSIVE("Passive"),
        ITEM("Items"),
        VEHICLE("Vehicles"),
        MISC("Misc"),
        TRACKED("Tracked");

        private final String label;

        Group(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private EntityClassifier() {
    }

    public static Group classify(EntityType<?> type) {
        if (type == EntityType.ITEM || type == EntityType.EXPERIENCE_ORB) {
            return Group.ITEM;
        }
        if (type == EntityType.BOAT
                || type == EntityType.CHEST_BOAT
                || type == EntityType.MINECART
                || type == EntityType.CHEST_MINECART
                || type == EntityType.FURNACE_MINECART
                || type == EntityType.HOPPER_MINECART
                || type == EntityType.TNT_MINECART
                || type == EntityType.SPAWNER_MINECART
                || type == EntityType.COMMAND_BLOCK_MINECART) {
            return Group.VEHICLE;
        }
        MobCategory cat = type.getCategory();
        if (cat == MobCategory.MONSTER) {
            return Group.HOSTILE;
        }
        if (cat == MobCategory.CREATURE
                || cat == MobCategory.AMBIENT
                || cat == MobCategory.AXOLOTLS
                || cat == MobCategory.WATER_CREATURE
                || cat == MobCategory.WATER_AMBIENT
                || cat == MobCategory.UNDERGROUND_WATER_CREATURE) {
            return Group.PASSIVE;
        }
        return Group.MISC;
    }

    public static boolean isDefaultEnabled(EntityType<?> type) {
        if (type == EntityType.PLAYER) return false;
        Group g = classify(type);
        return g == Group.HOSTILE
                || type == EntityType.ITEM
                || type == EntityType.CHEST_MINECART
                || type == EntityType.CHEST_BOAT
                || type == EntityType.VILLAGER;
    }
}
