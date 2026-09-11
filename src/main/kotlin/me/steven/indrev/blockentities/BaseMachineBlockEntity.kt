package me.steven.indrev.blockentities

import me.steven.indrev.api.sideconfigs.Configurable
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.WorldlyContainerHolder
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.core.BlockPos

abstract class BaseMachineBlockEntity(type: BlockEntityType<*>, pos: BlockPos, state: BlockState)
    : BaseBlockEntity(type, pos, state), WorldlyContainerHolder, Configurable, Syncable {
    /**
     * Whether the machine should call #sync or not
     */
    open val syncToWorld = false

    var isMarkedForUpdate: Boolean = true

    override fun markForUpdate(condition: () -> Boolean) {
        isMarkedForUpdate = isMarkedForUpdate || condition()
    }
}