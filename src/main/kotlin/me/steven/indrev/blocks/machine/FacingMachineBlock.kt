package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.config.IConfig
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.Rotation
import net.minecraft.core.Direction

open class FacingMachineBlock(
    registry: MachineRegistry,
    settings: Properties,
    tier: Tier,
    config: IConfig?,
    screenHandler: ((Int, Inventory, ContainerLevelAccess) -> AbstractContainerMenu)?,
) : MachineBlock(registry, settings, tier, config, screenHandler) {

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        super.getStateForPlacement(ctx)
        return this.defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection().opposite)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(FACING)
    }

    override fun rotate(state: BlockState, rotation: Rotation): BlockState {
        return state.setValue(FACING, HorizontalFacingMachineBlock.getRotated(state.getValue(FACING), rotation))
    }

    override fun getFacing(state: BlockState): Direction = state.getValue(FACING)

    companion object {
        val FACING: EnumProperty<Direction> = BlockStateProperties.FACING
    }
}