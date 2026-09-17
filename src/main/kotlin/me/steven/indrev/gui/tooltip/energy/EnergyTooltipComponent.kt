package me.steven.indrev.gui.tooltip.energy

import me.steven.indrev.utils.getEnergyString
import me.steven.indrev.utils.identifier
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
import me.steven.indrev.utils.literal
import net.minecraft.ChatFormatting

open class EnergyTooltipComponent(private val data: EnergyTooltipData) : ClientTooltipComponent {
    override fun getHeight(font: Font): Int = 18

    override fun getWidth(textRenderer: Font): Int {
        val percentage = if (data.maxEnergy > 0) data.energy * 100 / data.maxEnergy else 0
        val text =
            literal("${getEnergyString(data.energy)} LF (${percentage.toInt()}%)").withStyle(ChatFormatting.GRAY)
        return textRenderer.width(text) + 20
    }

    override fun extractImage(font: Font, x: Int, y: Int, w: Int, h: Int, graphics: GuiGraphicsExtractor) {
        graphics.blit(identifier("textures/gui/energy_icon.png"), x, y, x + 18, y + 18, 0f, 1f, 0f, 1f)
    }

    override fun extractText(graphics: GuiGraphicsExtractor, textRenderer: Font, x: Int, y: Int) {
        val percentage = if (data.maxEnergy > 0) data.energy * 100 / data.maxEnergy else 0
        val text =
            literal("${getEnergyString(data.energy)} LF (${percentage.toInt()}%)").withStyle(ChatFormatting.GRAY)
        graphics.text(textRenderer, text.getVisualOrderText(), x + 19, y + 9 - textRenderer.lineHeight / 2, -1, true)
    }
}
