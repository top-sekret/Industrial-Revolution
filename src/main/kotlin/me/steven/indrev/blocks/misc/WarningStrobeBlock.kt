package me.steven.indrev.blocks.misc

import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.LevelReader

class WarningStrobeBlock(settings: Properties) : Block(settings) {
    override fun getCollisionShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = SHAPE

    // 26.2: the selection outline reads getShape (not getCollisionShape); mirror the custom shape.
    override fun getShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = getCollisionShape(state, level, pos, context)

    override fun canSurvive(state: BlockState, world: LevelReader, pos: BlockPos): Boolean {
        val blockBelow = world.getBlockState(pos.below())
        return isFaceFull(blockBelow.getCollisionShape(world, pos.below()), Direction.UP)
    }

    override fun updateShape(
        state: BlockState,
        level: net.minecraft.world.level.LevelReader,
        ticks: net.minecraft.world.level.ScheduledTickAccess,
        pos: BlockPos,
        directionToNeighbour: Direction,
        neighbourPos: BlockPos,
        neighbourState: BlockState,
        random: net.minecraft.util.RandomSource
    ): BlockState {
        return if (!state.canSurvive(level, pos)) Blocks.AIR.defaultBlockState() else state
    }

    companion object {
        private val SHAPE = box(5.0, 0.0, 5.0, 11.0, 6.0, 11.0)
    }
}