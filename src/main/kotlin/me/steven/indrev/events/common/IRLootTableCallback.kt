package me.steven.indrev.events.common

import me.steven.indrev.registry.IRItemRegistry
import net.fabricmc.fabric.api.loot.v3.LootTableEvents
import net.fabricmc.fabric.api.loot.v3.LootTableSource
import net.minecraft.core.HolderLookup
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.storage.loot.LootPool
import net.minecraft.world.level.storage.loot.LootTable
import net.minecraft.world.level.storage.loot.entries.LootItem
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue

object IRLootTableCallback : LootTableEvents.Modify {

    override fun modifyLootTable(
        key: ResourceKey<LootTable>,
        tableBuilder: LootTable.Builder,
        source: LootTableSource,
        registries: HolderLookup.Provider
    ) {
        val chance = when (key.identifier()) {
            abandonedMineshaft, simpleDungeon -> 0.3f
            buriedTreasure -> 0.4f
            woodlandMansion -> 0.5f
            endCityTreasure -> 0.6f
            else -> return
        }
        val builder = LootPool.lootPool()
        builder.setRolls(ConstantValue.exactly(1f))
        colorModules.forEach { builder.add(LootItem.lootTableItem(it)) }
        builder.`when`(LootItemRandomChanceCondition.randomChance(chance))
        tableBuilder.pool(builder.build())
    }

    private val abandonedMineshaft = Identifier.parse("chests/abandoned_mineshaft")
    private val buriedTreasure = Identifier.parse("chests/buried_treasure")
    private val simpleDungeon = Identifier.parse("chests/simple_dungeon")
    private val woodlandMansion = Identifier.parse("chests/woodland_mansion")
    private val endCityTreasure = Identifier.parse("chests/end_city_treasure")
    private val colorModules = arrayOf(
        IRItemRegistry.PINK_MODULE_ITEM,
        IRItemRegistry.RED_MODULE_ITEM,
        IRItemRegistry.PURPLE_MODULE_ITEM,
        IRItemRegistry.BLUE_MODULE_ITEM,
        IRItemRegistry.CYAN_MODULE_ITEM,
        IRItemRegistry.GREEN_MODULE_ITEM,
        IRItemRegistry.YELLOW_MODULE_ITEM,
        IRItemRegistry.ORANGE_MODULE_ITEM,
        IRItemRegistry.BLUE_MODULE_ITEM,
        IRItemRegistry.BLACK_MODULE_ITEM,
        IRItemRegistry.BROWN_MODULE_ITEM
    )
}
