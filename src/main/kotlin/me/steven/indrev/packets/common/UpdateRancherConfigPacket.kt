package me.steven.indrev.packets.common

import me.steven.indrev.blockentities.farms.RancherBlockEntity
import me.steven.indrev.utils.identifier
import me.steven.indrev.utils.isLoaded
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.BlockPos
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object UpdateRancherConfigPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("rancher_sync_config"))

    data class Payload(val pos: BlockPos, val feedBabies: Boolean, val mateAdults: Boolean, val matingLimit: Int, val killAfter: Int) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf ->
            buf.writeBlockPos(p.pos)
            buf.writeBoolean(p.feedBabies)
            buf.writeBoolean(p.mateAdults)
            buf.writeVarInt(p.matingLimit)
            buf.writeVarInt(p.killAfter)
        },
        { buf ->
            Payload(buf.readBlockPos(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt())
        }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)
        ServerPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val world = player.level()
                if (world.isLoaded(payload.pos)) {
                    val blockEntity = world.getBlockEntity(payload.pos) as? RancherBlockEntity ?: return@run
                    blockEntity.feedBabies = payload.feedBabies
                    blockEntity.mateAdults = payload.mateAdults
                    blockEntity.matingLimit = payload.matingLimit
                    blockEntity.killAfter = payload.killAfter
                    blockEntity.setChanged()
                }
            }
        }
    }
}
