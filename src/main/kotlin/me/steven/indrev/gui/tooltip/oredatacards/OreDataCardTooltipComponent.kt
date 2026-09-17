package me.steven.indrev.gui.tooltip.oredatacards

import me.steven.indrev.api.OreDataCards
import me.steven.indrev.utils.drawCircle
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
import net.minecraft.world.item.ItemStack
import me.steven.indrev.utils.literal
import net.minecraft.ChatFormatting

class OreDataCardTooltipComponent(val data: OreDataCardTooltipData) : ClientTooltipComponent {
    override fun getHeight(font: Font): Int {
        return 18 * (if (data.cardData.rng == 0) 3 else 4) + (18* data.cardData.entries.size / 4) + 18
    }

    override fun getWidth(textRenderer: Font): Int {
        val text = literal("Cycle: ").withStyle { s -> s.withColor(0x007E7E) }.append(literal("${data.cardData.speed} ticks (${data.cardData.energyRequired} LF/tick)").withStyle(ChatFormatting.WHITE))
        return textRenderer.width(text) + 9
    }

    override fun extractText(graphics: GuiGraphicsExtractor, textRenderer: Font, x: Int, y: Int) {
        val speed = literal("Cycle: ").withStyle { s -> s.withColor(0x007E7E) }.append(literal("${data.cardData.speed} ticks (${data.cardData.energyRequired} LF/tick)").withStyle(ChatFormatting.WHITE))
        graphics.text(textRenderer, speed, x + 3, y + 4 + 18 * 3 + (18 * (data.cardData.entries.size / 4)), -1)

        val dataTxt = "${(data.cardData.maxCycles - data.cardData.used) * 100 / OreDataCards.MAX_SIZE}%"
        val width = textRenderer.width(dataTxt)
        graphics.text(textRenderer, dataTxt, x + textRenderer.width(speed) - 17 - width / 2, y + 15, -1)
        graphics.text(textRenderer, "Types", x + 3, y + 5, 0x007E7E)

        val richness = literal("Richness: ").withStyle { s -> s.withColor(0x007E7E) }.append(literal("${(data.cardData.richness * 100).toInt()}%").withStyle(ChatFormatting.WHITE))
        graphics.text(textRenderer, richness, x + 3, y + 4 + 18 * 2 + (18 * (data.cardData.entries.size / 4)), -1)

        if (data.cardData.rng == -1) {
            graphics.text(textRenderer, "-RNG", x, y + 16 * 5, -1)
        } else if (data.cardData.rng == 1) {
            graphics.text(textRenderer, "+RNG", x, y + 16 * 5, -1)
        }
    }

    override fun extractImage(textRenderer: Font, x: Int, y: Int, w: Int, h: Int, ctx: GuiGraphicsExtractor) {
        val text = literal("Cycle: ").withStyle { s -> s.withColor(0x007E7E) }.append(literal("${data.cardData.speed} ticks (${data.cardData.energyRequired} LF/tick)").withStyle(ChatFormatting.WHITE))

        data.cardData.entries.forEachIndexed { index, entry ->
            ctx.itemDecorations(textRenderer, ItemStack(entry.item), x + 6 + (index % 3 * 18), y + 17 + (18 * (index / 3)))
        }

        val width = 18 * 2
        val offset = textRenderer.width(text) - width
        drawCircle(ctx, 1,1, x + offset, y, width) { _, _ -> 0x22FFFFFF.toInt() }
        drawCircle(ctx, data.cardData.maxCycles, OreDataCards.MAX_SIZE, x + offset, y, width) { _, _ -> 0xFF0000FF.toInt() }
        drawCircle(ctx, data.cardData.used, OreDataCards.MAX_SIZE, x + offset, y, width) { _, _ -> 0xFFFF0000.toInt() }
    }
}
