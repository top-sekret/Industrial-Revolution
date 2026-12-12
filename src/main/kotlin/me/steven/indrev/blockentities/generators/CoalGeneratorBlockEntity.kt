package me.steven.indrev.blockentities.generators

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.TemperatureComponent
import me.steven.indrev.inventories.inventory
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.Item
import net.minecraft.core.BlockPos
import net.minecraft.world.flag.FeatureFlags
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.FuelValues

class CoalGeneratorBlockEntity(pos: BlockPos, state: BlockState) :
    SolidFuelGeneratorBlockEntity(Tier.MK1, MachineRegistry.COAL_GENERATOR_REGISTRY, pos, state) {

    private var fuelCache: Map<Item, Int>? = null

    init {
        this.temperatureComponent = TemperatureComponent(this, 0.08, 900..2000, 2500)
        this.inventoryComponent = inventory(this) {
            input {
                slot = 2
                2 filter { stack -> burnTimes.containsKey(stack.item) }
            }
        }
    }

    override fun getFuelMap(): Map<Item, Int> = burnTimes

    /**
     * Vanilla burn times need the item registry, so they cannot be built eagerly against
     * RegistryAccess.EMPTY (class init crashed on first placement); build lazily from the
     * level's registry access instead.
     */
    private val burnTimes: Map<Item, Int>
        get() {
            fuelCache?.let { return it }
            val access = level?.registryAccess() ?: return emptyMap()
            return FuelValues.vanillaBurnTimes(access, FeatureFlags.DEFAULT_FLAGS).let { values ->
                values.fuelItems().associateWith { values.burnDuration(ItemStack(it)) }
            }.also { fuelCache = it }
        }
}