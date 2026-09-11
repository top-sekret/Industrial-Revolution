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
    override fun appendHoverText(stack: ItemStack?, world: Level?, tooltip: MutableList<Component>?, context: TooltipFlag?) {
        tooltip?.add(translatable("item.indrev.${enhancer.toString().lowercase(Locale.getDefault())}_enhancer.tooltip").withStyle(ChatFormatting.GREEN))
        tooltip?.add(EMPTY)
        val currentScreen = Minecraft.getInstance().screen
        if (currentScreen is IRInventoryScreen<*>) {
            val handler = currentScreen.menu as? IRGuiScreenHandler ?: return
            handler.ctx.execute { _, pos ->
                val blockEntity = world?.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return@execute
                val enhancerComponent = blockEntity.enhancerComponent ?: return@execute
                if (!enhancerComponent.compatible.contains(enhancer))
                    tooltip?.add(translatable("item.indrev.enhancers.incompatible").withStyle(ChatFormatting.DARK_RED))
                else
                    tooltip?.add(translatable("item.indrev.enhancers.count", enhancerComponent.maxSlotCount(enhancer)).withStyle(ChatFormatting.AQUA))
            }
        }
    }
}