package me.steven.indrev.packets.client

import io.netty.buffer.Unpooled
import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object GuiPropertySyncPacket {

    val SYNC_PROPERTY_TYPE = CustomPacketPayload.Type<SyncPayload>(identifier("sync_property"))
    val C2S_REQUEST_PROPERTIES_TYPE = CustomPacketPayload.Type<RequestPropertiesPayload>(identifier("client_request"))

    data class SyncPayload(val syncId: Int, val property: Int, val data: ByteArray) : CustomPacketPayload {
        override fun type() = SYNC_PROPERTY_TYPE
    }

    val SYNC_CODEC: StreamCodec<RegistryFriendlyByteBuf, SyncPayload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeVarInt(p.syncId); buf.writeVarInt(p.property); buf.writeByteArray(p.data) },
        { buf -> SyncPayload(buf.readVarInt(), buf.readVarInt(), buf.readByteArray()) }
    )

    data class RequestPropertiesPayload(val syncId: Int) : CustomPacketPayload {
        override fun type() = C2S_REQUEST_PROPERTIES_TYPE
    }

    val REQUEST_CODEC: StreamCodec<RegistryFriendlyByteBuf, RequestPropertiesPayload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeVarInt(p.syncId) },
        { buf -> RequestPropertiesPayload(buf.readVarInt()) }
    )

    fun register() {
        PayloadTypeRegistry.clientboundPlay().register(SYNC_PROPERTY_TYPE, SYNC_CODEC)
        ClientPlayNetworking.registerGlobalReceiver(SYNC_PROPERTY_TYPE) { payload, context ->
            val client = context.client()
            val player = client.player ?: return@registerGlobalReceiver
            val buf = RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(payload.data), player.connection.registryAccess())
            val handler = player.containerMenu
            if (handler.containerId == payload.syncId && handler is IRGuiScreenHandler) {
                val prop = handler.component?.properties?.get(payload.property) ?: return@registerGlobalReceiver
                prop.fromPacket(buf)
                handler.onSyncedProperty(payload.property, prop)
            } else {
                IndustrialRevolution.LOGGER.warn("Received sync packet for unknown screen type @ $handler")
            }
        }
    }

    fun registerServer() {
        PayloadTypeRegistry.serverboundPlay().register(C2S_REQUEST_PROPERTIES_TYPE, REQUEST_CODEC)
        ServerPlayNetworking.registerGlobalReceiver(C2S_REQUEST_PROPERTIES_TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val handler = player.containerMenu
                if (handler.containerId == payload.syncId && handler is IRGuiScreenHandler) {
                    handler.component?.properties?.forEach { it.markDirty() }
                }
            }
        }
    }
}
