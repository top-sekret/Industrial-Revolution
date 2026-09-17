package me.steven.indrev.blocks.misc

import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.core.Direction

open class VerticalFacingBlock(settings: Properties) : Block(settings) {

    init {
        this.registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(FACING)
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        val player = ctx.player ?: return null
        return defaultBlockState().setValue(FACING, Direction.orderedByNearest(player).firstOrNull { it.axis.isVertical }?.opposite ?: Direction.UP)
    }

    companion object {
        val FACING = EnumProperty.create("facing", Direction::class.java, Direction.UP, Direction.DOWN)
    }
}