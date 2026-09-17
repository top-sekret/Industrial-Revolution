package me.steven.indrev.blockentities.solarpowerplant

import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.core.BlockPos

class SolarReceiverBlockEntity(pos: BlockPos, state: BlockState) : BlockEntity(IRBlockRegistry.SOLAR_RECEIVER_BLOCK_ENTITY, pos, state) {
    var controllerPos: BlockPos = BlockPos.ZERO

    override fun saveAdditional(out: ValueOutput) {
        super.saveAdditional(out)
        out.putLong("controller", controllerPos.asLong())
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        controllerPos = BlockPos.of(input.getLongOr("controller", 0L))
    }
}
