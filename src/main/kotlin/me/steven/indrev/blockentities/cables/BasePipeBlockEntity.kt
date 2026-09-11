package me.steven.indrev.blockentities.cables

import com.google.common.base.Preconditions
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blocks.machine.pipes.BasePipeBlock
import me.steven.indrev.networks.Network
import me.steven.indrev.registry.IRBlockRegistry
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachmentBlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.NbtOps
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction

class BasePipeBlockEntity(val pipeType: Network.Type<*>, tier: Tier, pos: BlockPos, state: BlockState) :
    BlockEntity(when (tier) {
        Tier.MK1 -> IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK1
        Tier.MK2 -> IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK2
        Tier.MK3 -> IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK3
        Tier.MK4 -> IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK4
        Tier.CREATIVE -> error("no creative cable")
                            }, pos, state), RenderAttachmentBlockEntity {

    val connections = Object2ObjectOpenHashMap<Direction, BasePipeBlock.ConnectionType>()

    init {
        connections.defaultReturnValue(BasePipeBlock.ConnectionType.NONE)
    }

    var coverState: BlockState? = null

    override fun getRenderAttachmentData(): Any {
        return PipeRenderData(
            coverState,
            connections.filterValues { type -> type == BasePipeBlock.ConnectionType.CONNECTED }.keys.toTypedArray()
        )
    }

    override fun load(tag: CompoundTag) {
        this.coverState = null
        if (tag.contains("coverState")) {
            BlockState.CODEC.decode(NbtOps.INSTANCE, tag.getCompound("coverState")).result().ifPresent { pair ->
                this.coverState = pair.first
            }
        }
        val list = tag.getList("connections", 10)
        connections.clear()
        list?.forEach { t ->
            t as CompoundTag
            val dir = Direction.from3DDataValue(t.getByte("d").toInt())
            val type = BasePipeBlock.ConnectionType.byId(t.getByte("c").toInt())
            connections[dir] = type
        }
        super.load(tag)

        if (level != null && level!!.isClientSide) {
            Minecraft.getInstance().levelRenderer.blockChanged(level!!, worldPosition, null, null, 0)
        }
    }

    override fun saveAdditional(tag: CompoundTag) {
        if (this.coverState != null) {
            BlockState.CODEC.encode(this.coverState, NbtOps.INSTANCE, CompoundTag()).result().ifPresent { t ->
                tag.put("coverState", t)
            }
        }
        val list = ListTag()
        connections.forEach { (dir, conn) ->
            if (conn != BasePipeBlock.ConnectionType.NONE) {
                val t = CompoundTag()
                t.putByte("d", dir.get3DDataValue().toByte())
                t.putByte("c", conn.id.toByte())
                list.add(t)
            }
        }
        tag.put("connections", list)
    }

    fun sync() {
        Preconditions.checkNotNull(level) // Maintain distinct failure case from below
        check(level is ServerLevel) { "Cannot call sync() on the logical client! Did you check world.isClient first?" }
        (level as ServerLevel).chunkSource.blockChanged(getBlockPos())
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket {
        return ClientboundBlockEntityDataPacket.create(this)
    }

    override fun getUpdateTag(): CompoundTag {
        val nbt = super.getUpdateTag()
        saveAdditional(nbt)
        return nbt
    }

    data class PipeRenderData(val cover: BlockState?, val connections: Array<Direction>)
}