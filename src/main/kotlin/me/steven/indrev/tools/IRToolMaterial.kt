package me.steven.indrev.tools

import me.steven.indrev.utils.identifier
import net.minecraft.core.registries.Registries
import net.minecraft.tags.BlockTags
import net.minecraft.world.item.Item
import net.minecraft.world.item.ToolMaterial
import net.minecraft.tags.TagKey

enum class IRToolMaterial(val material: ToolMaterial) {
    TIN(ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 200, 4.0f, 1.0f, 14, repairTag("tin"))),
    COPPER(ToolMaterial(BlockTags.INCORRECT_FOR_COPPER_TOOL, 300, 4.5f, 1.0f, 14, repairTag("copper"))),
    STEEL(ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 600, 4.5f, 2.0f, 14, repairTag("steel"))),
    LEAD(ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 900, 3.0f, 2.0f, 8, repairTag("lead"))),
    BRONZE(ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 500, 3.5f, 2.5f, 12, repairTag("bronze"))),
    SILVER(ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 500, 5.0f, 1.0f, 24, repairTag("silver")));
}

private fun repairTag(name: String): TagKey<Item> = TagKey.create(Registries.ITEM, identifier("tool_materials/$name"))
