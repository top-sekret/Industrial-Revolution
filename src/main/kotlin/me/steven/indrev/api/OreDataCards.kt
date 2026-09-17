package me.steven.indrev.api

import me.steven.indrev.config.IRConfig
import me.steven.indrev.registry.IRItemRegistry
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.resources.Identifier
import net.minecraft.util.RandomSource
import kotlin.math.pow

object OreDataCards {

    const val MAX_SIZE = 2048
    const val MAX_RICNHESS = 1.0
    const val MAX_PER_CYCLE = 8

    val INVALID_DATA = Data(emptyList(), mutableMapOf(), -1.0, -1, -1, -1, -1, -1)

    fun isAllowed(stack: ItemStack): Boolean {
        return IRConfig.miningRigConfig.allowedTags.any { stack.`is`(TagKey.create(Registries.ITEM, Identifier.parse(it.key))) }
    }

    fun getCost(stack: ItemStack): Int {
        return IRConfig.miningRigConfig.allowedTags.firstNotNullOfOrNull { if (stack.`is`(TagKey.create(Registries.ITEM, Identifier.parse(it.key)))) it.value else null } ?: 0
    }

    fun readNbt(stack: ItemStack): Data? {
        if (!stack.`is`(IRItemRegistry.ORE_DATA_CARD)) return null
        val nbt = stack.get(me.steven.indrev.components.IRDataComponents.CARD_DATA) ?: return null

        val entries = mutableListOf<OreEntry>()
        for (element in nbt.getList("Entries").orElseGet { ListTag() }) {
            val entryNbt = element as CompoundTag
            val itemId = entryNbt.getString("ItemId").orElse("")
            val item = BuiltInRegistries.ITEM.get(Identifier.parse(itemId)).orElse(null)?.value()
            if (item == null) {
                return INVALID_DATA
            }
            entries.add(OreEntry(item, entryNbt.getInt("Count").orElse(0)))
        }

        val modifiers = mutableMapOf<Modifier, Int>()
        for (element in nbt.getList("ModifiersUsed").orElseGet { ListTag() }) {
            val modifierNbt = element as CompoundTag
            val modifierId = modifierNbt.getInt("Modifier").orElse(0)
            val level = modifierNbt.getInt("Level").orElse(0)
            modifiers[Modifier.entries[modifierId]] = level
        }

        val richness = nbt.getDouble("Richness").orElse(0.0)
        val size = nbt.getInt("Size").orElse(0)
        val used = nbt.getInt("Used").orElse(0)
        val speed = nbt.getInt("Speed").orElse(0)
        val rng = nbt.getInt("Rng").orElse(0)
        val energy = nbt.getInt("Energy").orElse(0)

        return Data(entries.toList(), modifiers, richness, speed, rng, energy, size, used)
    }

    fun writeNbt(stack: ItemStack, data: Data) {
        if (!stack.`is`(IRItemRegistry.ORE_DATA_CARD)) return
        val nbt = CompoundTag()

        val entriesNbt = ListTag()
        data.entries.forEach { entry ->
            val entryNbt = CompoundTag()
            entryNbt.putString("ItemId", BuiltInRegistries.ITEM.getKey(entry.item).toString())
            entryNbt.putInt("Count", entry.count)
            entriesNbt.add(entryNbt)
        }
        nbt.put("Entries", entriesNbt)

        val modifiersNbt = ListTag()
        data.modifiersUsed.forEach { (modifier, level) ->
            val modifierNbt = CompoundTag()
            modifierNbt.putInt("Modifier", modifier.ordinal)
            modifierNbt.putInt("Level", level)
            modifiersNbt.add(modifierNbt)
        }
        nbt.put("ModifiersUsed", modifiersNbt)

        nbt.putDouble("Richness", data.richness)
        nbt.putInt("Size", data.maxCycles)
        nbt.putInt("Used", data.used)
        nbt.putInt("Speed", data.speed)
        nbt.putInt("Rng", data.rng)
        nbt.putInt("Energy", data.energyRequired)
        stack.set(me.steven.indrev.components.IRDataComponents.CARD_DATA, nbt)
    }

    data class Data(val entries: List<OreEntry>, val modifiersUsed: MutableMap<Modifier, Int>, val richness: Double, val speed: Int, val rng: Int, val energyRequired: Int, val maxCycles: Int, var used: Int) {
        fun isValid(): Boolean {
            return this != INVALID_DATA && entries.isNotEmpty() && richness > 0 && maxCycles > 0 && maxCycles < MAX_SIZE
        }

        fun isEmpty(): Boolean {
            return used >= maxCycles
        }

        fun pickRandom(random: RandomSource): Item {
            entries.forEach { entry ->
                entry.order = -random.nextFloat().pow(1.0f / entry.count.toFloat())
            }
            return entries.minByOrNull { a -> a.order }!!.item
        }
    }

    data class OreEntry(val item: Item, val count: Int, var order: Float = 0.0f)

    enum class Modifier(val item: Item) {
        RICHNESS(IRItemRegistry.ENRICHED_NIKOLITE_DUST().orElseThrow().value()),
        SPEED(Items.REDSTONE),
        SIZE(Items.STONE),
        RNG(Items.EMERALD);

        val translationKey = "item.indrev.ore_data_card.modifier.${name.lowercase()}"

        companion object {
            fun isModifierItem(item: Item): Boolean = values().any { it.item == item }

            fun byItem(item: Item): Modifier? = values().firstOrNull { it.item == item }
        }
    }
}