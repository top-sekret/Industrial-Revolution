package me.steven.indrev.packets.common

import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.utils.identifier
import me.steven.indrev.utils.isLoaded
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object FluidGuiHandInteractionPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("fluid_widget_click"))

    data class Payload(val tank: Int) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeVarInt(p.tank) },
        { buf -> Payload(buf.readVarInt()) }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)
        ServerPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            val screenHandler = player.containerMenu as? IRGuiScreenHandler ?: return@registerGlobalReceiver
            server.run {
                screenHandler.ctx.execute { _, pos ->
                    val world = player.level()
                    if (world.isLoaded(pos)) {
                        val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return@execute
                        val fluidComponent = blockEntity.fluidComponent ?: return@execute
                        val handStorage = ContainerItemContext.ofPlayerCursor(player, screenHandler).find(FluidStorage.ITEM)
                        val res = StorageUtil.move(handStorage, fluidComponent[payload.tank], { true }, Long.MAX_VALUE, null)
                        if (res == 0L)
                            StorageUtil.move(fluidComponent[payload.tank], handStorage, { true }, Long.MAX_VALUE, null)
                    }
                }
            }
        }
    }
}
