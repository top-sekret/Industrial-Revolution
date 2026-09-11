package me.steven.indrev.tools.modular

import me.steven.indrev.registry.IRItemRegistry
import net.minecraft.world.level.ItemLike
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting

enum class MiningToolModule(
    override val key: String,
    override val maxLevel: Int,
    override val item: ItemLike
) : Module {
    EFFICIENCY("efficiency", 5, { IRItemRegistry.EFFICIENCY_MODULE_ITEM });

    override fun getTooltip(stack: ItemStack, tooltip: MutableList<Component>?) {
        super.getTooltip(stack, tooltip)
        tooltip?.add(translatable("item.indrev.module_parts").withStyle(ChatFormatting.BLUE))
        tooltip?.add(translatable("item.indrev.module_parts_drill").withStyle(ChatFormatting.GOLD))
        tooltip?.add(translatable("item.indrev.module_parts_gamer_axe").withStyle(ChatFormatting.GOLD))
    }
}