package me.steven.indrev.tools.modular

import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting

interface IRModularItem<T : Module> {
    fun getCompatibleModules(itemStack: ItemStack): Array<T>

    fun getInstalled(stack: ItemStack): List<T> {
        val tag = Module.selectedModules(stack)
        return getCompatibleModules(stack).mapNotNull { module ->
            if (tag.contains(module.key)) module
            else null
        }
    }

    fun getInstalledTooltip(upgrades: List<Module>, stack: ItemStack, tooltip: MutableList<Component>?) {
        if (upgrades.isNotEmpty()) {
            tooltip?.add(translatable("item.indrev.modular.upgrade").withStyle(ChatFormatting.GOLD))
            upgrades.forEach { upgrade ->
                val level = upgrade.getLevel(stack)
                val text = translatable("item.indrev.modular.upgrade.${upgrade.key}", level)
                if (upgrade.getMaxInstalledLevel(stack) != level)
                    text.withStyle(ChatFormatting.ITALIC)
                tooltip?.add(text.withStyle(ChatFormatting.BLUE))
            }
        }
    }
    fun getCount(stack: ItemStack): Int {
        return getCompatibleModules(stack).map { module ->
            val tag = Module.selectedModules(stack)
            if (tag.contains(module.key)) tag.getIntOr(module.key, 0)
            else 0
        }.sum()
    }
}