package me.steven.indrev.blocks.misc

import me.steven.indrev.blockentities.Syncable
import me.steven.indrev.blockentities.storage.TankBlockEntity
import me.steven.indrev.components.FluidComponent
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.utils.*
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
import net.minecraft.nbt.CompoundTag
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.stats.Stats
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.shapes.BooleanOp
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.ScheduledTickAccess
import net.minecraft.world.level.chunk.ChunkAccess
import net.minecraft.util.RandomSource
import java.util.stream.Stream

class TankBlock(settings: Properties) : Block(settings), EntityBlock {

    init {
        this.registerDefaultState(stateDefinition.any().setValue(UP, false).setValue(DOWN, false))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(UP, DOWN)
    }

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = TankBlockEntity(pos, state)

    override fun <T : BlockEntity> getTicker(
        world: Level,
        state: BlockState,
        type: BlockEntityType<T>
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide) null
        else BlockEntityTicker { world, pos, state, blockEntity -> TankBlockEntity.tick(world, pos, state, blockEntity as TankBlockEntity) }
    }

    override fun getCollisionShape(
        state: BlockState,
        level: net.minecraft.world.level.BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape {
        val isDown = state.getValue(DOWN)
        val isUp = state.getValue(UP)
        return when {
            !isUp && !isDown -> SINGLE_TANK_SHAPE
            isUp && !isDown -> TANK_UP_SHAPE
            !isUp && isDown -> TANK_DOWN_SHAPE
            else -> TANK_BOTH_SHAPE
        }
    }

    // 26.2: the selection outline reads getShape (not getCollisionShape); mirror the custom shape.
    override fun getShape(
        state: BlockState,
        level: net.minecraft.world.level.BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = getCollisionShape(state, level, pos, context)

    override fun useItemOn(
        itemStack: ItemStack,
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult
    ): InteractionResult {
        if (world is ServerLevel) {
            val storage = fluidStorageOf(world, pos, hit.direction)
            val inHand = ContainerItemContext.ofPlayerHand(player, hand).find(FluidStorage.ITEM)
            var res = StorageUtil.move(storage, inHand, { true }, Long.MAX_VALUE, null)
            if (res > 0)
                world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F)
            if (res == 0L) {
                res = StorageUtil.move(inHand, storage, { true }, Long.MAX_VALUE, null)
                if (res > 0)
                    world.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F)
            }
            return if (res > 0) InteractionResult.SUCCESS else InteractionResult.PASS
        }
        return InteractionResult.CONSUME
    }

    override fun playerDestroy(
        level: ServerLevel,
        player: ServerPlayer,
        pos: BlockPos,
        state: BlockState,
        blockEntity: BlockEntity?,
        destroyedWith: ItemStack
    ) {
        if (level.isClientSide) return
        player.awardStat(Stats.BLOCK_MINED.get(this))
        player.causeFoodExhaustion(0.005f)
        writeNbtComponents(level, player, pos, state, blockEntity, destroyedWith)
    }

    fun writeNbtComponents(
        world: Level?,
        player: Player?,
        pos: BlockPos?,
        state: BlockState?,
        blockEntity: BlockEntity?,
        toolStack: ItemStack?
    ) {
        if (world is ServerLevel && state != null && pos != null) {
            getDrops(state, world, pos, blockEntity, player, toolStack ?: ItemStack.EMPTY).forEach { stack ->
                if (blockEntity is TankBlockEntity) {
                    val tag = CompoundTag()
                    blockEntity.fluidComponent.toTag(tag)
                    stack.set(me.steven.indrev.components.IRDataComponents.TANK_DATA, tag)
                }
                popResource(world, pos, stack)
            }
            state.spawnAfterBreak(world, pos, toolStack ?: ItemStack.EMPTY, true)
        }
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
        if (level.isClientSide) return state
        val connects = isConnectable(level as Level, pos, neighbourPos)
        return when (directionToNeighbour) {
            Direction.UP -> state.setValue(UP, neighbourState.`is`(this) && neighbourState.getValue(DOWN) && connects)
            Direction.DOWN -> state.setValue(DOWN, neighbourState.`is`(this) && neighbourState.getValue(UP) && connects)
            else -> state
        }
    }

    override fun setPlacedBy(
        level: Level,
        pos: BlockPos,
        state: BlockState,
        placer: LivingEntity?,
        itemStack: ItemStack
    ) {
        val tag = itemStack.components[me.steven.indrev.components.IRDataComponents.TANK_DATA]
        if (level.isClientSide) return
        val tankEntity = level.getBlockEntity(pos) as? TankBlockEntity ?: return
        if (tag != null && !tag.isEmpty) {
            tankEntity.fluidComponent.fromTag(tag)
        }
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        val blockPos = ctx.clickedPos
        val world = ctx.level
        val fluidComponent = FluidComponent({ object : Syncable{
            override fun markForUpdate(condition: () -> Boolean) {
                TODO("Not yet implemented")
            }
        } }, bucket, 1)
        val handTag = ctx.itemInHand.components[me.steven.indrev.components.IRDataComponents.TANK_DATA]
        if (handTag != null && !handTag.isEmpty)
            fluidComponent.fromTag(handTag)
        val connectsUp = isConnectable(world, fluidComponent, blockPos.above())
        val connectsDown = isConnectable(world, fluidComponent, blockPos.below())
        return defaultBlockState()
            .setValue(UP, connectsUp && (!connectsDown || isConnectable(world, blockPos.below(), blockPos.above())))
            .setValue(DOWN, connectsDown && (!connectsUp || isConnectable(world, blockPos.above(), blockPos.below())))
    }

    private fun isConnectable(world: Level, pos: BlockPos, other: BlockPos): Boolean {
        if (world.isClientSide) return false
        val firstInv = fluidStorageOf(world, pos, Direction.UP) as? TankBlockEntity.CombinedTankStorage ?: return false
        val secondInv = fluidStorageOf(world, pos, Direction.DOWN)  as? TankBlockEntity.CombinedTankStorage ?: return false
        return if (firstInv.initialFluid.isBlank || secondInv.initialFluid.isBlank) true
        else firstInv.initialFluid == secondInv.initialFluid
    }

    private fun isConnectable(world: Level, firstInv: FluidComponent, other: BlockPos): Boolean {
        if (world.isClientSide) return false
        val secondInv = fluidStorageOf(world, other, Direction.UP)  as? TankBlockEntity.CombinedTankStorage ?: return false
        return if (firstInv[0].isEmpty || secondInv.initialFluid.isBlank) true
        else firstInv[0].variant == secondInv.initialFluid
    }

    companion object {

        val UP: BooleanProperty = BooleanProperty.create("up")
        val DOWN: BooleanProperty = BooleanProperty.create("down")

        val SINGLE_TANK_SHAPE = Stream.of(
            box(1.0, 14.0, 1.0, 15.0, 15.0, 15.0),
            box(1.0, 0.0, 1.0, 15.0, 1.0, 15.0),
            box(14.0, 1.0, 14.0, 15.0, 14.0, 15.0),
            box(1.0, 1.0, 14.0, 2.0, 14.0, 15.0),
            box(1.0, 1.0, 1.0, 2.0, 14.0, 2.0),
            box(14.0, 1.0, 1.0, 15.0, 14.0, 2.0),
            box(14.5, 1.0, 1.5, 14.7, 14.0, 14.5),
            box(1.5, 1.0, 1.5, 1.7, 14.0, 14.5),
            box(1.5, 1.0, 1.5, 14.5, 14.0, 1.7),
            box(1.5, 1.0, 14.5, 14.5, 14.0, 14.7)
        ).reduce { v1, v2 -> Shapes.join(v1, v2, BooleanOp.OR) }.get()

        val TANK_DOWN_SHAPE = Stream.of(
            box(1.0, 14.0, 1.0, 15.0, 15.0, 15.0),
            box(14.0, 0.0, 14.0, 15.0, 15.0, 15.0),
            box(1.0, 0.0, 14.0, 2.0, 15.0, 15.0),
            box(1.0, 0.0, 1.0, 2.0, 15.0, 2.0),
            box(14.0, 0.0, 1.0, 15.0, 15.0, 2.0),
            box(14.5, 0.0, 1.5, 14.7, 15.0, 14.5),
            box(1.5, 0.0, 1.5, 1.7, 15.0, 14.5),
            box(1.5, 0.0, 1.5, 14.5, 15.0, 1.7),
            box(1.5, 0.0, 14.5, 14.5, 15.0, 14.7)
        ).reduce { v1, v2 -> Shapes.join(v1, v2, BooleanOp.OR) }.get()

        val TANK_UP_SHAPE = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 1.0, 15.0),
            box(14.0, 1.0, 14.0, 15.0, 16.0, 15.0),
            box(1.0, 1.0, 14.0, 2.0, 16.0, 15.0),
            box(1.0, 1.0, 1.0, 2.0, 16.0, 2.0),
            box(1.04, 1.0, 1.0, 15.0, 16.0, 2.0),
            box(14.5, 1.0, 1.5, 14.7, 16.0, 14.5),
            box(1.5, 1.0, 1.5, 1.7, 16.0, 14.5),
            box(1.5, 1.0, 1.5, 14.5, 16.0, 1.7),
            box(1.5, 1.0, 14.5, 14.5, 16.0, 14.7)
        ).reduce { v1, v2 -> Shapes.join(v1, v2, BooleanOp.OR) }.get()

        val TANK_BOTH_SHAPE = Stream.of(
            box(14.0, 0.0, 14.0, 15.0, 16.0, 15.0),
            box(1.0, 0.0, 14.0, 2.0, 16.0, 15.0),
            box(1.0, 0.0, 1.0, 2.0, 16.0, 2.0),
            box(14.0, 0.0, 1.0, 15.0, 16.0, 2.0),
            box(14.5, 0.0, 1.5, 14.7, 16.0, 14.5),
            box(1.5, 0.0, 1.5, 1.7, 16.0, 14.5),
            box(1.5, 0.0, 1.5, 14.5, 16.0, 1.7),
            box(1.5, 0.0, 14.5, 14.5, 16.0, 14.7)
        ).reduce { v1, v2 -> Shapes.join(v1, v2, BooleanOp.OR) }.get()

        fun findAllTanks(chunk: ChunkAccess, blockState: BlockState, pos: BlockPos, scanned: MutableSet<BlockPos>, to: TankBlockEntity.CombinedTankStorage) {
            if (blockState.`is`(IRBlockRegistry.TANK_BLOCK) && scanned.add(pos)) {
                to.add((chunk.getBlockEntity(pos) as TankBlockEntity))

                if (blockState.getValue(UP))
                    findAllTanks(chunk, chunk.getBlockState(pos.above()), pos.above(), scanned, to)
                if (blockState.getValue(DOWN))
                    findAllTanks(chunk, chunk.getBlockState(pos.below()), pos.below(), scanned, to)
            }
        }
    }
}
