package me.steven.indrev.items.misc

import me.steven.indrev.blocks.machine.pipes.BasePipeBlock
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.network.chat.Component
import java.util.function.Consumer

class PipeBlockItem(block: net.minecraft.world.level.block.Block, settings: Properties) : BlockItem(block, settings) {

    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: TooltipDisplay,
        builder: Consumer<Component>,
        options: TooltipFlag
    ) {
        (block as? BasePipeBlock)?.appendExtraTooltip(builder)
    }
}
