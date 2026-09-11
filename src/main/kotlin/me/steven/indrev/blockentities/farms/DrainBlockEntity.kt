package me.steven.indrev.blockentities.farms

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.api.machines.TransferMode
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.components.FluidComponent
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.bucket
import me.steven.indrev.utils.contains
import me.steven.indrev.utils.drainFluid
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.LiquidBlock
import net.minecraft.world.level.block.BucketPickup
import net.minecraft.world.level.material.FlowingFluid
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.level.material.Fluids
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB
import net.minecraft.core.Direction

class DrainBlockEntity(tier: Tier, pos: BlockPos, state: BlockState) : MachineBlockEntity<BasicMachineConfig>(tier, MachineRegistry.DRAIN_REGISTRY, pos, state) {

    init {
        this.fluidComponent = object : FluidComponent({ this }, bucket) {
            init {
                this.outputTanks = intArrayOf(0)
            }
        }
    }

    override val maxInput: Long = config.maxInput

    override fun machineTick() {
        val world = level ?: return
        val fluidComponent = fluidComponent ?: return
        if (ticks % 20 == 0 || !fluidComponent[0].isEmpty) return

        val fluidState = world.getFluidState(worldPosition.above())
        if (fluidState?.isEmpty == false) {
            val range = getWorkingArea()
            // DOWN is intentionally excluded
            val directions = arrayOf(Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)
            val mutablePos = worldPosition.mutable()
            val fluid = getStill(fluidState.type)
            val bfs = mutableListOf(worldPosition.above())
            var i = 0
            while (i < bfs.size) {
                val current = bfs[i++]
                for (dir in directions) {
                    mutablePos.setWithOffset(current, dir)
                    if (mutablePos !in bfs && mutablePos in range && getStill(world.getFluidState(mutablePos).type) === fluid) {
                        bfs.add(mutablePos.immutable())
                    }
                }
            }
            bfs.sortByDescending { it.y }

            for (pos in bfs) {
                val blockState = world.getBlockState(pos)
                val block = blockState?.block
                if (block is BucketPickup && block is LiquidBlock) {
                    val drained = block.drainFluid(world, pos, blockState)
                    if (drained != Fluids.EMPTY) {
                        fluidComponent[0].insert(FluidVariant.of(drained), bucket, true)
                        return
                    }
                }
            }
        }
    }

    private fun getStill(fluid: Fluid): Fluid = if (fluid is FlowingFluid) fluid.source else fluid

    fun getWorkingArea(): AABB = AABB(worldPosition.above()).inflate(8.0, 0.0, 8.0).expandTowards(0.0, 4.0, 0.0)

    override fun applyDefault(
        state: BlockState,
        type: ConfigurationType,
        configuration: MutableMap<Direction, TransferMode>
    ) {
        Direction.values().forEach { dir -> configuration[dir] = TransferMode.OUTPUT }
    }

    override fun isFixed(type: ConfigurationType): Boolean = true
}