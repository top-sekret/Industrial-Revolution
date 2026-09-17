package me.steven.indrev.packets.common

import me.steven.indrev.api.machines.TransferMode
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.blockentities.GlobalStateController
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.networks.Network
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerLevel

object ConfigureIOPackets {

    val UPDATE_MACHINE_SIDE_TYPE = CustomPacketPayload.Type<MachineSidePayload>(identifier("update_machine_side"))
    val UPDATE_AUTO_OPERATION_TYPE = CustomPacketPayload.Type<AutoOperationPayload>(identifier("update_auto_pull_push"))

    data class MachineSidePayload(val type: ConfigurationType, val pos: BlockPos, val dir: Direction, val mode: TransferMode) : CustomPacketPayload {
        override fun type() = UPDATE_MACHINE_SIDE_TYPE
    }

    val MACHINE_SIDE_CODEC: StreamCodec<RegistryFriendlyByteBuf, MachineSidePayload> = CustomPacketPayload.codec(
        { p, buf ->
            buf.writeEnum(p.type)
            buf.writeBlockPos(p.pos)
            buf.writeVarInt(p.dir.ordinal)
            buf.writeVarInt(p.mode.ordinal)
        },
        { buf ->
            MachineSidePayload(buf.readEnum(ConfigurationType::class.java), buf.readBlockPos(), Direction.from3DDataValue(buf.readVarInt()), TransferMode.values()[buf.readVarInt()])
        }
    )

    data class AutoOperationPayload(val type: ConfigurationType, val opType: Int, val pos: BlockPos, val value: Boolean) : CustomPacketPayload {
        override fun type() = UPDATE_AUTO_OPERATION_TYPE
    }

    val AUTO_OPERATION_CODEC: StreamCodec<RegistryFriendlyByteBuf, AutoOperationPayload> = CustomPacketPayload.codec(
        { p, buf ->
            buf.writeEnum(p.type)
            buf.writeByte(p.opType)
            buf.writeBlockPos(p.pos)
            buf.writeBoolean(p.value)
        },
        { buf ->
            AutoOperationPayload(buf.readEnum(ConfigurationType::class.java), buf.readByte().toInt(), buf.readBlockPos(), buf.readBoolean())
        }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(UPDATE_MACHINE_SIDE_TYPE, MACHINE_SIDE_CODEC)
        ServerPlayNetworking.registerGlobalReceiver(UPDATE_MACHINE_SIDE_TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val world = player.level()
                val blockEntity = world.getBlockEntity(payload.pos) as? MachineBlockEntity<*> ?: return@run
                blockEntity.getCurrentConfiguration(payload.type)[payload.dir] = payload.mode
                blockEntity.setChanged()
                GlobalStateController.update(world, payload.pos, false)
                world.updateNeighborsAt(payload.pos, blockEntity.blockState.block)
                val networkState = Network.Type.ENERGY.getNetworkState(world as ServerLevel)
                Network.handleUpdate(networkState, payload.pos.relative(payload.dir))
            }
        }

        PayloadTypeRegistry.serverboundPlay().register(UPDATE_AUTO_OPERATION_TYPE, AUTO_OPERATION_CODEC)
        ServerPlayNetworking.registerGlobalReceiver(UPDATE_AUTO_OPERATION_TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val world = player.level()
                val blockEntity = world.getBlockEntity(payload.pos) as? MachineBlockEntity<*> ?: return@run
                if (payload.opType == 0)
                    blockEntity.getCurrentConfiguration(payload.type).autoPush = payload.value
                else
                    blockEntity.getCurrentConfiguration(payload.type).autoPull = payload.value
                blockEntity.setChanged()
            }
        }
    }
}
