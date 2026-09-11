package me.steven.indrev.components.multiblock

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Rotation
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.chunk.ChunkAccess

interface StructureDefinition {
    val identifier: String
    val isOptional: Boolean
    val holder: StructureHolder

    fun toMatcher(): MultiblockMatcher = MultiblockMatcher(this)
}