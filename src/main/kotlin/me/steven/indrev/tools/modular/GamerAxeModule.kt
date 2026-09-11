package me.steven.indrev.tools.modular

import me.steven.indrev.registry.IRItemRegistry
import net.minecraft.world.level.ItemLike
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting

enum class GamerAxeModule(
    override val key: String,
    override val maxLevel: Int,
    override val item: ItemLike
) : Module {
    LOOTING("looting", 3, { IRItemRegistry.LOOTING_MODULE_ITEM }),
    FIRE_ASPECT("fire_aspect", 1, { IRItemRegistry.FIRE_ASPECT_MODULE_ITEM }),
    SHARPNESS("sharpness", 5, { IRItemRegistry.SHARPNESS_MODULE_ITEM }),
    REACH("reach", 4, { IRItemRegistry.SHARPNESS_MODULE_ITEM }); // NOT IMPLEMENTED

    override fun getTooltip(stack: ItemStack, tooltip: MutableList<Component>?) {
        super.getTooltip(stack, tooltip)
        tooltip?.add(translatable("item.indrev.module_parts").withStyle(ChatFormatting.BLUE))
        tooltip?.add(translatable("item.indrev.module_parts_gamer_axe").withStyle(ChatFormatting.GOLD))
    }

    companion object {
        val COMPATIBLE: Array<Module> = arrayOf(LOOTING, FIRE_ASPECT, SHARPNESS, REACH, MiningToolModule.EFFICIENCY)
    }
}