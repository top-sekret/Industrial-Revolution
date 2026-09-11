package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.blockentities.storage.LazuliFluxContainerBlockEntity
import me.steven.indrev.config.IRConfig
import me.steven.indrev.gui.screenhandlers.machines.LazuliFluxContainerScreenHandler
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

class LazuliFluxContainerBlock(registry: MachineRegistry, settings: Properties, tier: Tier) : FacingMachineBlock(
    registry, settings, tier, when (tier) {
        Tier.MK1 -> IRConfig.machines.lazuliFluxContainerMk1
        Tier.MK2 -> IRConfig.machines.lazuliFluxContainerMk2
        Tier.MK3 -> IRConfig.machines.lazuliFluxContainerMk3
        else -> IRConfig.machines.lazuliFluxContainerMk4
    }, ::LazuliFluxContainerScreenHandler
) {

    override fun setPlacedBy(
        world: Level?,
        pos: BlockPos,
        state: BlockState,
        placer: LivingEntity?,
        itemStack: ItemStack?
    ) {
        super.setPlacedBy(world, pos, state, placer, itemStack)
        if (world?.isClientSide == true) {
            val blockEntity = world.getBlockEntity(pos) as? LazuliFluxContainerBlockEntity ?: return
            ConfigurationType.values().forEach { type ->
                if (blockEntity.isConfigurable(type))
                    blockEntity.applyDefault(state, type, blockEntity.getCurrentConfiguration(type))
            }
        }
    }
}