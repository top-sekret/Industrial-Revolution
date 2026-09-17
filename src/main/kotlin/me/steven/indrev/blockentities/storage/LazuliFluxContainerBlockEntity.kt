package me.steven.indrev.blockentities.storage

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.api.machines.TransferMode
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.api.sideconfigs.SideConfiguration
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blocks.machine.FacingMachineBlock
import me.steven.indrev.config.LFCConfig
import me.steven.indrev.inventories.inventory
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.energyOf
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import team.reborn.energy.api.EnergyStorageUtil
import kotlin.math.floor

class LazuliFluxContainerBlockEntity(tier: Tier, pos: BlockPos, state: BlockState) :
    MachineBlockEntity<LFCConfig>(tier, MachineRegistry.LAZULI_FLUX_CONTAINER_REGISTRY, pos, state) {

    init {
        this.inventoryComponent = inventory(this) {
            input { 0 filter { stack -> energyOf(stack) != null } }
        }
    }

    override val syncToWorld: Boolean = true

    override val maxInput: Long = config.maxInput
    override val maxOutput: Long = config.maxOutput

    val transferConfig: SideConfiguration = SideConfiguration(ConfigurationType.ENERGY)

    override val storage = LazuliFluxContainerEnergyStorage()

    private var clientLastRenderWidth = 0f

    override fun machineTick() {
        if (level?.isClientSide == true) return
        val inventory = inventoryComponent?.inventory ?: return
        val itemIo = energyOf(inventory, 0)
        if (itemIo != null)
            EnergyStorageUtil.move(storage.getSideStorage(null), itemIo, maxOutput, null)
    }

    private fun update() {
        val width = floor((((energy.toFloat() / energyCapacity.toFloat()) * 0.5f) + 0.25f) * 16)
        if (width != clientLastRenderWidth) {
            sync()
            clientLastRenderWidth = width
        }
    }

    override fun isConfigurable(type: ConfigurationType): Boolean {
        return type == ConfigurationType.ENERGY
    }

    override fun getCurrentConfiguration(type: ConfigurationType): SideConfiguration {
        return transferConfig
    }

    override fun applyDefault(state: BlockState, type: ConfigurationType, configuration: MutableMap<Direction, TransferMode>) {
        val facing = state.getValue(FacingMachineBlock.FACING)
        Direction.values().forEach { dir ->
            if (dir == facing && tier != Tier.CREATIVE) configuration[dir] = TransferMode.INPUT
            else configuration[dir] = TransferMode.OUTPUT
        }
    }

    override fun toTag(tag: CompoundTag) {
        transferConfig.writeNbt(tag)
        super.toTag(tag)
    }

    override fun fromTag(tag: CompoundTag) {
        super.fromTag(tag)
        transferConfig.readNbt(tag)
    }

    override fun toClientTag(tag: CompoundTag) {
        tag.putLong("energy", energy)
        transferConfig.writeNbt(tag)
    }

    override fun fromClientTag(tag: CompoundTag) {
        transferConfig.readNbt(tag)
        energy = tag.getLong("energy").orElse(0L)
    }

    inner class LazuliFluxContainerEnergyStorage : MachineEnergyStorage() {
        override fun getMaxInsert(side: Direction?): Long {
            return if (side == null || transferConfig.canInput(side)) maxInput
            else 0
        }

        override fun getMaxExtract(side: Direction?): Long {
            return if (side == null || transferConfig.canOutput(side)) maxOutput
            else 0
        }

        override fun onFinalCommit() {
            super.onFinalCommit()
            update()
        }
    }
}
