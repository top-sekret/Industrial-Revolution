package me.steven.indrev.blockentities.generators

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.api.machines.TransferMode
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.components.autosync
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction

abstract class SolidFuelGeneratorBlockEntity(tier: Tier, registry: MachineRegistry, pos: BlockPos, state: BlockState)
    : GeneratorBlockEntity(tier, registry, pos, state) {

    private var burnTime by autosync(BURN_TIME_ID, 0)
    private var maxBurnTime by autosync(TOTAL_BURN_TIME_ID, 0)

    override fun shouldGenerate(): Boolean {
        if (burnTime > 0) burnTime--
        else if (energyCapacity > energy) {
            val inventory = inventoryComponent?.inventory ?: return false
            val invStack = inventory.getItem(2)
            val item = invStack.item
            val burnTimeForStack = getBurnTime(invStack)
            if (!invStack.isEmpty && burnTimeForStack > 0) {
                burnTime = burnTimeForStack
                maxBurnTime = burnTime
                invStack.shrink(1)
                invStack.get(DataComponents.USE_REMAINDER)?.let { remainder ->
                    inventory.setItem(2, remainder.convertInto().create())
                }
            }
            setChanged()
        }
        return burnTime > 0 && energy < energyCapacity
    }

    override fun applyDefault(
        state: BlockState,
        type: ConfigurationType,
        configuration: MutableMap<Direction, TransferMode>
    ) {
        val direction = (state.block as MachineBlock).getFacing(state)
        when (type) {
            ConfigurationType.ITEM -> {
                configuration[direction.getClockWise()] = TransferMode.INPUT
            }
            else -> super.applyDefault(state, type, configuration)
        }
    }

    override fun getValidConfigurations(type: ConfigurationType): Array<TransferMode> {
        return when (type) {
            ConfigurationType.ITEM -> arrayOf(TransferMode.INPUT, TransferMode.NONE)
            else -> return super.getValidConfigurations(type)
        }
    }

    override fun fromTag(tag: CompoundTag) {
        super.fromTag(tag)
        burnTime = tag.getInt("BurnTime").orElse(0)
        maxBurnTime = tag.getInt("MaxBurnTime").orElse(0)
    }

    override fun toTag(tag: CompoundTag) {
        tag?.putInt("BurnTime", burnTime)
        tag?.putInt("MaxBurnTime", maxBurnTime)
        super.toTag(tag)
    }

    /** Burn ticks this stack provides as fuel; 0 when it is not a fuel. 26.3: component-based. */
    abstract fun getBurnTime(stack: ItemStack): Int

    companion object {
        const val BURN_TIME_ID = 4
        const val TOTAL_BURN_TIME_ID = 5
    }
}