package me.steven.indrev.api.sideconfigs

import me.steven.indrev.api.machines.TransferMode
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.core.Direction

interface Configurable {
    fun isConfigurable(type: ConfigurationType): Boolean
    fun isFixed(type: ConfigurationType): Boolean
    fun getValidConfigurations(type: ConfigurationType): Array<TransferMode>
    fun getCurrentConfiguration(type: ConfigurationType): SideConfiguration
    fun applyDefault(state: BlockState, type: ConfigurationType, configuration: MutableMap<Direction, TransferMode>)

}