package me.steven.indrev.blockentities.cables

import com.google.common.base.Preconditions
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blocks.machine.pipes.BasePipeBlock
import me.steven.indrev.networks.Network
import me.steven.indrev.registry.IRBlockRegistry
import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity
import net.minecraft.core.HolderLookup
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.ProblemReporter
import net.minecraft.world.level.storage.TagValueOutput
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction

class BasePipeBlockEntity(val pipeType: Network.Type<*>, tier: Tier, pos: BlockPos, state: BlockState) :
    BlockEntity(when (tier) {
        Tier.MK1 -> IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK1
        Tier.MK2 -> IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK2
        Tier.MK3 -> IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK3
        Tier.MK4 -> IRBlockRegistry.COVERABLE_BLOCK_ENTITY_TYPE_MK4
        Tier.CREATIVE -> error("no creative cable")
                            }, pos, state), RenderDataBlockEntity {

    val connections = Object2ObjectOpenHashMap<Direction, BasePipeBlock.ConnectionType>()

    init {
        connections.defaultReturnValue(BasePipeBlock.ConnectionType.NONE)
    }

    var coverState: BlockState? = null

    override fun getRenderData(): Any {
        return PipeRenderData(
            coverState,
            connections.filterValues { type -> type == BasePipeBlock.ConnectionType.CONNECTED }.keys.toTypedArray()
        )
    }

    override fun loadAdditional(input: ValueInput) {
        this.coverState = null
        input.read("coverState", BlockState.CODEC).ifPresent { this.coverState = it }
        connections.clear()
        input.listOrEmpty("connections", CONNECTION_CODEC).forEach { entry ->
            val dir = Direction.from3DDataValue(entry.d.toInt())
            val type = BasePipeBlock.ConnectionType.byId(entry.c.toInt())
            connections[dir] = type
        }
        super.loadAdditional(input)

        if (level != null && level!!.isClientSide) {
            level?.setBlocksDirty(worldPosition, blockState, blockState)
        }
    }

    override fun saveAdditional(out: ValueOutput) {
        this.coverState?.let { out.store("coverState", BlockState.CODEC, it) }
        val list = out.list("connections", CONNECTION_CODEC)
        connections.forEach { (dir, conn) ->
            if (conn != BasePipeBlock.ConnectionType.NONE) {
                list.add(ConnectionEntry(dir.get3DDataValue().toByte(), conn.id.toByte()))
            }
        }
    }

    fun sync() {
        Preconditions.checkNotNull(level) // Maintain distinct failure case from below
        check(level is ServerLevel) { "Cannot call sync() on the logical client! Did you check world.isClient first?" }
        (level as ServerLevel).chunkSource.blockChanged(getBlockPos())
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket {
        return ClientboundBlockEntityDataPacket.create(this)
    }

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag {
        val nbt = super.getUpdateTag(registries)
        val out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries)
        saveAdditional(out)
        val result = out.buildResult()
        for (key in result.keySet()) {
            result.get(key)?.let { nbt.put(key, it) }
        }
        return nbt
    }

    data class PipeRenderData(val cover: BlockState?, val connections: Array<Direction>)

    private data class ConnectionEntry(val d: Byte, val c: Byte)

    companion object {
        private val CONNECTION_CODEC: Codec<ConnectionEntry> = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.BYTE.fieldOf("d").forGetter { it.d },
                Codec.BYTE.fieldOf("c").forGetter { it.c }
            ).apply(instance) { d, c -> ConnectionEntry(d, c) }
        }
    }
}
