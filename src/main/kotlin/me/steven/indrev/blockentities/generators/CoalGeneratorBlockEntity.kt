package me.steven.indrev.blockentities.generators

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.TemperatureComponent
import me.steven.indrev.inventories.inventory
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.Item
import net.minecraft.core.BlockPos
import net.minecraft.core.RegistryAccess
import net.minecraft.world.flag.FeatureFlags
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.FuelValues

class CoalGeneratorBlockEntity(pos: BlockPos, state: BlockState) :
    SolidFuelGeneratorBlockEntity(Tier.MK1, MachineRegistry.COAL_GENERATOR_REGISTRY, pos, state) {

    init {
        this.temperatureComponent = TemperatureComponent(this, 0.08, 900..2000, 2500)
        this.inventoryComponent = inventory(this) {
            input {
                slot = 2
                2 filter { stack -> BURN_TIME_MAP.containsKey(stack.item) }
            }
        }
    }

    override fun getFuelMap(): Map<Item, Int> = BURN_TIME_MAP

    companion object {
        private val BURN_TIME_MAP: Map<Item, Int> = FuelValues.vanillaBurnTimes(RegistryAccess.EMPTY, FeatureFlags.DEFAULT_FLAGS)
            .fuelItems().associateWith { FuelValues.vanillaBurnTimes(RegistryAccess.EMPTY, FeatureFlags.DEFAULT_FLAGS).burnDuration(ItemStack(it)) }
    }
}