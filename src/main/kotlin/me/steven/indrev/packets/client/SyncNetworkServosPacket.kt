package me.steven.indrev.packets.client

import it.unimi.dsi.fastutil.objects.Object2ObjectFunction
import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.client.ClientNetworkState
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object SyncNetworkServosPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("sync_network_servos"))

    data class Payload(val type: Network.Type<*>, val data: ByteArray) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeUtf(p.type.key); buf.writeByteArray(p.data) },
        { buf -> Payload(Network.Type.valueOf(buf.readUtf()), buf.readByteArray()) }
    )

    fun register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)
        ClientPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val client = context.client()
            @Suppress("UNCHECKED_CAST")
            val state = IndustrialRevolutionClient.CLIENT_NETWORK_STATE.computeIfAbsent(payload.type, Object2ObjectFunction { ClientNetworkState(it as Network.Type<Network>) })
            state.processPacket(FriendlyByteBuf(io.netty.buffer.Unpooled.wrappedBuffer(payload.data)), client)
        }
    }
}
