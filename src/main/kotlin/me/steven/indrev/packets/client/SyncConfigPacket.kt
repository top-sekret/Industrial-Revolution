package me.steven.indrev.packets.client

import me.steven.indrev.config.IRConfig
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerPlayer

object SyncConfigPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("sync_config_packet"))

    data class Payload(val data: ByteArray) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeByteArray(p.data) },
        { buf -> Payload(buf.readByteArray()) }
    )

    fun register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)
        ClientPlayNetworking.registerGlobalReceiver(TYPE) { payload, _ ->
            IRConfig.readFromServer(FriendlyByteBuf(io.netty.buffer.Unpooled.wrappedBuffer(payload.data)))
        }
    }

    fun sendConfig(playerEntity: ServerPlayer) {
        val buf = FriendlyByteBuf(io.netty.buffer.Unpooled.buffer())
        IRConfig.writeToClient(buf)
        ServerPlayNetworking.send(playerEntity, Payload(buf.array().copyOfRange(buf.readerIndex(), buf.writerIndex())))
    }
}
