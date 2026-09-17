package me.steven.indrev.blocks.misc

import com.mojang.serialization.MapCodec
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.HorizontalDirectionalBlock
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.core.Direction

open class HorizontalFacingBlock(settings: Properties) : HorizontalDirectionalBlock(settings) {

    override fun codec(): MapCodec<out HorizontalFacingBlock> = CODEC

    init {
        this.registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH))
    }

    companion object {
        val CODEC = simpleCodec(::HorizontalFacingBlock)
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        val dir = ctx.getNearestLookingDirections().firstOrNull { it.axis != Direction.Axis.Y } ?: Direction.NORTH
        return defaultBlockState().setValue(FACING, dir.opposite)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(FACING)
    }
}