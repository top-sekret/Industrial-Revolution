package me.steven.indrev.networks.item

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.ItemStack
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
        if (match && matchTag) match = findMatches.any { it.tag == itemStack.nbt }
        if (match) return whitelist
        return !whitelist
    }

    fun writeNbt(tag: CompoundTag): CompoundTag {
        tag.put("filter", ContainerHelper.saveAllItems(CompoundTag(), filter))
        tag.putBoolean("w", whitelist)
        tag.putBoolean("d", matchDurability)
        tag.putBoolean("mt", matchTag)
        return tag
    }

    fun readNbt(tag: CompoundTag): ItemFilterData {
        ContainerHelper.loadAllItems(tag.getCompound("filter"), filter)
        whitelist = tag.getBoolean("w")
        matchDurability = tag.getBoolean("d")
        matchTag = tag.getBoolean("mt")
        return this
    }

    companion object {
        val ACCEPTING_FILTER_DATA = ItemFilterData()
    }
}