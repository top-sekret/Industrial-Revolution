package me.steven.indrev.packets.common

import me.steven.indrev.api.machines.TransferMode
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.blockentities.GlobalStateController
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.networks.Network
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.Direction

object ConfigureIOPackets  {

    val UPDATE_MACHINE_SIDE_PACKET_ID = identifier("update_machine_side")
    val UPDATE_AUTO_OPERATION_PACKET_ID = identifier("update_auto_pull_push") 

     fun register() {
        ServerPlayNetworking.registerGlobalReceiver(UPDATE_MACHINE_SIDE_PACKET_ID) { server, player, _, buf, _ ->
            val type = buf.readEnum(ConfigurationType::class.java)
            val pos = buf.readBlockPos()
            val dir = Direction.from3DDataValue(buf.readInt())
            val mode = TransferMode.values()[buf.readInt()]
            server.execute {
                val world = player.level()
                val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return@execute
                blockEntity.getCurrentConfiguration(type)[dir] = mode
                blockEntity.setChanged()
                GlobalStateController.update(world, pos, false)
                world.blockUpdated(pos, blockEntity.blockState.block)
                val networkState = Network.Type.ENERGY.getNetworkState(world as ServerLevel)
                Network.handleUpdate(networkState, pos.relative(dir))
            }
        }

        ServerPlayNetworking.registerGlobalReceiver(UPDATE_AUTO_OPERATION_PACKET_ID) { server, player, _, buf, _ ->
            val type = buf.readEnum(ConfigurationType::class.java)
            val opType = buf.readByte()
            val pos = buf.readBlockPos()
            val value = buf.readBoolean()
            server.execute {
                val world = player.level()
                val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return@execute
                if (opType.toInt() == 0)
                    blockEntity.getCurrentConfiguration(type).autoPush = value
                else
                    blockEntity.getCurrentConfiguration(type).autoPull = value
                blockEntity.setChanged()
            }
        }
    }
}