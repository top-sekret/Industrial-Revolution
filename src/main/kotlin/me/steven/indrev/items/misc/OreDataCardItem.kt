package me.steven.indrev.items.misc

import me.steven.indrev.api.OreDataCards
import me.steven.indrev.gui.tooltip.oredatacards.OreDataCardTooltipData
import me.steven.indrev.utils.itemSettings
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting
import net.minecraft.world.level.Level
import java.util.*
import kotlin.math.roundToInt

class OreDataCardItem(id: String) : Item(itemSettings(id).stacksTo(1)) {
    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: net.minecraft.world.item.component.TooltipDisplay,
        builder: java.util.function.Consumer<Component>,
        flag: TooltipFlag
    ) {
        val data = OreDataCards.readNbt(stack) ?: return
        if (!data.isValid()) {
            builder.accept(literal("Invalid data card!").withStyle(ChatFormatting.RED))
        }
    }

    override fun getName(stack: ItemStack): Component {
        return if (OreDataCards.readNbt(stack) == null) translatable("item.indrev.empty_ore_data_card")
        else super.getName(stack)
    }

    override fun isBarVisible(stack: ItemStack): Boolean {
        return OreDataCards.readNbt(stack) != null
    }

    override fun getBarColor(stack: ItemStack): Int {
        val data = OreDataCards.readNbt(stack) ?: return -1
        return if (!data.isValid()) return 0xff0000 else 0xffffff
    }

    override fun getBarWidth(stack: ItemStack): Int {
        val data = OreDataCards.readNbt(stack) ?: return 0
        if (!data.isValid()) return 13
        return 13-((OreDataCards.MAX_SIZE - (data.maxCycles - data.used)) * 13.0f / OreDataCards.MAX_SIZE.toDouble()).roundToInt()
    }

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val data = OreDataCards.readNbt(stack)
        if (data?.isValid() != true) return Optional.empty()
        return Optional.of(OreDataCardTooltipData(data))
    }
}