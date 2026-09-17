package me.steven.indrev.packets.common

import me.steven.indrev.networks.EndpointData
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.item.ItemNetworkState
import me.steven.indrev.packets.client.ClientItemPipePackets
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemStack

object ItemPipePackets {

    val CLICK_FILTER_SLOT_TYPE = CustomPacketPayload.Type<ClickFilterSlotPayload>(identifier("click_filter_slot"))
    val CHANGE_FILTER_MODE_TYPE = CustomPacketPayload.Type<ChangeFilterModePayload>(identifier("change_whitelist_mode"))
    val CHANGE_SERVO_MODE_TYPE = CustomPacketPayload.Type<ChangeServoModePayload>(identifier("change_servo_mode"))

    data class ClickFilterSlotPayload(val slotIndex: Int, val dir: Direction, val pos: BlockPos) : CustomPacketPayload {
        override fun type() = CLICK_FILTER_SLOT_TYPE
    }

    val CLICK_FILTER_SLOT_CODEC: StreamCodec<RegistryFriendlyByteBuf, ClickFilterSlotPayload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeVarInt(p.slotIndex); buf.writeEnum(p.dir); buf.writeBlockPos(p.pos) },
        { buf -> ClickFilterSlotPayload(buf.readVarInt(), buf.readEnum(Direction::class.java), buf.readBlockPos()) }
    )

    data class ChangeFilterModePayload(val dir: Direction, val pos: BlockPos, val field: Int, val value: Boolean) : CustomPacketPayload {
        override fun type() = CHANGE_FILTER_MODE_TYPE
    }

    val CHANGE_FILTER_MODE_CODEC: StreamCodec<RegistryFriendlyByteBuf, ChangeFilterModePayload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeEnum(p.dir); buf.writeBlockPos(p.pos); buf.writeVarInt(p.field); buf.writeBoolean(p.value) },
        { buf -> ChangeFilterModePayload(buf.readEnum(Direction::class.java), buf.readBlockPos(), buf.readVarInt(), buf.readBoolean()) }
    )

    data class ChangeServoModePayload(val dir: Direction, val pos: BlockPos, val mode: EndpointData.Mode) : CustomPacketPayload {
        override fun type() = CHANGE_SERVO_MODE_TYPE
    }

    val CHANGE_SERVO_MODE_CODEC: StreamCodec<RegistryFriendlyByteBuf, ChangeServoModePayload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeEnum(p.dir); buf.writeBlockPos(p.pos); buf.writeEnum(p.mode) },
        { buf -> ChangeServoModePayload(buf.readEnum(Direction::class.java), buf.readBlockPos(), buf.readEnum(EndpointData.Mode::class.java)) }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(CLICK_FILTER_SLOT_TYPE, CLICK_FILTER_SLOT_CODEC)
        ServerPlayNetworking.registerGlobalReceiver(CLICK_FILTER_SLOT_TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val cursorStack = player.containerMenu.carried
                val state = Network.Type.ITEM.getNetworkState(player.level() as ServerLevel) as? ItemNetworkState ?: return@run
                val data = state.getFilterData(payload.pos, payload.dir)
                if (cursorStack.isEmpty) data.filter[payload.slotIndex] = ItemStack.EMPTY
                else data.filter[payload.slotIndex] = cursorStack.copy().also { it.count = 1 }
                state.setDirty()
                ServerPlayNetworking.send(player, ClientItemPipePackets.Payload(payload.slotIndex, data.filter[payload.slotIndex]))
            }
        }

        PayloadTypeRegistry.serverboundPlay().register(CHANGE_FILTER_MODE_TYPE, CHANGE_FILTER_MODE_CODEC)
        ServerPlayNetworking.registerGlobalReceiver(CHANGE_FILTER_MODE_TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val state = Network.Type.ITEM.getNetworkState(player.level() as ServerLevel) as? ItemNetworkState ?: return@run
                val data = state.getFilterData(payload.pos, payload.dir, true)
                when (payload.field) {
                    0 -> data.whitelist = payload.value
                    1 -> data.matchDurability = payload.value
                    2 -> data.matchTag = payload.value
                    else -> return@run
                }
                state.setDirty()
            }
        }

        PayloadTypeRegistry.serverboundPlay().register(CHANGE_SERVO_MODE_TYPE, CHANGE_SERVO_MODE_CODEC)
        ServerPlayNetworking.registerGlobalReceiver(CHANGE_SERVO_MODE_TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val state = Network.Type.ITEM.getNetworkState(player.level() as ServerLevel) as? ItemNetworkState ?: return@run
                val data = state.getEndpointData(payload.pos, payload.dir, true) ?: return@run
                data.mode = payload.mode
                state.setDirty()
            }
        }
    }
}
