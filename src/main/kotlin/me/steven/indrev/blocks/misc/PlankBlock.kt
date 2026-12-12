package me.steven.indrev.blocks.misc

import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.level.block.SnowLayerBlock
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.LevelReader

class PlankBlock(settings: Properties) : SnowLayerBlock(settings) {
    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean = true

    override fun getCollisionShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = SHAPE_BY_LAYER[state.getValue(LAYERS)]

    // 26.2: the selection outline reads getShape (not getCollisionShape); mirror the custom shape.
    override fun getShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = getCollisionShape(state, level, pos, context)

    companion object {
        private val SHAPE_BY_LAYER = boxes(8) { height -> column(16.0, 0.0, height * 2.0) }
    }
}