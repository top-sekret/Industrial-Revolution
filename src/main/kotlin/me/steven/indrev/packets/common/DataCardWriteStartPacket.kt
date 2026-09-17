package me.steven.indrev.packets.common

import me.steven.indrev.blockentities.miningrig.DataCardWriterBlockEntity
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.BlockPos
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object DataCardWriteStartPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("write_data_card_start"))

    data class Payload(val pos: BlockPos) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeBlockPos(p.pos) },
        { buf -> Payload(buf.readBlockPos()) }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)
        ServerPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val blockEntity = player.level().getBlockEntity(payload.pos) as? DataCardWriterBlockEntity ?: return@run
                blockEntity.start()
            }
        }
    }
}
