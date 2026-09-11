package me.steven.indrev.blocks

import me.steven.indrev.blockentities.solarpowerplant.HeliostatBlockEntity
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.Mth
import net.minecraft.world.level.Level

class HeliostatBlock(settings: Properties) : Block(settings), EntityBlock {

    override fun getRenderShape(state: BlockState?): RenderShape = RenderShape.ENTITYBLOCK_ANIMATED

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = HeliostatBlockEntity(pos, state)

    override fun <T : BlockEntity?> getTicker(
        world: Level,
        state: BlockState?,
        type: BlockEntityType<T>?
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide) null
        else return BlockEntityTicker { world, pos, state, blockEntity ->
            HeliostatBlockEntity.tick(world, pos, state, blockEntity as? HeliostatBlockEntity ?: return@BlockEntityTicker)
        }
    }

    companion object {
        private const val RAD2DEG = 57.2957763671875

        fun getYaw(origin: BlockPos, target: BlockPos): Float {
            val xOffset = target.x + 0.0 - origin.x.toDouble() + 0.0
            val zOffset = target.z + 0.0 - origin.z.toDouble() + 0.0
            return Mth.wrapDegrees((Mth.atan2(zOffset, xOffset) * RAD2DEG).toFloat() - 90.0f)
        }

        fun getPitch(origin: BlockPos, target: BlockPos): Float {
            val xOffset = target.x + 0.0f - origin.x.toFloat() + 0.0f
            val yOffset = target.y + 0.0f - origin.y.toFloat() + 0.0f
            val zOffset = target.z + 0.0f - origin.z.toFloat() + 0.0f
            val g = Mth.sqrt(xOffset * xOffset + zOffset * zOffset).toDouble()
            return Mth.wrapDegrees((-(Mth.atan2(yOffset.toDouble(), g) * RAD2DEG)).toFloat())
        }


        fun findConnectingHeliostats(origin: BlockPos, world: Level, scanned: MutableSet<Long>, positions: MutableSet<Long>) {
            Direction.values().forEach { dir ->
                val off = origin.relative(dir)
                if (scanned.add(off.asLong()) && world.isStateAtPosition(off) { state -> state.block is HeliostatBlock }) {
                    positions.add(off.asLong())
                    findConnectingHeliostats(off, world, scanned, positions)
                }
            }
        }
    }
}