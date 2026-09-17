package me.steven.indrev.packets.client

import me.steven.indrev.blockentities.GlobalStateController
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.core.BlockPos
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object MachineStateUpdatePacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("global_state_update"))

    data class Payload(val pos: BlockPos, val workingState: Boolean) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeLong(p.pos.asLong()); buf.writeBoolean(p.workingState) },
        { buf -> Payload(BlockPos.of(buf.readLong()), buf.readBoolean()) }
    )

    fun register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)
        ClientPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val client = context.client()
            client.execute {
                GlobalStateController.workingStateTracker[payload.pos.asLong()] = payload.workingState
                GlobalStateController.queueUpdate(payload.pos)
            }
        }
    }
}
