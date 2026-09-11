package me.steven.indrev.utils

import me.steven.indrev.api.machines.TransferMode
import me.steven.indrev.blockentities.MachineBlockEntity
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.storage.Storage
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
import net.minecraft.world.level.block.ChestBlock
import net.minecraft.world.WorldlyContainerHolder
import net.minecraft.world.level.block.entity.ChestBlockEntity
import net.minecraft.world.Container
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level
import team.reborn.energy.api.EnergyStorageUtil

fun MachineBlockEntity<*>.transferItems() {
    itemTransferCooldown--
    if (itemTransferCooldown <= 0) {
        itemTransferCooldown = 0
        inventoryComponent?.itemConfig?.forEach { (direction, mode) ->
            val pos = blockPos.relative(direction)
            val inventory = inventoryComponent?.inventory ?: return@forEach
            if (mode.output && inventoryComponent!!.itemConfig.autoPush) {
                val neighborInv = getInvAt(level!!, pos)
                if (neighborInv != null) {
                    inventory.outputSlots.forEach { slot ->
                        transferItems(inventory, neighborInv, slot, direction)
                    }
                    return@forEach
                }
                val insertable = itemStorageOf(level!!, pos, direction.opposite)
                val extractable = itemStorageOf(level!!, this.blockPos, direction)
                StorageUtil.move(extractable, insertable, { true },  64, null)
            }
            if (mode.input && inventoryComponent!!.itemConfig.autoPull) {
                val neighborInv = getInvAt(level!!, pos)
                if (neighborInv != null) {
                    getAvailableSlots(neighborInv, direction.opposite).forEach { slot ->
                        transferItems(neighborInv, inventory, slot, direction.opposite)
                    }
                    return@forEach
                }
                val extractable = itemStorageOf(level!!, pos, direction.opposite)
                val insertable = itemStorageOf(level!!, this.blockPos, direction)
                StorageUtil.move(extractable, insertable, { true },  64, null)
            }
        }
    }
}

fun MachineBlockEntity<*>.transferItems(from: Container, to: Container, slot: Int, direction: Direction) {
    val toTransfer = from.getItem(slot)
    while (!toTransfer.isEmpty) {
        val firstSlot = (0 until to.getContainerSize()).firstOrNull { firstSlot ->
            val firstStack = to.getItem(firstSlot)
            (canMergeItems(firstStack, toTransfer) || firstStack.isEmpty)
                    && (to !is WorldlyContainer || to.canPlaceItemThroughFace(firstSlot, toTransfer, direction.opposite))
        } ?: break
        val targetStack = to.getItem(firstSlot)
        if (from is WorldlyContainer && !from.canTakeItemThroughFace(slot, toTransfer, direction))
            break
        val availableSize = (toTransfer.maxStackSize - targetStack.count).coerceAtMost(toTransfer.count)
        if (!targetStack.isEmpty) {
            toTransfer.count -= availableSize
            targetStack.count += availableSize
        } else {
            from.setItem(slot, ItemStack.EMPTY)
            to.setItem(firstSlot, toTransfer)
            break
        }
        itemTransferCooldown = 12
    }
}

private fun getAvailableSlots(inventory: Container, side: Direction): IntArray =
    if (inventory is WorldlyContainer) inventory.getSlotsForFace(side) ?: EMPTY_INT_ARRAY
    else (0 until inventory.getContainerSize()).map { it }.toIntArray()

private fun canMergeItems(first: ItemStack, second: ItemStack): Boolean =
    first.item == second.item
            && first.damageValue == second.damageValue
            && first.count < first.maxStackSize
            && ItemStack.matches(first, second)

private fun getInvAt(world: Level, pos: BlockPos): Container? {
    val blockState = world.getBlockState(pos)
    val block = blockState?.block
    return when {
        block is WorldlyContainerHolder -> block.getContainer(blockState, world, pos)
        blockState?.hasBlockEntity() == true -> {
            val blockEntity = world.getBlockEntity(pos) as? Container ?: return null
            if (blockEntity is ChestBlockEntity && block is ChestBlock)
                ChestBlock.getContainer(block, blockState, world, pos, true)
            else blockEntity
        }
        else -> null
    }
}

fun MachineBlockEntity<*>.transferFluids() {
    fluidComponent?.transferConfig?.forEach innerForEach@{ (direction, mode) ->
        if (mode == TransferMode.NONE) return@innerForEach
        var extractable: Storage<FluidVariant>? = null
        var insertable: Storage<FluidVariant>? = null
        if (mode.output) {
            insertable = fluidStorageOf(level as ServerLevel, blockPos.relative(direction), direction.opposite)
            extractable = fluidStorageOf(level as ServerLevel, blockPos, direction)
        }
        if (mode.input) {
            extractable = fluidStorageOf(level as ServerLevel, blockPos.relative(direction), direction.opposite)
            insertable =  fluidStorageOf(level as ServerLevel, blockPos, direction)

        }
        if (extractable != null && insertable != null)
            StorageUtil.move(extractable, insertable, { true }, getFluidTransferRate(), null)
    }
}

fun MachineBlockEntity<*>.transferEnergy() {
    val world = level as ServerLevel
    Direction.values()
        .forEach { direction ->
            if (validConnections.contains(direction)) {
                val sourceIo = energyOf(world, blockPos, direction)
                val targetIo = energyOf(world, blockPos.relative(direction), direction.opposite)
                if (sourceIo == null || targetIo == null)
                    validConnections.remove(direction)
                else if (sourceIo.supportsExtraction() && targetIo.supportsInsertion())
                    EnergyStorageUtil.move(sourceIo, targetIo, Long.MAX_VALUE, null)
            }
        }
}