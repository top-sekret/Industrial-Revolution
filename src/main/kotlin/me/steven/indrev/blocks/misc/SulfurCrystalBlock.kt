package me.steven.indrev.blocks.misc

import me.steven.indrev.registry.IRItemRegistry
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.item.Item
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.redstone.Orientation
import net.minecraft.world.phys.shapes.BooleanOp
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import java.util.stream.Stream

class SulfurCrystalBlock(settings: Properties) : Block(settings) {

    init {
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP))
    }

    override fun getCollisionShape(
        state: BlockState,
        level: net.minecraft.world.level.BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = when (state.getValue(FACING)) {
        Direction.DOWN -> DOWN_SHAPE
        Direction.NORTH -> NORTH_SHAPE
        Direction.SOUTH -> SOUTH_SHAPE
        Direction.WEST -> WEST_SHAPE
        Direction.EAST -> EAST_SHAPE
        else -> UP_SHAPE
    }

    // 26.2: the selection outline reads getShape (not getCollisionShape); mirror the custom shape.
    override fun getShape(
        state: BlockState,
        level: net.minecraft.world.level.BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = getCollisionShape(state, level, pos, context)

    override fun neighborChanged(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        block: Block,
        orientation: Orientation?,
        movedByPiston: Boolean
    ) {
        if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true)
        }
    }

    override fun canSurvive(state: BlockState, world: LevelReader, pos: BlockPos): Boolean {
        val direction = state.getValue(FACING)
        val blockPos = pos.relative(direction.opposite)
        val blockState = world.getBlockState(blockPos)
        return blockState.isFaceSturdy(world, blockPos, direction)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(FACING)
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        return defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection().opposite)
    }

    override fun asItem(): Item {
        return IRItemRegistry.SULFUR_CRYSTAL_ITEM
    }

    companion object {
        val FACING: EnumProperty<Direction> = BlockStateProperties.FACING
        private val UP_SHAPE: VoxelShape = Stream.of(
            box(2.0, 5.0, 4.0, 3.0, 6.0, 5.0),
            box(2.0, 4.0, 4.0, 4.0, 5.0, 6.0),
            box(1.0, 0.0, 3.0, 4.0, 4.0, 6.0),
            box(3.0, 0.0, 2.0, 5.0, 1.0, 4.0),
            box(0.0, 0.0, 5.0, 2.0, 2.0, 7.0),
            box(10.0, 0.0, 1.0, 12.0, 1.0, 3.0),
            box(11.0, 0.0, 2.0, 14.0, 4.0, 5.0),
            box(11.0, 4.0, 2.0, 13.0, 5.0, 4.0),
            box(12.0, 5.0, 3.0, 13.0, 6.0, 4.0),
            box(13.0, 0.0, 4.0, 15.0, 2.0, 6.0),
            box(6.0, 0.0, 7.0, 8.0, 2.0, 10.0),
            box(7.0, 0.0, 8.0, 12.0, 5.0, 13.0),
            box(8.0, 5.0, 9.0, 11.0, 8.0, 12.0),
            box(9.0, 8.0, 10.0, 10.0, 10.0, 11.0),
            box(11.0, 0.0, 12.0, 14.0, 3.0, 15.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()

        private val DOWN_SHAPE: VoxelShape = Stream.of(
            box(13.0, 11.0, 4.0, 14.0, 12.0, 5.0),
            box(12.0, 12.0, 4.0, 14.0, 13.0, 6.0),
            box(12.0, 13.0, 3.0, 15.0, 17.0, 6.0),
            box(11.0, 16.0, 2.0, 13.0, 17.0, 4.0),
            box(14.0, 15.0, 5.0, 16.0, 17.0, 7.0),
            box(4.0, 16.0, 1.0, 6.0, 17.0, 3.0),
            box(2.0, 13.0, 2.0, 5.0, 17.0, 5.0),
            box(3.0, 12.0, 2.0, 5.0, 13.0, 4.0),
            box(3.0, 11.0, 3.0, 4.0, 12.0, 4.0),
            box(1.0, 15.0, 4.0, 3.0, 17.0, 6.0),
            box(8.0, 15.0, 7.0, 10.0, 17.0, 10.0),
            box(4.0, 12.0, 8.0, 9.0, 17.0, 13.0),
            box(5.0, 9.0, 9.0, 8.0, 12.0, 12.0),
            box(6.0, 7.0, 10.0, 7.0, 9.0, 11.0),
            box(2.0, 14.0, 12.0, 5.0, 17.0, 15.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()

        private val EAST_SHAPE: VoxelShape = Stream.of(
            box(5.0, 11.0, 13.0, 6.0, 12.0, 14.0),
            box(4.0, 10.0, 12.0, 5.0, 12.0, 14.0),
            box(0.0, 10.0, 12.0, 4.0, 13.0, 15.0),
            box(0.0, 12.0, 11.0, 1.0, 14.0, 13.0),
            box(0.0, 9.0, 14.0, 2.0, 11.0, 16.0),
            box(0.0, 13.0, 4.0, 1.0, 15.0, 6.0),
            box(0.0, 11.0, 2.0, 4.0, 14.0, 5.0),
            box(4.0, 12.0, 3.0, 5.0, 14.0, 5.0),
            box(5.0, 12.0, 3.0, 6.0, 13.0, 4.0),
            box(0.0, 10.0, 1.0, 2.0, 12.0, 3.0),
            box(0.0, 6.0, 8.0, 2.0, 9.0, 10.0),
            box(0.0, 3.0, 4.0, 5.0, 8.0, 9.0),
            box(5.0, 4.0, 5.0, 8.0, 7.0, 8.0),
            box(8.0, 5.0, 6.0, 10.0, 6.0, 7.0),
            box(0.0, 1.0, 2.0, 3.0, 4.0, 5.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()

        private val SOUTH_SHAPE: VoxelShape = Stream.of(
            box(1.0, 4.0, 0.0, 3.0, 6.0, 2.0),
            box(3.0, 3.0, 5.0, 4.0, 4.0, 6.0),
            box(3.0, 2.0, 4.0, 5.0, 4.0, 5.0),
            box(2.0, 2.0, 0.0, 5.0, 5.0, 4.0),
            box(4.0, 1.0, 0.0, 6.0, 3.0, 1.0),
            box(11.0, 2.0, 0.0, 13.0, 4.0, 1.0),
            box(12.0, 3.0, 0.0, 15.0, 6.0, 4.0),
            box(12.0, 4.0, 4.0, 14.0, 6.0, 5.0),
            box(13.0, 4.0, 5.0, 14.0, 5.0, 6.0),
            box(14.0, 5.0, 0.0, 16.0, 7.0, 2.0),
            box(8.0, 7.0, 0.0, 10.0, 10.0, 2.0),
            box(4.0, 8.0, 0.0, 9.0, 13.0, 5.0),
            box(5.0, 9.0, 5.0, 8.0, 12.0, 8.0),
            box(6.0, 10.0, 8.0, 7.0, 11.0, 10.0),
            box(2.0, 12.0, 0.0, 5.0, 15.0, 3.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()

        private val NORTH_SHAPE: VoxelShape = Stream.of(
            box(13.0, 4.0, 14.0, 15.0, 6.0, 16.0),
            box(12.0, 3.0, 10.0, 13.0, 4.0, 11.0),
            box(11.0, 2.0, 11.0, 13.0, 4.0, 12.0),
            box(11.0, 2.0, 12.0, 14.0, 5.0, 16.0),
            box(10.0, 1.0, 15.0, 12.0, 3.0, 16.0),
            box(3.0, 2.0, 15.0, 5.0, 4.0, 16.0),
            box(1.0, 3.0, 12.0, 4.0, 6.0, 16.0),
            box(2.0, 4.0, 11.0, 4.0, 6.0, 12.0),
            box(2.0, 4.0, 10.0, 3.0, 5.0, 11.0),
            box(0.0, 5.0, 14.0, 2.0, 7.0, 16.0),
            box(6.0, 7.0, 14.0, 8.0, 10.0, 16.0),
            box(7.0, 8.0, 11.0, 12.0, 13.0, 16.0),
            box(8.0, 9.0, 8.0, 11.0, 12.0, 11.0),
            box(9.0, 10.0, 6.0, 10.0, 11.0, 8.0),
            box(11.0, 12.0, 13.0, 14.0, 15.0, 16.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()

        private val WEST_SHAPE: VoxelShape = Stream.of(
            box(10.0, 11.0, 2.0, 11.0, 12.0, 3.0),
            box(11.0, 10.0, 2.0, 12.0, 12.0, 4.0),
            box(12.0, 10.0, 1.0, 16.0, 13.0, 4.0),
            box(15.0, 12.0, 3.0, 16.0, 14.0, 5.0),
            box(14.0, 9.0, 0.0, 16.0, 11.0, 2.0),
            box(15.0, 13.0, 10.0, 16.0, 15.0, 12.0),
            box(12.0, 11.0, 11.0, 16.0, 14.0, 14.0),
            box(11.0, 12.0, 11.0, 12.0, 14.0, 13.0),
            box(10.0, 12.0, 12.0, 11.0, 13.0, 13.0),
            box(14.0, 10.0, 13.0, 16.0, 12.0, 15.0),
            box(14.0, 6.0, 6.0, 16.0, 9.0, 8.0),
            box(11.0, 3.0, 7.0, 16.0, 8.0, 12.0),
            box(8.0, 4.0, 8.0, 11.0, 7.0, 11.0),
            box(6.0, 5.0, 9.0, 8.0, 6.0, 10.0),
            box(13.0, 1.0, 11.0, 16.0, 4.0, 14.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()
    }
}
