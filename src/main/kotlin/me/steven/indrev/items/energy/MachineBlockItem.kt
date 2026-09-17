package me.steven.indrev.items.energy

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.gui.tooltip.energy.EnergyTooltipData
import me.steven.indrev.utils.buildMachineTooltip
import me.steven.indrev.utils.energyOf
import net.minecraft.world.level.block.Block
import net.minecraft.world.item.Item
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import net.minecraft.world.level.Level
import team.reborn.energy.api.EnergyStorage
import team.reborn.energy.impl.SimpleItemEnergyStorageImpl
import java.util.*
import java.util.function.Consumer

class MachineBlockItem(private val machineBlock: Block, settings: Properties) : BlockItem(machineBlock, settings) {

    init {
        val capacity = ((machineBlock as? MachineBlock)?.config?.maxEnergyStored ?: 0).toLong()
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, capacity, Tier.MK4.io, 0) }, this)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: TooltipDisplay,
        builder: Consumer<Component>,
        options: TooltipFlag
    ) {
        val machine = machineBlock as? MachineBlock ?: return
        val config = machine.config ?: return
        val lines = mutableListOf<Component>()
        buildMachineTooltip(config, lines)
        lines.forEach { builder.accept(it) }
        machine.appendExtraTooltip(builder)
    }

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        return Optional.of(EnergyTooltipData(handler.amount, handler.capacity))
    }
}