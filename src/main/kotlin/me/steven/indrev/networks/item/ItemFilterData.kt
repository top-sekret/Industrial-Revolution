package me.steven.indrev.networks.item

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant
import net.minecraft.core.HolderLookup
import net.minecraft.util.ProblemReporter
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.storage.TagValueInput
import net.minecraft.world.level.storage.TagValueOutput
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.NonNullList

class ItemFilterData(
    var whitelist: Boolean,
    var matchDurability: Boolean,
    var matchTag: Boolean,
    val filter: NonNullList<ItemStack> = NonNullList.withSize(9, ItemStack.EMPTY)
) {

    constructor() : this(false, false, false)

    fun matches(itemStack: ItemVariant): Boolean {
        if (filter.isEmpty()) return !whitelist
        val findMatches = filter.filter { it.item == itemStack.item }
        if (findMatches.isEmpty()) return !whitelist
        var match = true
        if (matchDurability) match = findMatches.any { it.damageValue == itemStack.toStack().damageValue }
        if (match && matchTag) match = findMatches.any { ItemStack.isSameItemSameComponents(it, itemStack.toStack()) }
        if (match) return whitelist
        return !whitelist
    }

    fun writeNbt(tag: CompoundTag, lookup: HolderLookup.Provider): CompoundTag {
        val out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup)
        ContainerHelper.saveAllItems(out, filter)
        tag.put("filter", out.buildResult())
        tag.putBoolean("w", whitelist)
        tag.putBoolean("d", matchDurability)
        tag.putBoolean("mt", matchTag)
        return tag
    }

    fun readNbt(tag: CompoundTag, lookup: HolderLookup.Provider): ItemFilterData {
        val input = TagValueInput.create(ProblemReporter.DISCARDING, lookup, tag.getCompoundOrEmpty("filter"))
        ContainerHelper.loadAllItems(input, filter)
        whitelist = tag.getBoolean("w").orElse(false)
        matchDurability = tag.getBoolean("d").orElse(false)
        matchTag = tag.getBoolean("mt").orElse(false)
        return this
    }

    companion object {
        val ACCEPTING_FILTER_DATA = ItemFilterData()
    }
}
