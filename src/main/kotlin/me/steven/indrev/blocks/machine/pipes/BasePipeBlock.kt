package me.steven.indrev.blocks.machine.pipes

import me.steven.indrev.utils.sidedSuccess
import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.items.misc.IRServoItem
import me.steven.indrev.networks.EndpointData
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.ServoNetworkState
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import me.steven.indrev.utils.component3
import me.steven.indrev.utils.toVec3d
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.world.Containers
import net.minecraft.core.NonNullList
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level

abstract class BasePipeBlock(settings: Properties, val tier: Tier, val type: Network.Type<*>) : Block(settings), EntityBlock {

    init {
        this.registerDefaultState(stateDefinition.any())
    }

    abstract fun getShape(blockEntity: BasePipeBlockEntity): VoxelShape

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? = BasePipeBlockEntity(type, tier, pos, state)

    override fun getCollisionShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape {
        val blockEntity = level.getBlockEntity(pos) as? BasePipeBlockEntity ?: return Shapes.empty()
        return if (blockEntity.coverState != null) Shapes.block()
        else getShape(blockEntity)
    }

    // 26.2: the selection outline / rendering shape comes from Block.getShape (the old getOutlineShape),
    // NOT from getCollisionShape — without this override the pipe outlines as a full cube.
    override fun getShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape {
        val blockEntity = level.getBlockEntity(pos) as? BasePipeBlockEntity ?: return Shapes.block()
        return if (blockEntity.coverState != null) Shapes.block()
        else getShape(blockEntity)
    }

    override fun hasDynamicShape(): Boolean = true

    override fun attack(state: BlockState, world: Level, pos: BlockPos, player: Player) {
        if (!world.isClientSide) {
            val blockEntity = world.getBlockEntity(pos) as? BasePipeBlockEntity ?: return
            if (blockEntity.coverState != null && player.mainHandItem.`is`(IRItemRegistry.WRENCH)) {
                val cover = blockEntity.coverState ?: return
                Containers.dropContents(world, pos, NonNullList.withSize(1, ItemStack(cover.block)))
                blockEntity.coverState = null
                blockEntity.setChanged()
                blockEntity.sync()
            }
        }
    }

    override fun useItemOn(itemStack: ItemStack, state: BlockState, world: Level, pos: BlockPos, player: Player, hand: InteractionHand, hit: BlockHitResult): InteractionResult {
        val handStack = player.getItemInHand(hand)
        val blockEntity = world.getBlockEntity(pos) as? BasePipeBlockEntity ?: return InteractionResult.FAIL

        val tryWrench = onWrench(state, world, pos, player, hand, hit)
        if (tryWrench.consumesAction()) return tryWrench
        else if (handStack.item is IRServoItem) return InteractionResult.PASS
        val item = handStack.item
        if (
            blockEntity.coverState == null
            && !player.isShiftKeyDown
            && isValidCover(handStack, world, pos)
        ) {
            val result = (item as BlockItem).block.getStateForPlacement(BlockPlaceContext(player, hand, handStack, hit))
            blockEntity.coverState = result
            if (!world.isClientSide) {
                blockEntity.setChanged()
                blockEntity.sync()
            }
            if (!player.abilities.instabuild)
                handStack.shrink(1)
            return sidedSuccess(world.isClientSide)
        }
        return InteractionResult.PASS
    }

    private fun isValidCover(stack: ItemStack, world: Level, pos: BlockPos): Boolean {
        val item = stack.item
        return !stack.isEmpty
            && item is BlockItem
            && item.block !is EntityBlock
            && item.block.defaultBlockState().isCollisionShapeFullBlock(world, pos)
    }

    private fun onWrench(state: BlockState,world: Level, pos: BlockPos,player: Player,   hand: InteractionHand, hit: BlockHitResult): InteractionResult {
        val handStack = player.getItemInHand(hand) ?: return InteractionResult.FAIL
        val blockEntity = world.getBlockEntity(pos) as? BasePipeBlockEntity ?: return InteractionResult.FAIL
        if (handStack.`is`(IndustrialRevolution.WRENCH_TAG) && world is ServerLevel) {
            val dir = getSideFromHit(hit.location, pos)
            val (x, y, z) = hit.location
            val networkState = type.getNetworkState(world)
            if (networkState is ServoNetworkState<*>) {
                if (dir != null) {
                    val data = networkState.removeEndpointData(pos, dir)
                    when (data?.type) {
                        EndpointData.Type.OUTPUT -> {
                            Containers.dropItemStack(world, x, y, z, ItemStack(IRItemRegistry.SERVO_OUTPUT))
                            return InteractionResult.SUCCESS
                        }
                        EndpointData.Type.RETRIEVER -> {
                            Containers.dropItemStack(world, x, y, z, ItemStack(IRItemRegistry.SERVO_RETRIEVER))
                            return InteractionResult.SUCCESS
                        }
                        else -> { }
                    }
                }
            }

            if (blockEntity.connections[dir]!!.isConnected())
                blockEntity.connections[dir] = ConnectionType.WRENCHED
            else
                blockEntity.connections[hit.direction] =
                    if (isConnectable(world, pos, hit.direction)) ConnectionType.CONNECTED else ConnectionType.NONE
            blockEntity.setChanged()
            blockEntity.sync()
            world.updateNeighborsAt(pos, state.block)
            Network.handleUpdate(networkState, pos)
            return sidedSuccess(world.isClientSide)
        }
        return InteractionResult.PASS
    }

