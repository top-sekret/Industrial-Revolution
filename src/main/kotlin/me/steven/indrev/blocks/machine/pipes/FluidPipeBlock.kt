package me.steven.indrev.blocks.machine.pipes

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.config.IRConfig
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.ServoNetworkState
import me.steven.indrev.utils.fluidStorageOf
import me.steven.indrev.utils.pack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.level.BlockGetter
import java.util.function.IntFunction

class FluidPipeBlock(settings: Properties, tier: Tier) : BasePipeBlock(settings, tier, Network.Type.FLUID) {
    override fun appendHoverText(
        stack: ItemStack?,
        world: BlockGetter?,
        tooltip: MutableList<Component>?,
        options: TooltipFlag?
    ) {
        tooltip?.add(
            translatable("gui.indrev.tooltip.maxTransferRate").withStyle(ChatFormatting.AQUA)
                .append(translatable("gui.indrev.tooltip.fluidsec", getMaxTransferRate()).withStyle(ChatFormatting.GRAY))
        )
    }

    override fun isConnectable(world: ServerLevel, pos: BlockPos, dir: Direction): Boolean {
        if (fluidStorageOf(world, pos, dir.opposite) != null) return true
        if ((type.getNetworkState(world) as ServoNetworkState<*>).hasServo(pos.relative(dir.opposite), dir))
            return true
        val blockEntity = world.getBlockEntity(pos) as? BasePipeBlockEntity ?: return false
        if (!blockEntity.blockState.`is`(this)) return false
        return blockEntity.connections[dir.opposite]!!.isConnectable()
    }

    private fun getMaxTransferRate() = when(tier) {
        Tier.MK1 -> IRConfig.cables.fluidPipeMk1
        Tier.MK2 -> IRConfig.cables.fluidPipeMk2
        Tier.MK3 -> IRConfig.cables.fluidPipeMk3
        else -> IRConfig.cables.fluidPipeMk4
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

        val DOWN_SHAPE: VoxelShape = box(6.0, 0.0, 6.0, 10.0, 6.0, 10.0)
        val UP_SHAPE: VoxelShape = box(6.0, 10.0, 6.0, 10.0, 16.0, 10.0)
        val SOUTH_SHAPE: VoxelShape = box(6.0, 6.0, 10.5, 10.0, 10.0, 16.0)
        val NORTH_SHAPE: VoxelShape = box(6.0, 6.0, 0.0, 10.0, 10.0, 6.0)
        val EAST_SHAPE: VoxelShape = box(10.0, 6.0, 6.0, 16.0, 10.0, 10.0)
        val WEST_SHAPE: VoxelShape = box(0.0, 6.0, 6.0, 6.0, 10.0, 10.0)

        val CENTER_SHAPE: VoxelShape = box(6.0, 6.0, 6.0, 10.0, 10.0, 10.0)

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