package me.steven.indrev.items.armor

import me.steven.indrev.tools.modular.Module
import net.minecraft.client.Minecraft
import net.minecraft.world.item.TooltipFlag
import net.minecraft.client.KeyMapping
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting
import net.minecraft.world.level.Level

open class IRModuleItem(val module: Module, settings: Properties) : Item(settings) {

    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: net.minecraft.world.item.component.TooltipDisplay,
        builder: java.util.function.Consumer<Component>,
        flag: TooltipFlag
    ) {
        val lines = mutableListOf<Component>()
        if (Minecraft.getInstance().hasShiftDown()) {
            module.getTooltip(stack, lines)
        } else {
            lines.add(translatable("gui.indrev.tooltip.press_shift", literal("").append(KeyMapping.createNameSupplier("key.keyboard.left.shift").get()).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC)).withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC))
        }
        lines.forEach { builder.accept(it) }
    }
}