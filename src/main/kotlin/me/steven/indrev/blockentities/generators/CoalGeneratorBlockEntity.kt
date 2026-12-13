package me.steven.indrev.blockentities.generators

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.TemperatureComponent
import me.steven.indrev.inventories.inventory
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.cookingBurnTime
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.core.BlockPos
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

class CoalGeneratorBlockEntity(pos: BlockPos, state: BlockState) :
    SolidFuelGeneratorBlockEntity(Tier.MK1, MachineRegistry.COAL_GENERATOR_REGISTRY, pos, state) {

    init {
        this.temperatureComponent = TemperatureComponent(this, 0.08, 900..2000, 2500)
        this.inventoryComponent = inventory(this) {
            input {
                slot = 2
                2 filter { stack -> stack.cookingBurnTime(level) > 0 }
            }
        }
    }

    /**
      * 26.3: furnace fuel moved from FuelValues into the per-stack COOKING_FUEL component,
      * resolved through loot-context number providers.
      */
    override fun getBurnTime(stack: ItemStack): Int = stack.cookingBurnTime(level)
}