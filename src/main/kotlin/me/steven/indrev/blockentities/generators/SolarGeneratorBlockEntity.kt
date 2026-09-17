package me.steven.indrev.blockentities.generators

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.TemperatureComponent
import me.steven.indrev.inventories.inventory
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.core.BlockPos

class SolarGeneratorBlockEntity(tier: Tier, pos: BlockPos, state: BlockState) :
    GeneratorBlockEntity(tier, MachineRegistry.SOLAR_GENERATOR_REGISTRY, pos, state) {

    init {
        this.temperatureComponent = TemperatureComponent(this, 0.1, 500..700, 1000)
        this.inventoryComponent = inventory(this) {}

    }

    override fun shouldGenerate(): Boolean = this.level?.canSeeSky(worldPosition.above()) == true && this.level?.isBrightOutside == true && energy < energyCapacity
}