package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.widget.WWidget
import net.minecraft.client.gui.GuiGraphicsExtractor

class WStaticTooltip : WWidget() {
    override fun paint(ctx: GuiGraphicsExtractor, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        val border = -267386864
        ctx.fill(x - 3, y - 4, x + width + 3, y - 3, border)
        ctx.fill(x - 3, y + height + 3, x + width + 3, y + height + 4, border)
        ctx.fill(x - 3, y - 3, x + width + 3, y + height + 3, border)
        ctx.fill(x - 4, y - 3, x - 3, y + height + 3, border)
        ctx.fill(x + width + 3, y - 3, x + width + 4, y + height + 3, border)
        ctx.fillGradient(x - 3, y - 2, x - 2, y + height + 2, 1347420415, 1344798847)
        ctx.fillGradient(x + width + 2, y - 2, x + width + 3, y + height + 2, 1347420415, 1344798847)
        ctx.fill(x - 3, y - 3, x + width + 3, y - 2, 1347420415)
        ctx.fill(x - 3, y + height + 2, x + width + 3, y + height + 3, 1344798847)
    }
}
