package me.steven.indrev.blockentities

import com.google.common.base.Preconditions
import me.steven.indrev.components.GuiSyncableComponent
import net.minecraft.core.HolderLookup
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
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

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag {
        val nbt = super.getUpdateTag(registries)
        toClientTag(nbt)
        nbt.putBoolean("#c", true)
        return nbt
    }

    override fun saveAdditional(out: ValueOutput) {
        super.saveAdditional(out)
        val nbt = CompoundTag()
        toTag(nbt)
        out.store("indrev_data", CompoundTag.CODEC, nbt)
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        input.read("indrev_data", CompoundTag.CODEC).ifPresent { nbt ->
            if (nbt.getBoolean("#c").orElse(false)) {
                fromClientTag(nbt)
            } else {
                fromTag(nbt)
            }
        }
    }
}
