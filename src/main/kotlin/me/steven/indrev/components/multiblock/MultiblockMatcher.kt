package me.steven.indrev.components.multiblock

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Rotation
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level
import net.minecraft.world.level.chunk.ChunkAccess

class MultiblockMatcher(val definition: StructureDefinition) {

    var builtId: StructureIdentifier? = null
    val matches get() = builtId != null

    fun update(world: Level, pos: BlockPos, state: BlockState) {
        if (builtId == null || !isBuilt(world, pos, state, definition.holder.variants[builtId]!!)) {
            builtId = getBuiltStructureId(world, pos, state)
        }
    }

    fun getBuiltStructureId(world: Level, pos: BlockPos, state: BlockState): StructureIdentifier? {
        return definition.holder.variants
            .filter { (_, structure) -> isBuilt(world, pos, state, structure) }
            .map { it.key }
            .firstOrNull()
    }

    fun isBuilt(world: Level, pos: BlockPos, state: BlockState, map: Map<BlockPos, BlockStateFilter>): Boolean {
        var currentChunk: ChunkAccess = world.getChunk(pos)
        if (world.isOutsideBuildHeight(pos))
            return false
        val rotation =
            rotateBlock(state.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING))
        return map.all { (offset, statePredicate) ->
            val statePos = pos.subtract(offset.rotate(rotation).rotate(Rotation.CLOCKWISE_180))
            if (currentChunk.pos.minBlockX < statePos.x || currentChunk.pos.maxBlockX > statePos.x || currentChunk.pos.minBlockZ < statePos.z || currentChunk.pos.maxBlockZ > statePos.z) {
                currentChunk = world.getChunk(statePos)
            }
            val blockState = currentChunk.getBlockState(statePos)
                .rotate(rotateBlock0(state.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING)))
            statePredicate(blockState)
        }
    }

    fun getBuiltStructure(): Map<BlockPos, BlockStateFilter> {
        return if (builtId == null) emptyMap() else definition.holder.variants[builtId] ?: emptyMap()
    }

    companion object {
        fun rotateBlock(direction: Direction): Rotation {
            return when (direction) {
                Direction.NORTH -> Rotation.NONE
                Direction.SOUTH -> Rotation.CLOCKWISE_180
                Direction.WEST -> Rotation.COUNTERCLOCKWISE_90
                Direction.EAST -> Rotation.CLOCKWISE_90
                else -> return Rotation.NONE
            }
        }
        // this is because there is something fundamentally wrong in the rotation/position of the multiblock structures
        // I don't want to fix it now so this is a workaround and yes I am aware of the problems.
        fun rotateBlock0(direction: Direction): Rotation {
            return when (direction) {
                Direction.NORTH -> Rotation.NONE
                Direction.SOUTH -> Rotation.CLOCKWISE_180
                Direction.WEST -> Rotation.CLOCKWISE_90
                Direction.EAST -> Rotation.COUNTERCLOCKWISE_90
                else -> return Rotation.NONE
            }
        }
    }
}