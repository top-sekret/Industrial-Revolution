package me.steven.indrev.packets.common

import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object UpdateModularToolLevelPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("update_modular_level"))

    data class Payload(val key: String, val value: Int, val slot: Int) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeUtf(p.key, 32767); buf.writeVarInt(p.value); buf.writeVarInt(p.slot) },
        { buf -> Payload(buf.readUtf(32767), buf.readVarInt(), buf.readVarInt()) }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)
        ServerPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val stack = player.inventory.getItem(payload.slot)
                if (!stack.isEmpty) {
                    val tag = stack.components.getOrDefault(IRDataComponents.SELECTED_MODULES, CompoundTag())
                    tag.putInt(payload.key, payload.value)
                    stack.set(IRDataComponents.SELECTED_MODULES, tag)
                }
            }
        }
    }
}
