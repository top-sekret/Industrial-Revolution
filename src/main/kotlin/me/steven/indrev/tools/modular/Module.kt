package me.steven.indrev.tools.modular

import me.steven.indrev.components.IRDataComponents
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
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
        return !itemStack.isEmpty && selectedModules(itemStack).contains(key)
    }

    fun getLevel(itemStack: ItemStack): Int {
        if (itemStack.isEmpty) return 0
        val tag = selectedModules(itemStack)
        return if (tag.contains(key)) tag.getInt(key).orElse(0) else getMaxInstalledLevel(itemStack)
    }

    fun getMaxInstalledLevel(itemStack: ItemStack): Int {
        if (itemStack.isEmpty) return 0
        val tag = selectedModules(itemStack)
        return if (tag.contains(key)) tag.getInt(key).orElse(0) else 0
    }

    fun getTooltip(stack: ItemStack, tooltip: MutableList<Component>?) {
        val titleText = translatable("item.indrev.module_${key}.tooltip")
        tooltip?.add(titleText.withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC))
        tooltip?.add(literal(" "))
        if (Minecraft.getInstance().hasShiftDown()) {
            if (this != ArmorModule.COLOR) {
                val maxLevelText = translatable("item.indrev.module_max_level", literal(maxLevel.toString()).withStyle(ChatFormatting.GOLD))
                tooltip?.add(maxLevelText.withStyle(ChatFormatting.BLUE))
            }
        }
    }

    companion object {
        fun selectedModules(stack: ItemStack): CompoundTag {
            return stack.components.getOrDefault(IRDataComponents.SELECTED_MODULES, CompoundTag())
        }

        fun setSelectedModules(stack: ItemStack, tag: CompoundTag) {
            if (tag.isEmpty) stack.remove(IRDataComponents.SELECTED_MODULES)
            else stack.set(IRDataComponents.SELECTED_MODULES, tag)
            // armor attribute bonuses are baked into the item's attribute modifiers component
            (stack.item as? me.steven.indrev.items.armor.IRModularArmorItem)?.updateAttributeModifiers(stack)
        }
    }
}
