package me.steven.indrev.packets.common

import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import me.steven.indrev.utils.literal
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting
import net.minecraft.world.InteractionResultHolder

object ToggleGamerAxePacket {
    val PACKET_ID = identifier("toggle_gamer_axe")

    fun register() {
        ServerPlayNetworking.registerGlobalReceiver(PACKET_ID) { server, player, _, _, _ ->
            server.execute {
                val stack = player.mainHandItem
                if (stack.`is`(IRItemRegistry.GAMER_AXE_ITEM)) {
                    val tag = stack?.orCreateTag
                    if (tag?.contains("Active") == false || tag?.contains("Progress") == false) {
                        tag.putBoolean("Active", true)
                        tag.putFloat("Progress", 0f)
                    } else if (tag?.contains("Active") == true) {
                        val active = !tag.getBoolean("Active")
                        val itemIo = energyOf(stack)!!
                        if (itemIo.amount > 0) {
                            stack.orCreateTag.putBoolean("Active", active)
                            val color = if (active) ChatFormatting.GREEN else ChatFormatting.RED
                            player.displayClientMessage(literal("").append(stack.hoverName).withStyle(stack.rarity.color).append(": ").append(translatable("item.indrev.gamer_axe.$active").withStyle(color, ChatFormatting.BOLD)), true)
                        } else {
                            player.displayClientMessage(literal("Not enough energy!"), true)
                        }
                    }
                }
            }
        }
    }
}