package me.steven.indrev.packets.client

import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.BlockParticleOption
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.sounds.SoundSource

object MiningRigSpawnBlockParticlesPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("miner_drill_block_particle"))

    data class Payload(val pos: BlockPos, val blockRawId: Int) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeBlockPos(p.pos); buf.writeVarInt(p.blockRawId) },
        { buf -> Payload(buf.readBlockPos(), buf.readVarInt()) }
    )

    fun register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)
        ClientPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val client = context.client()
            val pos = payload.pos.below()
            val block = BuiltInRegistries.BLOCK.byId(payload.blockRawId)
            client.execute {
                val state = block.defaultBlockState()
                val level = client.player!!.level() as ClientLevel
                level.addParticle(
                    BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.x + 0.5, pos.y + 0.5, pos.z + 0.5,
                    0.0, 0.0, 0.0
                )
                val blockSoundGroup = state.soundType
                level.playSound(
                    null,
                    pos,
                    blockSoundGroup.breakSound,
                    SoundSource.BLOCKS,
                    (blockSoundGroup.volume + 1.0f) / 4.0f,
                    blockSoundGroup.pitch * 0.8f
                )
            }
        }
    }
}
