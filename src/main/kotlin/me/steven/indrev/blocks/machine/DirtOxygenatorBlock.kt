package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.config.IRConfig
import me.steven.indrev.registry.MachineRegistry
import net.fabricmc.fabric.api.`object`.builder.v1.block.FabricBlockSettings
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.context.BlockPlaceContext

class DirtOxygenatorBlock(registry: MachineRegistry, settings: Properties)
    : FacingMachineBlock(registry, settings, Tier.MK1, IRConfig.machines.dirtOxygenator, null) {

    override fun getStateForPlacement(ctx: BlockPlaceContext?): BlockState? {
        return this.defaultBlockState().setValue(FACING, ctx?.nearestLookingDirection)
    }
}