package me.steven.indrev.blocks.misc

import me.steven.indrev.blockentities.Syncable
import me.steven.indrev.blockentities.storage.TankBlockEntity
import me.steven.indrev.components.FluidComponent
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.utils.*
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.stats.Stats
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.shapes.BooleanOp
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.chunk.ChunkAccess
import java.util.stream.Stream

class TankBlock(settings: Properties) : Block(settings), EntityBlock {

    init {
        this.registerDefaultState(stateDefinition.any().setValue(UP, false).setValue(DOWN, false))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>?) {
        builder?.add(UP, DOWN)
    }

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = TankBlockEntity(pos, state)

    override fun <T : BlockEntity?> getTicker(
        world: Level,
        state: BlockState?,
        type: BlockEntityType<T>?
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide) null
        else BlockEntityTicker { world, pos, state, blockEntity -> TankBlockEntity.tick(world, pos, state, blockEntity as TankBlockEntity) }
    }

    override fun getShape(
        state: BlockState,
        world: BlockGetter?,
        pos: BlockPos?,
        context: CollisionContext?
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

    override fun use(
        state: BlockState?,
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
            if (res == 0L)
                res = StorageUtil.move(inHand, storage, { true }, Long.MAX_VALUE, null)
            return if (res > 0) InteractionResult.SUCCESS else InteractionResult.PASS
        }
        return InteractionResult.CONSUME
    }

    override fun playerDestroy(
        world: Level?,
        player: Player?,
        pos: BlockPos?,
        state: BlockState?,
        blockEntity: BlockEntity?,
        toolStack: ItemStack?
    ) {
        if (world?.isClientSide == true) return
        player?.awardStat(Stats.BLOCK_MINED.get(this))
        player?.causeFoodExhaustion(0.005f)
        writeNbtComponents(world, player, pos, state, blockEntity, toolStack)
    }

    override fun onRemove(
        state: BlockState?,
        world: Level,
        pos: BlockPos,
        newState: BlockState?,
        moved: Boolean
    ) {
        super.onRemove(state, world, pos, newState, moved)
    }

    fun writeNbtComponents(
        world: Level?,
        player: Player?,
        pos: BlockPos?,
        state: BlockState?,
        blockEntity: BlockEntity?,
        toolStack: ItemStack?
    ) {
        if (world is ServerLevel) {
            getDrops(state, world, pos, blockEntity, player, toolStack).forEach { stack ->
                if (blockEntity is TankBlockEntity) {
                    val tag = stack.orCreateTag
                    blockEntity.fluidComponent.toTag(tag)
                }
                popResource(world, pos, stack)
            }
            state!!.spawnAfterBreak(world, pos, toolStack, true)
        }
    }

    override fun updateShape(
        state: BlockState,
        direction: Direction?,
        newState: BlockState,
        world: LevelAccessor,
        pos: BlockPos,
        posFrom: BlockPos
    ): BlockState {
        if (world.isClientSide) return state
        val connects = isConnectable(world as Level, pos, posFrom)
        return when (direction) {
            Direction.UP -> state.setValue(UP, newState.`is`(this) && newState.getValue(DOWN) && connects)
            Direction.DOWN -> state.setValue(DOWN, newState.`is`(this) && newState.getValue(UP) && connects)
            else -> state
        }
    }

    override fun setPlacedBy(
        world: Level,
        pos: BlockPos,
        state: BlockState,
        placer: LivingEntity?,
        itemStack: ItemStack?
    ) {
        val tag = itemStack?.tag
        if (world.isClientSide) return
        val tankEntity = world.getBlockEntity(pos) as? TankBlockEntity ?: return
        if (tag?.isEmpty == false) {
            tankEntity.fluidComponent.fromTag(tag)
        }
    }

    override fun appendHoverText(
        stack: ItemStack?,
        world: BlockGetter?,
        tooltip: MutableList<Component>?,
        options: TooltipFlag?
    ) {
        val tag = stack?.tag
        val tanksTag = tag?.getCompound("tanks") ?: return
        val volume = tanksTag.allKeys?.map { key ->
            val tankTag = tanksTag.getCompound(key).getCompound("fluids")
            IRFluidAmount(FluidVariant.fromNbt(tankTag.getCompound("variant")), tankTag.getLong("amt"))
        }?.firstOrNull() ?: return
        tooltip?.addAll(getTooltip(volume.resource, volume.amount, bucket*8))
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        val blockPos = ctx.clickedPos
        val world = ctx.level
        val fluidComponent = FluidComponent({ object : Syncable{
            override fun markForUpdate(condition: () -> Boolean) {
                TODO("Not yet implemented")
            }
        } }, bucket, 1)
        if (ctx.itemInHand.tag != null && !ctx.itemInHand.tag!!.isEmpty)
            fluidComponent.fromTag(ctx.itemInHand.tag)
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

    override fun getCloneItemStack(world: BlockGetter?, pos: BlockPos?, state: BlockState?): ItemStack {
        val stack = super.getCloneItemStack(world, pos, state)
        val blockEntity = world?.getBlockEntity(pos) as? TankBlockEntity ?: return stack
        blockEntity.fluidComponent.toTag(stack.orCreateTag)
        return stack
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