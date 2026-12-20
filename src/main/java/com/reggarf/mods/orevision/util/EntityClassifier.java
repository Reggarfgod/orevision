package com.reggarf.mods.orevision.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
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
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        String path = id != null ? id.getPath() : "";
        if (path.equals("item") || path.equals("experience_orb")) {
            return Group.ITEM;
        }
        if (path.endsWith("_boat")
                || path.endsWith("_raft")
                || path.equals("boat")
                || path.equals("chest_boat")
                || path.endsWith("minecart")) {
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
        if (ClientCompat.isPlayerEntity(type)) return false;
        Group g = classify(type);
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        String path = id != null ? id.getPath() : "";
        return g == Group.HOSTILE
                || path.equals("item")
                || path.equals("chest_minecart")
                || path.endsWith("chest_boat")
                || path.endsWith("chest_raft")
                || path.equals("villager");
    }
}
