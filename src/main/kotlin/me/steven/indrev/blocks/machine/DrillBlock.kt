package me.steven.indrev.blocks.machine

import me.steven.indrev.blockentities.miningrig.DrillBlockEntity
import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.util.StringRepresentable
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.ScheduledTickAccess
import net.minecraft.util.RandomSource

open class DrillBlock private constructor(settings: Properties, val part: DrillPart) : Block(settings) {

    init {
        this.registerDefaultState(stateDefinition.any().setValue(WORKING, false))
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        val middle = ctx.level.getBlockState(ctx.clickedPos.above())
        val top = ctx.level.getBlockState(ctx.clickedPos.above(2))
        return if (middle.canBeReplaced(ctx) && top.canBeReplaced(ctx)) defaultBlockState() else null
    }

    override fun setPlacedBy(
        level: Level,
        pos: BlockPos,
        state: BlockState,
        placer: LivingEntity?,
        itemStack: ItemStack
    ) {
        level.setBlockAndUpdate(pos.above(2), DRILL_TOP.defaultBlockState())
        level.setBlockAndUpdate(pos.above(), DRILL_MIDDLE.defaultBlockState())
    }

    override fun useItemOn(
        itemStack: ItemStack,
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult
    ): InteractionResult {
        if (!world.isClientSide) {
            val blockEntity = world.getBlockEntity(part.getBlockEntityPos(pos)) as? DrillBlockEntity ?: return InteractionResult.PASS
            (player as? ServerPlayer)?.openMenu(blockEntity)
        }
        return InteractionResult.CONSUME
    }

    override fun useWithoutItem(
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hit: BlockHitResult
    ): InteractionResult {
        if (!world.isClientSide) {
            val blockEntity = world.getBlockEntity(part.getBlockEntityPos(pos)) as? DrillBlockEntity ?: return InteractionResult.PASS
            (player as? ServerPlayer)?.openMenu(blockEntity)
        }
        return InteractionResult.CONSUME
    }

    override fun updateShape(
        state: BlockState,
        level: LevelReader,
        ticks: ScheduledTickAccess,
        pos: BlockPos,
        directionToNeighbour: Direction,
        neighbourPos: BlockPos,
        neighbourState: BlockState,
        random: RandomSource
    ): BlockState {
        return if (neighbourState.block is DrillBlock) state.setValue(WORKING, neighbourState.getValue(WORKING))
        else if (!part.test(level, pos)) Blocks.AIR.defaultBlockState()
        else state
    }

    override fun playerWillDestroy(level: Level, pos: BlockPos, state: BlockState, player: Player): BlockState {
        if (!level.isClientSide && player.isCreative && part != DrillPart.BOTTOM) {
            val bottom = part.getBlockEntityPos(pos)
            level.setBlockAndUpdate(bottom, Blocks.AIR.defaultBlockState())
        }
        return super.playerWillDestroy(level, pos, state, player)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(WORKING)
    }

    enum class DrillPart(val str: String) : StringRepresentable {
        TOP("top") {
            override fun test(world: LevelReader, pos: BlockPos): Boolean {
                return world.getBlockState(pos.below()).`is`(DRILL_MIDDLE)
                        && world.getBlockState(pos.below(2)).`is`(DRILL_BOTTOM)
            }

            override fun getBlockEntityPos(pos: BlockPos): BlockPos = pos.below(2)
        },
        MIDDLE("middle") {
            override fun test(world: LevelReader, pos: BlockPos): Boolean {
                return world.getBlockState(pos.above()).`is`(DRILL_TOP)
                        && world.getBlockState(pos.below()).`is`(DRILL_BOTTOM)
            }
            override fun getBlockEntityPos(pos: BlockPos): BlockPos = pos.below()
        },
        BOTTOM("bottom") {
            override fun test(world: LevelReader, pos: BlockPos): Boolean {
                return world.getBlockState(pos.above()).`is`(DRILL_MIDDLE)
                        && world.getBlockState(pos.above(2)).`is`(DRILL_TOP)
            }

            override fun getBlockEntityPos(pos: BlockPos): BlockPos = pos
        };

        abstract fun test(world: LevelReader, pos: BlockPos): Boolean

        abstract fun getBlockEntityPos(pos: BlockPos): BlockPos

        override fun getSerializedName(): String = str
    }

    class TopDrillBlock(settings: Properties) : DrillBlock(settings, DrillPart.TOP)

    class MiddleDrillBlock(settings: Properties) : DrillBlock(settings, DrillPart.MIDDLE)

    class BottomDrillBlock(settings: Properties) : DrillBlock(settings, DrillPart.BOTTOM), EntityBlock {

        override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = DrillBlockEntity(pos, state)

        override fun <T : BlockEntity> getTicker(
            world: Level,
            state: BlockState,
            type: BlockEntityType<T>
        ): BlockEntityTicker<T>? {
            return if (world.isClientSide) null
            else BlockEntityTicker { world, pos, state, blockEntity -> DrillBlockEntity.tick(world, pos, state, blockEntity as DrillBlockEntity) }
        }
    }

    companion object {
        private val DRILL_TOP by lazy { IRBlockRegistry.DRILL_TOP }
        private val DRILL_MIDDLE by lazy { IRBlockRegistry.DRILL_MIDDLE }
        private val DRILL_BOTTOM by lazy { IRBlockRegistry.DRILL_BOTTOM }
        val WORKING: BooleanProperty = BooleanProperty.create("working")
    }
}
