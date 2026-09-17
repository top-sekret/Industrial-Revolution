package me.steven.indrev.packets.common

import me.steven.indrev.blockentities.modularworkbench.ModularWorkbenchBlockEntity
import me.steven.indrev.gui.screenhandlers.machines.ModularWorkbenchScreenHandler
import me.steven.indrev.recipes.machines.ModuleRecipe
import me.steven.indrev.utils.getRecipes
import me.steven.indrev.utils.identifier
import me.steven.indrev.utils.isLoaded
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.BlockPos
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

object SelectModuleOnWorkbenchPacket {

    val TYPE = CustomPacketPayload.Type<Payload>(identifier("module_select_packet"))

    data class Payload(val syncId: Int, val recipeId: Identifier, val pos: BlockPos) : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { p, buf -> buf.writeVarInt(p.syncId); buf.writeIdentifier(p.recipeId); buf.writeBlockPos(p.pos) },
        { buf -> Payload(buf.readVarInt(), buf.readIdentifier(), buf.readBlockPos()) }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)
        ServerPlayNetworking.registerGlobalReceiver(TYPE) { payload, context ->
            val server = context.server()
            val player = context.player()
            val screenHandler = player.containerMenu as? ModularWorkbenchScreenHandler ?: return@registerGlobalReceiver
            if (payload.syncId != screenHandler.containerId) return@registerGlobalReceiver
            server.run {
                val world = player.level()
                if (world.isLoaded(payload.pos)) {
                    val recipe = server.recipeManager.getRecipes(ModuleRecipe.TYPE)[payload.recipeId]!!
                    screenHandler.layoutSlots(recipe)
                    val blockEntity = world.getBlockEntity(payload.pos) as? ModularWorkbenchBlockEntity ?: return@run
                    blockEntity.selectedRecipe = payload.recipeId
                    blockEntity.setChanged()
                    blockEntity.sync()
                }
            }
        }
    }
}
