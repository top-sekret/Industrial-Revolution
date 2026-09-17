package me.steven.indrev.datagen.generators

import com.google.gson.JsonObject
import me.steven.indrev.datagen.DataGenerator
import me.steven.indrev.datagen.JsonFactory
import net.minecraft.world.level.block.Block
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.item.Items
import net.minecraft.world.level.storage.loot.LootPool
import net.minecraft.world.level.storage.loot.LootTable
import net.minecraft.world.level.storage.loot.predicates.MatchTool
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry
import net.minecraft.world.level.storage.loot.entries.LootItem
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount
import net.minecraft.world.level.storage.loot.functions.ApplyExplosionDecay
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue
import net.minecraft.advancements.predicates.MinMaxBounds
import net.minecraft.advancements.predicates.EnchantmentPredicate
import net.minecraft.advancements.predicates.ItemPredicate
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.core.Registry
import net.minecraft.core.component.predicates.DataComponentPredicate
import net.minecraft.core.component.predicates.EnchantmentsPredicate
import net.minecraft.advancements.predicates.DataComponentMatchers
import java.io.File

class LootTableGenerator(val root: File, namespace: String, fallback: (Block) -> JsonFactory<Block>)
    : DataGenerator<Block, JsonObject?>(File(root, "loot_table/blocks"), namespace, fallback) {


    override fun generate(): Int {
        var count = 0
        BuiltInRegistries.BLOCK.keySet().filter { id -> id.namespace == namespace }.forEach {
            val block = BuiltInRegistries.BLOCK.get(it).orElseThrow().value()
            if (block.asItem() != Items.AIR && generate(it, block)) {
                count++
            }
        }
        return count
    }

    companion object {
        val ENCHANTMENTS_TYPE: DataComponentPredicate.Type<EnchantmentsPredicate.Enchantments> =
            object : DataComponentPredicate.TypeBase<EnchantmentsPredicate.Enchantments>(EnchantmentsPredicate.Enchantments.CODEC) {}

        val SELF_DROP: (Block) -> JsonFactory<Block> = { block ->
            object : JsonFactory<Block> {
                override fun generate(): JsonObject? {
                    val lootTable = LootTable.lootTable()
                        .withPool(
                            LootPool.lootPool().setRolls(ConstantValue.exactly(1f)).add(LootItem.lootTableItem(block))
                                .`when`(ExplosionCondition.survivesExplosion())
                        )
                        .setParamSet(LootContextParamSets.BLOCK)
                        .build()
                    return null //LootManager.toJson(lootTable).asJsonObject
                }

            }
        }

        val ORE_DROP: (Block) -> JsonFactory<Block> = { block ->
            object : JsonFactory<Block> {
                override fun generate(): JsonObject? {
                    // TODO re-implement silk-touch-aware ore drops with the 26.2 loot DSL
                    return null
                }
            }
        }
    }
}