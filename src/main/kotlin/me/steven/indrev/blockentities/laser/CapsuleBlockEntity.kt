package me.steven.indrev.blockentities.laser

import com.google.common.base.Preconditions
import me.steven.indrev.blocks.machine.LaserBlock
import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.NonNullList
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level

class CapsuleBlockEntity(pos: BlockPos, state: BlockState) : BlockEntity(IRBlockRegistry.CAPSULE_BLOCK_ENTITY, pos, state) {

    var inventory: NonNullList<ItemStack> = NonNullList.withSize(1, ItemStack.EMPTY)

    var lastProgress = 0

    fun getActiveLasersCount(): Int {
        return Direction.values().count {
            val laser = level?.getBlockEntity(worldPosition.relative(it, 4)) as? LaserBlockEntity ?: return@count false
            laser.blockState.getValue(LaserBlock.POWERED)
        }
    }

    override fun load(tag: CompoundTag?) {
        super.load(tag)
        inventory = NonNullList.withSize(1, ItemStack.EMPTY)
        ContainerHelper.loadAllItems(tag, inventory)
    }

    override fun saveAdditional(tag: CompoundTag) {
        super.saveAdditional(tag)
        ContainerHelper.saveAllItems(tag, inventory)
    }

    open fun sync() {
        Preconditions.checkNotNull(level) // Maintain distinct failure case from below
        check(level is ServerLevel) { "Cannot call sync() on the logical client! Did you check world.isClient first?" }
        (level as ServerLevel).chunkSource.blockChanged(getBlockPos())
    }

    companion object {
        fun tick(world: Level, pos: BlockPos, state: BlockState, blockEntity: CapsuleBlockEntity) {
            if (world.isClientSide) return
            val tag = blockEntity.inventory[0].orCreateTag
            val progress = tag.getInt("Progress")
            if (tag.contains("Progress") && progress == blockEntity.lastProgress) {
                tag.remove("Progress")
            }
            blockEntity.lastProgress = progress
        }
    }
}