package me.steven.indrev.items.energy

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.gui.tooltip.energy.EnergyTooltipData
import me.steven.indrev.utils.energyOf
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import team.reborn.energy.api.EnergyStorage
import team.reborn.energy.impl.SimpleItemEnergyStorageImpl
import java.util.*

class IRBatteryItem(settings: Properties, maxStored: Long) :
    Item(settings), IREnergyItem {

    init {
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, maxStored, Tier.MK1.io, Tier.MK1.io) }, this)
    }

    override fun getBarColor(stack: ItemStack?): Int = getDurabilityBarColor(stack)

    override fun isBarVisible(stack: ItemStack?): Boolean = hasDurabilityBar(stack)

    override fun getBarWidth(stack: ItemStack?): Int = getDurabilityBarProgress(stack)

    override fun isValidRepairItem(stack: ItemStack?, ingredient: ItemStack?): Boolean = false

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        return Optional.of(EnergyTooltipData(handler.amount, handler.capacity))
    }
}