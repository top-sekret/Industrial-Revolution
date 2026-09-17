package me.steven.indrev.packets.common

import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import me.steven.indrev.utils.literal
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

object ToggleGamerAxePacket {
    val TYPE = CustomPacketPayload.Type<Payload>(identifier("toggle_gamer_axe"))

    object Payload : CustomPacketPayload {
        override fun type() = TYPE
    }

    val CODEC: StreamCodec<RegistryFriendlyByteBuf, Payload> = CustomPacketPayload.codec(
        { _, _ -> },
        { Payload }
    )

    fun register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)
        ServerPlayNetworking.registerGlobalReceiver(TYPE) { _, context ->
            val server = context.server()
            val player = context.player()
            server.run {
                val stack = player.mainHandItem
                if (stack.`is`(IRItemRegistry.GAMER_AXE_ITEM)) {
                    val active = stack.components.getOrDefault(IRDataComponents.GAMER_AXE_ACTIVE, false)
                    if (!active || !stack.components.has(IRDataComponents.GAMER_AXE_PROGRESS)) {
                        stack.set(IRDataComponents.GAMER_AXE_ACTIVE, true)
                        stack.set(IRDataComponents.GAMER_AXE_PROGRESS, 0f)
                    } else if (active) {
                        val itemIo = energyOf(stack)!!
                        if (itemIo.amount > 0) {
                            stack.set(IRDataComponents.GAMER_AXE_ACTIVE, !active)
                            val color = if (!active) ChatFormatting.GREEN else ChatFormatting.RED
                            player.sendOverlayMessage(literal("").append(stack.hoverName).withStyle(stack.rarity.color()).append(": ").append(translatable("item.indrev.gamer_axe.${!active}").withStyle(color, ChatFormatting.BOLD)))
                        } else {
                            player.sendOverlayMessage(literal("Not enough energy!"))
                        }
                    }
                }
            }
        }
    }
}
