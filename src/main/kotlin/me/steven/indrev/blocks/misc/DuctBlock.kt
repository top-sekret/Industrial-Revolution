package me.steven.indrev.blocks.misc

import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.level.BlockGetter

class DuctBlock(settings: Properties) : HorizontalFacingBlock(settings) {
    override fun getCollisionShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = when (state.getValue(FACING)) {
        Direction.NORTH -> FACING_NORTH
        Direction.SOUTH -> FACING_SOUTH
        Direction.WEST -> FACING_WEST
        Direction.EAST -> FACING_EAST
        else -> FACING_NORTH
    }

    // 26.2: the selection outline reads getShape (not getCollisionShape); mirror the custom shape.
    override fun getShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = getCollisionShape(state, level, pos, context)
    companion object {
        private val FACING_SOUTH: VoxelShape = box(2.0, 0.0, 0.0, 14.0, 14.0, 14.0)
        private val FACING_NORTH: VoxelShape = box(2.0, 0.0, 2.0, 14.0, 14.0, 16.0)
        private val FACING_EAST: VoxelShape = box(0.0, 0.0, 2.0, 14.0, 14.0, 14.0)
        private val FACING_WEST: VoxelShape = box(2.0, 0.0, 2.0, 16.0, 14.0, 14.0)
    }
}