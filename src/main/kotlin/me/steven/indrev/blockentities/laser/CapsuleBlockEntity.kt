package me.steven.indrev.blockentities.laser

import com.google.common.base.Preconditions
import me.steven.indrev.blocks.machine.LaserBlock
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.core.HolderLookup
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.ContainerHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.storage.TagValueOutput
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.ProblemReporter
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

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        inventory = NonNullList.withSize(1, ItemStack.EMPTY)
        ContainerHelper.loadAllItems(input, inventory)
    }

    override fun saveAdditional(out: ValueOutput) {
        super.saveAdditional(out)
        ContainerHelper.saveAllItems(out, inventory)
    }

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag {
        val nbt = super.getUpdateTag(registries)
        val out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries)
        saveAdditional(out)
        val result = out.buildResult()
        for (key in result.keySet()) {
            val tag = result[key] ?: continue
            nbt.put(key, tag)
        }
        return nbt
    }

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        super.preRemoveSideEffects(pos, state)
        if (level != null && !inventory[0].isEmpty) {
            net.minecraft.world.Containers.dropContents(level!!, pos, inventory)
        }
    }

    open fun sync() {
        Preconditions.checkNotNull(level) // Maintain distinct failure case from below
        check(level is ServerLevel) { "Cannot call sync() on the logical client! Did you check world.isClient first?" }
        (level as ServerLevel).chunkSource.blockChanged(getBlockPos())
    }

    companion object {
        fun tick(world: Level, pos: BlockPos, state: BlockState, blockEntity: CapsuleBlockEntity) {
            if (world.isClientSide) return
            val stack = blockEntity.inventory[0]
            val progress = stack.components.getOrDefault(IRDataComponents.LASER_PROGRESS, 0.0).toInt()
            if (stack.components.has(IRDataComponents.LASER_PROGRESS) && progress == blockEntity.lastProgress) {
                stack.remove(IRDataComponents.LASER_PROGRESS)
            }
            blockEntity.lastProgress = progress
        }
    }
}