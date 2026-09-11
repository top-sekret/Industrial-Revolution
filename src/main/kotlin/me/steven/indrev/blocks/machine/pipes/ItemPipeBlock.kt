package me.steven.indrev.blocks.machine.pipes

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.config.IRConfig
import me.steven.indrev.gui.screenhandlers.pipes.PipeFilterScreenFactory
import me.steven.indrev.gui.screenhandlers.pipes.PipeFilterScreenHandler
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.ServoNetworkState
import me.steven.indrev.utils.itemStorageOf
import me.steven.indrev.utils.pack
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.ChatFormatting
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import java.util.function.IntFunction

class ItemPipeBlock(settings: Properties, tier: Tier) : BasePipeBlock(settings, tier, Network.Type.ITEM) {
    override fun appendHoverText(
        stack: ItemStack?,
        world: BlockGetter?,
        tooltip: MutableList<Component>?,
        options: TooltipFlag?
    ) {
        tooltip?.add(
            translatable("gui.indrev.tooltip.maxTransferRate").withStyle(ChatFormatting.AQUA)
                .append(translatable("gui.indrev.tooltip.itemsec", getMaxTransferRate()).withStyle(ChatFormatting.GRAY))
        )
    }

    override fun use(
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult
    ): InteractionResult {
        val dir = getSideFromHit(hit.location, pos)
        val blockEntity = world.getBlockEntity(pos) as? BasePipeBlockEntity ?: return InteractionResult.PASS
        if (hand == InteractionHand.MAIN_HAND && !world.isClientSide && player.getItemInHand(hand).isEmpty && dir != null && blockEntity.connections[dir]!!.isConnected()) {
            val type = Network.Type.ITEM
            val networkState = type.getNetworkState(world as ServerLevel)
            if (networkState.networksByPos.get(pos.asLong())?.containers?.containsKey(pos.relative(dir)) == true) {
                player.openMenu(PipeFilterScreenFactory(::PipeFilterScreenHandler, pos, dir))
                return InteractionResult.SUCCESS
            }
        }
        return super.use(state, world, pos, player, hand, hit)
    }

    override fun isConnectable(world: ServerLevel, pos: BlockPos, dir: Direction): Boolean {
        if (itemStorageOf(world, pos, dir.opposite) != null) return true
        if ((type.getNetworkState(world) as ServoNetworkState<*>).hasServo(pos.relative(dir.opposite), dir))
            return true
        val blockEntity = world.getBlockEntity(pos) as? BasePipeBlockEntity ?: return false
        if (!blockEntity.blockState.`is`(this)) return false
        return blockEntity.connections[dir.opposite]!!.isConnectable()
    }


    private fun getMaxTransferRate() = when(tier) {
        Tier.MK1 -> IRConfig.cables.itemPipeMk1
        Tier.MK2 -> IRConfig.cables.itemPipeMk2
        Tier.MK3 -> IRConfig.cables.itemPipeMk3
        else -> IRConfig.cables.itemPipeMk4
    }

    override fun getShape(blockEntity: BasePipeBlockEntity): VoxelShape {
        val directions = DIRECTIONS.filter { dir -> blockEntity.connections[dir] == ConnectionType.CONNECTED }
        return SHAPE_CACHE.get().computeIfAbsent(pack(directions).toInt(), IntFunction {
            var shape = CENTER_SHAPE
            directions.forEach { direction ->
                shape = Shapes.or(shape, getShape(direction))
            }
            shape
        })
    }

    companion object {

        val SHAPE_CACHE: ThreadLocal<Int2ObjectOpenHashMap<VoxelShape>> = ThreadLocal.withInitial {
            Int2ObjectOpenHashMap<VoxelShape>(64, 0.25f)
        }

        val DOWN_SHAPE: VoxelShape = box(6.5, 0.0, 6.5, 9.5, 6.5, 9.5)
        val UP_SHAPE: VoxelShape = box(6.5, 9.5, 6.5, 9.5, 16.0, 9.5)
        val SOUTH_SHAPE: VoxelShape = box(6.5, 6.5, 9.5, 9.5, 9.5, 16.0)
        val NORTH_SHAPE: VoxelShape = box(6.5, 6.5, 0.0, 9.5, 9.5, 6.5)
        val EAST_SHAPE: VoxelShape = box(9.5, 6.5, 6.5, 16.0, 9.5, 9.5)
        val WEST_SHAPE: VoxelShape = box(0.0, 6.5, 6.5, 6.5, 9.5, 9.5)

        val CENTER_SHAPE: VoxelShape = box(6.5, 6.5, 6.5, 9.5, 9.5, 9.5)

        private fun getShape(direction: Direction): VoxelShape {
            var shape = Shapes.empty()
            if (direction == Direction.NORTH) shape = NORTH_SHAPE
            if (direction == Direction.SOUTH) shape = SOUTH_SHAPE
            if (direction == Direction.EAST) shape = EAST_SHAPE
            if (direction == Direction.WEST) shape = WEST_SHAPE
            if (direction == Direction.UP) shape = UP_SHAPE
            if (direction == Direction.DOWN) shape = DOWN_SHAPE
            return shape
        }

    }
}