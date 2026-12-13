package me.steven.indrev.blockentities.generators

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.TemperatureComponent
import me.steven.indrev.inventories.inventory
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.ItemStack
import net.minecraft.core.BlockPos

class BiomassGeneratorBlockEntity(tier: Tier, pos: BlockPos, state: BlockState)
    : SolidFuelGeneratorBlockEntity(tier, MachineRegistry.BIOMASS_GENERATOR_REGISTRY, pos, state) {

    init {
        this.temperatureComponent = TemperatureComponent(this, 0.08, 900..2000, 2500)
        this.inventoryComponent = inventory(this) {
            input { slot = 2 }
        }
    }

    override fun getBurnTime(stack: ItemStack): Int =
        if (stack.`is`(IRItemRegistry.BIOMASS.asItem())) 150 else 0
}