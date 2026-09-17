package me.steven.indrev.blockentities.storage

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.blockentities.BaseBlockEntity
import me.steven.indrev.blockentities.Syncable
import me.steven.indrev.blocks.misc.TankBlock
import me.steven.indrev.components.FluidComponent
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.utils.bucket
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.core.component.DataComponentGetter
import net.minecraft.core.component.DataComponentMap
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

class TankBlockEntity(pos: BlockPos, state: BlockState) : BaseBlockEntity(IRBlockRegistry.TANK_BLOCK_ENTITY, pos, state), Syncable {
    val fluidComponent = object : FluidComponent({ this }, bucket * 8) {
        init {
            this.unsided = true
        }
    }

    var isMarkedForUpdate: Boolean = true

    companion object {
        fun tick(world: Level, pos: BlockPos, state: BlockState, blockEntity: TankBlockEntity) {
            if (world.isClientSide) return
            if (blockEntity.isMarkedForUpdate) {
                blockEntity.setChanged()
                blockEntity.sync()
                blockEntity.isMarkedForUpdate = false
            }
            if (!state.getValue(TankBlock.DOWN)) return
            val down = world.getBlockEntity(pos.below()) as? TankBlockEntity ?: return
            val volume = StorageUtil.move(blockEntity.fluidComponent, down.fluidComponent, { true }, Long.MAX_VALUE, null)
            if (volume > 0) {
                down.isMarkedForUpdate = true
                blockEntity.isMarkedForUpdate = true
            }
        }
    }

    override fun toTag(tag: CompoundTag) {
        fluidComponent.toTag(tag)
    }

    override fun fromTag(tag: CompoundTag) {
        fluidComponent.fromTag(tag)
    }

    override fun collectImplicitComponents(builder: DataComponentMap.Builder) {
        val nbt = CompoundTag()
        fluidComponent.toTag(nbt)
        builder.set(IRDataComponents.TANK_DATA, nbt)
    }

    override fun applyImplicitComponents(getter: DataComponentGetter) {
        val nbt = getter.get(IRDataComponents.TANK_DATA) ?: return
        fluidComponent.fromTag(nbt)
    }

    override fun toClientTag(tag: CompoundTag) {
        fluidComponent.toTag(tag)
    }

    override fun fromClientTag(tag: CompoundTag) {
        fluidComponent.fromTag(tag)
    }

    override fun setChanged() {
        if (level != null) {
            level!!.blockEntityChanged(worldPosition)
        }
    }

    override fun markForUpdate(condition: () -> Boolean) {
        isMarkedForUpdate = isMarkedForUpdate || condition()
    }

    class CombinedTankStorage : CombinedStorage<FluidVariant, FluidComponent>(mutableListOf<FluidComponent>()) {

        var initialFluid = FluidVariant.blank()

        fun add(tank: TankBlockEntity): Boolean {
            val invFluid = tank.fluidComponent[0]
            if (initialFluid.isBlank && !invFluid.isEmpty) {
                initialFluid = invFluid.variant
            } else if (!invFluid.isEmpty && initialFluid != invFluid.variant) {
                IndustrialRevolution.LOGGER.debug("Found connected tanks with mismatching fluids @ ${tank.worldPosition}")
                return false
            }
            parts.add(tank.fluidComponent)
            return true
        }

        override fun insert(resource: FluidVariant, maxAmount: Long, transaction: TransactionContext): Long {
            if (!initialFluid.isBlank && resource != initialFluid) return 0
            return super.insert(resource, maxAmount, transaction)
        }

        override fun extract(resource: FluidVariant, maxAmount: Long, transaction: TransactionContext): Long {
            if (!initialFluid.isBlank && resource != initialFluid) return 0
            return super.extract(resource, maxAmount, transaction)
        }
    }
}