plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.21.1-neoforge"

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    properties {
        tags(version, loader)
    }

    constants {
        match(loader, "fabric", "neoforge")
    }

    swaps["mod_version"] = "\"${properties["mod.version"]}\";"
    swaps["minecraft"] = "\"${current.version}\";"
    constants["release"] = properties["mod.id"] != "template"
    targets["fapi"] = properties.getOrNull("deps.fabric_api") ?: "0"

    replacements {
        string(current.parsed >= "26.1") {
            replace("ResourceLocation", "Identifier")
            replace("net.minecraft.Util", "net.minecraft.util.Util")
            replace("GuiGraphics", "GuiGraphicsExtractor")
            replace(".drawString(", ".text(")
            replace(".drawCenteredString(", ".centeredText(")
            replace(".renderItem(", ".item(")
            replace(".getGameProfile().getName()", ".getGameProfile().name()")
            replace("BuiltInRegistries.BLOCK.get(", "BuiltInRegistries.BLOCK.getValue(")
            replace("BuiltInRegistries.ITEM.get(", "BuiltInRegistries.ITEM.getValue(")
            replace("BuiltInRegistries.ENTITY_TYPE.get(", "BuiltInRegistries.ENTITY_TYPE.getValue(")
        }
    }
}
