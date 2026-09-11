package me.steven.indrev.tools.modular

import net.minecraft.client.gui.screens.Screen
import net.minecraft.world.level.ItemLike
import net.minecraft.world.item.ItemStack
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting

interface Module {
    val key: String
    val maxLevel: Int
    val item: ItemLike

    fun isInstalled(itemStack: ItemStack): Boolean {
        return !itemStack.isEmpty && itemStack.orCreateTag.contains(key)
    }

    fun getLevel(itemStack: ItemStack): Int {
        if (itemStack.isEmpty) return 0
        val tag = itemStack.getOrCreateTagElement("selected")
        return if (tag.contains(key)) tag.getInt(key) else getMaxInstalledLevel(itemStack)
    }

    fun getMaxInstalledLevel(itemStack: ItemStack): Int {
        if (itemStack.isEmpty) return 0
        val tag = itemStack.orCreateTag
        return if (tag.contains(key)) tag.getInt(key) else 0
    }

    fun getTooltip(stack: ItemStack, tooltip: MutableList<Component>?) {
        val titleText = translatable("item.indrev.module_${key}.tooltip")
        tooltip?.add(titleText.withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC))
        tooltip?.add(literal(" "))
        if (Screen.hasShiftDown()) {
            if (this != ArmorModule.COLOR) {
                val maxLevelText = translatable("item.indrev.module_max_level", literal(maxLevel.toString()).withStyle(ChatFormatting.GOLD))
                tooltip?.add(maxLevelText.withStyle(ChatFormatting.BLUE))
            }
        }
    }
}