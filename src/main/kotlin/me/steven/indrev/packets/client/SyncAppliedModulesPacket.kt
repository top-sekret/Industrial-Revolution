package me.steven.indrev.packets.client

import me.steven.indrev.api.IRPlayerEntityExtension
import me.steven.indrev.tools.modular.ArmorModule
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object SyncAppliedModulesPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("sync_module"))

    data class Payload(val modules: Map<ArmorModule, Int>, val durability: Double, val isRegenerating: Boolean) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf ->
            buf.writeVarInt(p.modules.size)
            p.modules.forEach { (module, level) ->
                buf.writeVarInt(module.ordinal)
                buf.writeVarInt(level)
            }
            buf.writeDouble(p.durability)
            buf.writeBoolean(p.isRegenerating)
        },
        { buf ->
            val size = buf.readVarInt()
            val modules = hashMapOf<ArmorModule, Int>()
            for (index in 0 until size) {
                val ordinal = buf.readVarInt()
                val module = ArmorModule.values()[ordinal]
                val level = buf.readVarInt()
                modules[module] = level
            }
            Payload(modules, buf.readDouble(), buf.readBoolean())
        }
    )

    fun register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)
        ClientPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val client = context.client()
            client.execute {
                val player = client.player!!
                if (player is IRPlayerEntityExtension) {
                    (player.getAppliedModules() as MutableMap<*, *>).clear()
                    payload.modules.forEach(player::applyModule)
                    player.shieldDurability = payload.durability
                    player.isRegenerating = payload.isRegenerating
                }
            }
        }
    }
}
