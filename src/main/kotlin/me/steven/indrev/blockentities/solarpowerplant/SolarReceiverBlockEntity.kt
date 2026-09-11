package me.steven.indrev.blockentities.solarpowerplant

import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.BlockPos

class SolarReceiverBlockEntity(pos: BlockPos, state: BlockState) : BlockEntity(IRBlockRegistry.SOLAR_RECEIVER_BLOCK_ENTITY, pos, state) {
    var controllerPos: BlockPos = BlockPos.ZERO

    override fun saveAdditional(tag: CompoundTag?) {
        tag?.putLong("controller", controllerPos.asLong())
        return super.saveAdditional(tag)
    }

    override fun load(tag: CompoundTag) {
        super.load(tag)
        controllerPos = BlockPos.of(tag.getLong("controller"))
    }
}