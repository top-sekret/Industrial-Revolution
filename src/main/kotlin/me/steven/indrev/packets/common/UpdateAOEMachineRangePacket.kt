package me.steven.indrev.packets.common

import me.steven.indrev.blockentities.farms.AOEMachineBlockEntity
import me.steven.indrev.utils.identifier
import me.steven.indrev.utils.isLoaded
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.BlockPos
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object UpdateAOEMachineRangePacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("update_value_packet"))

    data class Payload(val value: Int, val pos: BlockPos) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeVarInt(p.value); buf.writeBlockPos(p.pos) },
        { buf -> Payload(buf.readVarInt(), buf.readBlockPos()) }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)
        ServerPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val world = player.level()
                if (world.isLoaded(payload.pos)) {
                    val blockEntity = world.getBlockEntity(payload.pos) as? AOEMachineBlockEntity<*> ?: return@run
                    blockEntity.range = payload.value
                    blockEntity.setChanged()
                    blockEntity.sync()
                }
            }
        }
    }
}
