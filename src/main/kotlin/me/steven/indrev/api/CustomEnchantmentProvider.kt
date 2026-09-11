package me.steven.indrev.api

import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.ItemStack

interface CustomEnchantmentProvider {
    fun getLevel(enchantment: Enchantment, itemStack: ItemStack): Int
}