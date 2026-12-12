package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.config.IRConfig
import me.steven.indrev.gui.screenhandlers.machines.PumpScreenHandler
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.level.BlockGetter

class PumpBlock(registry: MachineRegistry, settings: Properties) : HorizontalFacingMachineBlock(
    registry,
    settings,
    Tier.MK1,
    IRConfig.machines.pump,
    ::PumpScreenHandler) {

    override fun getCollisionShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = when (state.getValue(HORIZONTAL_FACING)) {
        Direction.NORTH -> SHAPE_NORTH
        Direction.SOUTH -> SHAPE_SOUTH
        Direction.WEST -> SHAPE_WEST
        Direction.EAST -> SHAPE_EAST
        else -> Shapes.block()
    }

    // 26.2: the selection outline reads getShape (not getCollisionShape); mirror the custom shape.
    override fun getShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = getCollisionShape(state, level, pos, context)

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        val dir = ctx.getNearestLookingDirections().firstOrNull { it.axis != Direction.Axis.Y } ?: Direction.NORTH
        return this.defaultBlockState().setValue(HORIZONTAL_FACING, dir)
    }

    companion object {
        private val SHAPE_NORTH = box(2.5, 0.0, 0.0, 14.5, 16.0, 14.5)
        private val SHAPE_SOUTH = box(2.5, 0.0, 2.5, 14.5, 16.0, 16.0)
        private val SHAPE_WEST = box(0.0, 0.0, 2.5, 14.5, 16.0, 14.5)
        private val SHAPE_EAST = box(2.5, 0.0, 2.5, 16.0, 16.0, 14.5)
    }
}