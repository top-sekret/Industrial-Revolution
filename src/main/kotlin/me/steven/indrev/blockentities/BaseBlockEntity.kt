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
        // 26.2: blockChanged alone leaves clients stale (lazy chunk-map BE broadcast); push the
        // BE data packet directly, with a next-tick resend for the placement race.
        syncNearby(level as ServerLevel)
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
        // Must match loadAdditional's read path: it expects the payload under "indrev_data"
        // (as saveAdditional stores it). Writing the client tag at the root meant clients
        // silently dropped every BE update packet.
        val inner = CompoundTag()
        toClientTag(inner)
        inner.putBoolean("#c", true)
        val out = CompoundTag()
        out.put("indrev_data", inner)
        return out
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
        // 26.2: LevelExtractor.setBlockDirty skips same-state updates (requiresRender gate), so
        // BE-data-only changes never re-mesh; mark the section dirty unconditionally instead.
        // NOTE: setSectionDirtyWithNeighbors takes SECTION coords (marks a ±1 section range).
        val clientLevel = level as? net.minecraft.client.multiplayer.ClientLevel
        if (clientLevel != null) {
            clientLevel.setSectionDirtyWithNeighbors(
                Math.floorDiv(worldPosition.x, 16),
                Math.floorDiv(worldPosition.y, 16),
                Math.floorDiv(worldPosition.z, 16)
            )
        }
    }
}
