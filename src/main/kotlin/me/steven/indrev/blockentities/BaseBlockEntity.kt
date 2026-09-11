package me.steven.indrev.blockentities

import com.google.common.base.Preconditions
import me.steven.indrev.components.GuiSyncableComponent
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos

abstract class BaseBlockEntity(type: BlockEntityType<*>, pos: BlockPos, state: BlockState) : BlockEntity(type, pos, state) {

    open val guiSyncableComponent: GuiSyncableComponent? = null

    fun sync() {
        Preconditions.checkNotNull(level) // Maintain distinct failure case from below
        check(level is ServerLevel) { "Cannot call sync() on the logical client! Did you check world.isClient first?" }
        (level as ServerLevel).chunkSource.blockChanged(getBlockPos())
    }

    abstract fun toTag(tag: CompoundTag)

    abstract fun fromTag(tag: CompoundTag)

    open fun toClientTag(tag: CompoundTag) {
        toTag(tag)
    }

    open fun fromClientTag(tag: CompoundTag) {
        fromTag(tag)
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket {
        return ClientboundBlockEntityDataPacket.create(this)
    }

    override fun getUpdateTag(): CompoundTag {
        val nbt = super.getUpdateTag()
        toClientTag(nbt)
        nbt.putBoolean("#c", true)
        return nbt
    }

    override fun saveAdditional(nbt: CompoundTag) {
        super.saveAdditional(nbt)
        toTag(nbt)
    }

    override fun load(nbt: CompoundTag) {
        super.load(nbt)
        if (nbt.contains("#c")) {
            fromClientTag(nbt)
        } else {
            fromTag(nbt)
        }
    }
}