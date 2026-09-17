package me.steven.indrev.items.misc

import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.utils.IRFluidAmount
import me.steven.indrev.utils.bucket
import me.steven.indrev.utils.getTooltip
import me.steven.indrev.utils.fluidVariantFromNbt
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.network.chat.Component
import java.util.function.Consumer

class TankBlockItem(block: net.minecraft.world.level.block.Block, settings: Properties) : BlockItem(block, settings) {

    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: TooltipDisplay,
        builder: Consumer<Component>,
        options: TooltipFlag
    ) {
        val tag = stack.components[IRDataComponents.TANK_DATA] ?: return
        val tanksTag = tag.getCompoundOrEmpty("tanks")
        val volume = tanksTag.keySet().mapNotNull { key ->
            val tankTag = tanksTag.getCompoundOrEmpty(key)
            val fluidTag = tankTag.getCompoundOrEmpty("fluids")
            IRFluidAmount(fluidVariantFromNbt(fluidTag.getCompoundOrEmpty("variant")), fluidTag.getLongOr("amt", 0L))
        }.firstOrNull() ?: return
        getTooltip(volume.resource, volume.amount, bucket * 8).forEach { builder.accept(it) }
    }
}
