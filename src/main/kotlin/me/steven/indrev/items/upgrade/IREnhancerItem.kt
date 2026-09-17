package me.steven.indrev.items.upgrade

import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.gui.IRInventoryScreen
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.utils.EMPTY
import net.minecraft.client.Minecraft
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting
import net.minecraft.world.level.Level
import java.util.*

class IREnhancerItem(settings: Properties, val enhancer: Enhancer) : Item(settings) {
    override fun appendHoverText(stack: ItemStack, context: Item.TooltipContext, display: net.minecraft.world.item.component.TooltipDisplay, builder: java.util.function.Consumer<Component>, flag: TooltipFlag) {
        val lines = mutableListOf<Component>()
        lines.add(translatable("item.indrev.${enhancer.toString().lowercase(Locale.getDefault())}_enhancer.tooltip").withStyle(ChatFormatting.GREEN))
        lines.add(EMPTY)
        val currentScreen = Minecraft.getInstance().gui.screen()
        if (currentScreen is IRInventoryScreen<*>) {
            val handler = currentScreen.menu as? IRGuiScreenHandler ?: return
            handler.ctx.execute { world, pos ->
                val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return@execute
                val enhancerComponent = blockEntity.enhancerComponent ?: return@execute
                if (!enhancerComponent.compatible.contains(enhancer))
                    lines.add(translatable("item.indrev.enhancers.incompatible").withStyle(ChatFormatting.DARK_RED))
                else
                    lines.add(translatable("item.indrev.enhancers.count", enhancerComponent.maxSlotCount(enhancer)).withStyle(ChatFormatting.AQUA))
            }
        }
        lines.forEach { builder.accept(it) }
    }
}