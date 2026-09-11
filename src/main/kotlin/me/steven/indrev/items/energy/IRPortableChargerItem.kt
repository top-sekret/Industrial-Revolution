package me.steven.indrev.items.energy

import me.steven.indrev.gui.tooltip.energy.EnergyTooltipData
import me.steven.indrev.utils.energyOf
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.Container
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import team.reborn.energy.api.EnergyStorage
import team.reborn.energy.api.EnergyStorageUtil
import team.reborn.energy.impl.SimpleItemEnergyStorageImpl
import java.util.*

class IRPortableChargerItem(
    settings: Properties,
    maxStored: Long
) : Item(settings), IREnergyItem {

    init {
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, maxStored, 16384, 16384) }, this)
    }

    override fun getBarColor(stack: ItemStack?): Int = getDurabilityBarColor(stack)

    override fun isBarVisible(stack: ItemStack?): Boolean = hasDurabilityBar(stack)

    override fun getBarWidth(stack: ItemStack?): Int = getDurabilityBarProgress(stack)

    override fun inventoryTick(stack: ItemStack, world: Level?, entity: Entity?, slot: Int, selected: Boolean) {
        val player = entity as? Player ?: return
        if (player.offhandItem != stack && player.mainHandItem != stack) return
        chargeItemsInInv(slot, player.inventory)
    }

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        return Optional.of(EnergyTooltipData(handler.amount, handler.capacity))
    }

    companion object {
        fun chargeItemsInInv(slot: Int, inventory: Container) {
            val items = (0 until inventory.getContainerSize())
                .filter { s -> s != slot }
                .mapNotNull { s -> energyOf(inventory, s) }
            var rem = 16384L
            items.forEach { h ->
                if (rem <= 0) return
                rem -= EnergyStorageUtil.move(energyOf(inventory, slot) ?: return, h, rem, null)
            }
        }
    }
}