    override fun affectNeighborsAfterRemoval(state: BlockState, level: ServerLevel, pos: BlockPos, movedByPiston: Boolean) {
        val networkState = type.getNetworkState(level)
        if (networkState is ServoNetworkState<*>) {
            Direction.values().forEach { dir ->
                val data = networkState.removeEndpointData(pos, dir)
                val (x, y, z) = pos.toVec3d()
                when (data?.type) {
                    EndpointData.Type.OUTPUT ->
                        Containers.dropItemStack(level, x, y, z, ItemStack(IRItemRegistry.SERVO_OUTPUT))
                    EndpointData.Type.RETRIEVER ->
                        Containers.dropItemStack(level, x, y, z, ItemStack(IRItemRegistry.SERVO_RETRIEVER))
                    else -> {
                    }
                }
            }
        }
        Network.handleBreak(networkState, pos)
    }

    /** Extra tooltip lines for this pipe's block item. */
    open fun appendExtraTooltip(builder: java.util.function.Consumer<net.minecraft.network.chat.Component>) {}

    abstract fun isConnectable(world: ServerLevel, pos: BlockPos, dir: Direction): Boolean

    override fun setPlacedBy(
        level: Level,
        pos: BlockPos,
        state: BlockState,
        placer: LivingEntity?,
        itemStack: ItemStack
    ) {
        super.setPlacedBy(level, pos, state, placer, itemStack)
        if (!level.isClientSide) {
            DIRECTIONS.forEach { facing ->
                updateConnection(level as ServerLevel, pos, pos.relative(facing), facing)
            }
            val networkState = type.getNetworkState(level as ServerLevel)
            Network.handleUpdate(networkState, pos)
        }
    }

    override fun neighborChanged(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        block: Block,
        orientation: net.minecraft.world.level.redstone.Orientation?,
        movedByPiston: Boolean
    ) {
        if (level is ServerLevel) {
            Direction.values().forEach { facing ->
                updateConnection(level, pos, pos.relative(facing), facing)
            }
        }
    }

    private fun updateConnection(world: ServerLevel, pos: BlockPos, neighborPos: BlockPos, facing: Direction) {
        val networkState = type.getNetworkState(world)
        val blockEntity = world.getBlockEntity(pos) as? BasePipeBlockEntity ?: return
        val before = blockEntity.connections[facing]
        val new = ConnectionType.getType(isConnectable(world, neighborPos, facing))
        val neighborBlockEntity = world.getBlockEntity(neighborPos) as? BasePipeBlockEntity
        if (before != new && before?.isConnectable() != false && new.isConnectable()) {
            neighborBlockEntity?.connections?.put(facing.opposite, new)
            neighborBlockEntity?.setChanged()
            neighborBlockEntity?.sync()
            blockEntity.connections[facing] = new
            blockEntity.setChanged()
            blockEntity.sync()
            Network.handleUpdate(networkState, pos)
        }
    }

    enum class ConnectionType(val id: Int) {
        NONE(-1), CONNECTED(0), WRENCHED(1);

        fun isConnected() = this == CONNECTED

        fun isConnectable() = this != WRENCHED

        companion object {
            fun getType(connects: Boolean) = if (connects) CONNECTED else NONE

            fun byId(id: Int): ConnectionType {
                return when (id) {
                    0 -> CONNECTED
                    1 -> WRENCHED
                    else -> NONE
                }
            }
        }
    }

    companion object {

        fun getSideFromHit(hit: Vec3, pos: BlockPos): Direction? {
            val x = hit.x - pos.x
            val y = hit.y - pos.y
            val z = hit.z - pos.z
            return when {
                y > 0.6625 -> Direction.UP
                y < 0.3375 -> Direction.DOWN
                x > 0.6793 -> Direction.EAST
                x < 0.3169 -> Direction.WEST
                z < 0.3169 -> Direction.NORTH
                z > 0.6625 -> Direction.SOUTH
                else -> null
            }
        }

        val DIRECTIONS = Direction.values()
    }
}