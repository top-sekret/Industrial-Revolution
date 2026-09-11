package me.steven.indrev.blocks.misc

import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.HorizontalDirectionalBlock
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.core.Direction

open class HorizontalFacingBlock(settings: Properties) : HorizontalDirectionalBlock(settings) {
    init {
        this.registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH))
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext?): BlockState? {
        return defaultBlockState().setValue(FACING, ctx?.horizontalDirection?.opposite)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>?) {
        builder?.add(FACING)
    }
}