package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.config.IConfig
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.Rotation
import net.minecraft.core.Direction

open class HorizontalFacingMachineBlock(
    registry: MachineRegistry,
    settings: Properties,
    tier: Tier,
    config: IConfig?,
    screenHandler: ((Int, Inventory, ContainerLevelAccess) -> AbstractContainerMenu)?
) : MachineBlock(registry, settings, tier, config, screenHandler) {

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        super.getStateForPlacement(ctx)
        val dir = ctx.getNearestLookingDirections().firstOrNull { it.axis != Direction.Axis.Y } ?: Direction.NORTH
        return this.defaultBlockState().setValue(HORIZONTAL_FACING, dir.opposite)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(HORIZONTAL_FACING)
    }

    override fun rotate(state: BlockState, rotation: Rotation): BlockState {
        return state.setValue(HORIZONTAL_FACING, getRotated(state.getValue(HORIZONTAL_FACING), rotation))
    }

    override fun getFacing(state: BlockState): Direction = state.getValue(HORIZONTAL_FACING)

    companion object {
        val HORIZONTAL_FACING: EnumProperty<Direction> = BlockStateProperties.HORIZONTAL_FACING

        fun getRotated(direction: Direction, rotation: Rotation): Direction =
            if (direction.axis.isVertical) direction else when (rotation) {
                Rotation.NONE -> direction
                Rotation.CLOCKWISE_90 -> direction.getClockWise()
                Rotation.CLOCKWISE_180 -> direction.opposite
                Rotation.COUNTERCLOCKWISE_90 -> direction.getCounterClockWise()
            }
    }
}