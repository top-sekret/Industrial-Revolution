package me.steven.indrev.blockentities.generators

import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.core.BlockPos

class SteamTurbineSteamInputValveBlockEntity(pos: BlockPos, state: BlockState) : BlockEntity(IRBlockRegistry.STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK_ENTITY, pos, state) {

    var steamTurbinePos: BlockPos = BlockPos(-1, -1, -1)
    var inserted = false

    fun getSteamTurbine(): SteamTurbineBlockEntity? {
        val blockEntity = level!!.getBlockEntity(steamTurbinePos) as? SteamTurbineBlockEntity ?: return null
        return if (blockEntity.multiblockComponent?.isBuilt(level!!, worldPosition, blockEntity.blockState) == true)
            blockEntity
        else null
    }
}