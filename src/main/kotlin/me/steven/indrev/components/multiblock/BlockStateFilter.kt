package me.steven.indrev.components.multiblock

import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Blocks

class BlockStateFilter(private val filter: (BlockState) -> Boolean, val display: BlockState = Blocks.AIR.defaultBlockState()) {

    constructor(blockState: BlockState) : this({ b -> b == blockState }, blockState)

    operator fun invoke(state: BlockState) = filter(state)
}