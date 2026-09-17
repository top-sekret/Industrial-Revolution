package me.steven.indrev.api

import com.google.common.collect.Multimap
import net.minecraft.core.Holder
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.item.ItemStack

interface AttributeModifierProvider {
    fun getAttributeModifiers(itemStack: ItemStack, equipmentSlot: EquipmentSlot): Multimap<Holder<Attribute>, AttributeModifier>
}
