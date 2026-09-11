package me.steven.indrev.datagen.generators

import com.google.gson.JsonObject
import me.steven.indrev.datagen.DataGenerator
import me.steven.indrev.datagen.JsonFactory
import net.minecraft.world.level.block.Block
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.item.Items
import net.minecraft.world.level.storage.loot.LootDataManager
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
import net.minecraft.advancements.critereon.MinMaxBounds
import net.minecraft.advancements.critereon.EnchantmentPredicate
import net.minecraft.advancements.critereon.ItemPredicate
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.core.Registry
import java.io.File

class LootTableGenerator(val root: File, namespace: String, fallback: (Block) -> JsonFactory<Block>)
    : DataGenerator<Block, JsonObject?>(File(root, "loot_tables/blocks"), namespace, fallback) {

    override fun generate(): Int {
        var count = 0
        BuiltInRegistries.BLOCK.keySet().filter { id -> id.namespace == namespace }.forEach {
            val block = BuiltInRegistries.BLOCK.get(it)
            if (block.asItem() != null && block.asItem() != Items.AIR && generate(it, block)) {
                count++
            }
        }
        return count
    }

    companion object {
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
                    val blockId = BuiltInRegistries.BLOCK.getKey(block)
                    val rawOreId = "raw_${blockId.path.replace("deepslate_", "").replace("_ore", "")}"
                    val rawOre = BuiltInRegistries.ITEM.get(ResourceLocation(blockId.namespace, rawOreId))
                    val lootTable = LootTable.lootTable()
                        .withPool(
                            LootPool.lootPool()
                                .setBonusRolls(ConstantValue.exactly(0f))
                                .setRolls(ConstantValue.exactly(1f))
                                .add(
                                    AlternativesEntry.alternatives(
                                        LootItem.lootTableItem(block)
                                            .`when`(
                                                MatchTool.toolMatches(
                                                    ItemPredicate.Builder.item().hasEnchantment(
                                                        EnchantmentPredicate(
                                                            Enchantments.SILK_TOUCH,
                                                            MinMaxBounds.Ints.atLeast(1)
                                                        )
                                                    )
                                                )
                                            ),
                                        LootItem.lootTableItem(rawOre)
                                            .apply(ApplyBonusCount.addOreBonusCount(Enchantments.BLOCK_FORTUNE))
                                            .apply(ApplyExplosionDecay.explosionDecay())
                                    )
                                )
                        )


                        .setParamSet(LootContextParamSets.BLOCK)
                        .build()
                    return null//LootManager.toJson(lootTable).asJsonObject
                }
            }
        }
    }
}