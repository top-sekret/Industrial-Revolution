package me.steven.indrev.blocks.machine.solarpowerplant

import me.steven.indrev.blockentities.generators.SteamTurbineSteamInputValveBlockEntity
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

class SteamTurbineSteamInputValveBlock(settings: Properties) : FluidValveBlock(settings), EntityBlock {
    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = SteamTurbineSteamInputValveBlockEntity(pos, state)

    override fun <T : BlockEntity?> getTicker(
        world: Level,
        state: BlockState?,
        type: BlockEntityType<T>?
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide) null
        else BlockEntityTicker { _, _, _, blockEntity ->
            (blockEntity as? SteamTurbineSteamInputValveBlockEntity)?.inserted = false
        }
    }
}