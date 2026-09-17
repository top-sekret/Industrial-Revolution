package me.steven.indrev.packets.common

import me.steven.indrev.items.armor.IRModularArmorItem
import me.steven.indrev.items.armor.JetpackHandler
import me.steven.indrev.utils.identifier
import me.steven.indrev.utils.literal
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.ChatFormatting
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.world.entity.EquipmentSlot

object ToggleJetpackPacket {
    val TYPE = CustomPacketPayload.Type<Payload>(identifier("toggle_jetpack"))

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
                val stack = player.getItemBySlot(EquipmentSlot.CHEST)
                val item = stack.item
                if (item is JetpackHandler) {
                    item.toggle(stack)
                    val active = item.isActive(stack)
                    player.sendOverlayMessage(literal(if (item is IRModularArmorItem) "Builtin Jetpack Module" else item.getName(stack).string).withStyle(ChatFormatting.WHITE)
                        .append(
                            if (!active) literal(" OFF").withStyle(ChatFormatting.BOLD, ChatFormatting.RED)
                            else literal(" ON").withStyle(ChatFormatting.BOLD, ChatFormatting.GREEN)
                        ))
                }
            }
        }
    }
}
