package me.steven.indrev.packets.client

import me.steven.indrev.gui.screenhandlers.pipes.PipeFilterScreen
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.world.item.ItemStack

object ClientItemPipePackets {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("update_filter_s2c"))

    data class Payload(val slotIndex: Int, val stack: ItemStack) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeVarInt(p.slotIndex); net.minecraft.world.item.ItemStack.STREAM_CODEC.encode(buf, p.stack) },
        { buf -> Payload(buf.readVarInt(), net.minecraft.world.item.ItemStack.STREAM_CODEC.decode(buf)) }
    )

    fun register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)
        ClientPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val client = context.client()
            client.execute {
                val screen = client.gui.screen() as? PipeFilterScreen ?: return@execute
                val controller = screen.screenHandler
                controller.backingList[payload.slotIndex] = payload.stack
            }
        }
    }
}
