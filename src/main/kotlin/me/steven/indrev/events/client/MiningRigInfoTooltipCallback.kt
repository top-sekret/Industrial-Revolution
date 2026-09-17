package me.steven.indrev.events.client

import me.steven.indrev.api.OreDataCards
import me.steven.indrev.blockentities.miningrig.DataCardWriterBlockEntity
import me.steven.indrev.gui.screenhandlers.machines.DataCardWriterScreenHandler
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.minecraft.client.Minecraft
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting

object MiningRigInfoTooltipCallback : ItemTooltipCallback {
    override fun getTooltip(stack: ItemStack, ctx: Item.TooltipContext, tooltipFlag: TooltipFlag, lines: MutableList<Component>) {
        val handler = Minecraft.getInstance().player?.containerMenu
        if (handler is DataCardWriterScreenHandler) {

            val index = lines.size

            handler.ctx.execute { world, pos ->
                val blockEntity = world.getBlockEntity(pos) as? DataCardWriterBlockEntity ?: return@execute
                DataCardWriterBlockEntity.ORES_SLOTS.forEach { slot ->
                    val oreStack = blockEntity.inventoryComponent!!.inventory.getItem(slot)
                    if (oreStack.equals(stack) && stack.count < 64) {
                        lines.add(index, literal("Missing ${64-stack.count} blocks.").withStyle(ChatFormatting.RED))
                        lines.add(index, literal("Not enough blocks to collect data.").withStyle(ChatFormatting.RED))
                    }
                }
            }

            val data: OreDataCards.Data = handler.ctx.evaluate { world, pos ->
                val blockEntity = world.getBlockEntity(pos) as? DataCardWriterBlockEntity ?: return@evaluate OreDataCards.INVALID_DATA
                val cardStack = blockEntity.inventoryComponent!!.inventory.getItem(0)
                OreDataCards.readNbt(cardStack) ?: OreDataCards.INVALID_DATA
            }.orElse(OreDataCards.INVALID_DATA)

            val modifier = OreDataCards.Modifier.byItem(stack.item)
            var remainingLevels = 0
            var level = 0
            when (modifier) {
                OreDataCards.Modifier.RICHNESS -> {
                    level = stack.count / 16
                    remainingLevels = 40 - (data.modifiersUsed[modifier] ?: 0)
                }
                OreDataCards.Modifier.SPEED, OreDataCards.Modifier.SIZE -> {
                    level = stack.count / 64
                    remainingLevels = 1
                }
                OreDataCards.Modifier.RNG -> {}
                else -> return
            }


            val modifierName = translatable(modifier.translationKey)
            if (remainingLevels <= 0)
                lines.add(index, literal("Cannot increase ").append(modifierName).append(" level anymore").withStyle(
                    ChatFormatting.RED))
            else if (level > 0)
                lines.add(index, literal("+$level ").append(modifierName).append(" modifiers").withStyle(ChatFormatting.GREEN))
            else
                lines.add(index, literal("Not enough to increase ").append(modifierName).withStyle(ChatFormatting.RED))
        }
    }
}