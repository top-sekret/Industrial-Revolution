package me.steven.indrev.gui.tooltip.modular

import me.steven.indrev.gui.tooltip.energy.EnergyTooltipComponent
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.world.item.ItemStack
import kotlin.math.ceil

class ModularTooltipComponent(private val data: ModularTooltipData) : EnergyTooltipComponent(data) {

    override fun getHeight(font: Font): Int = if (Minecraft.getInstance().hasShiftDown()) 18 else 18 + 18 * (ceil(data.modules.size / 5.0).toInt())

    override fun getWidth(textRenderer: Font): Int {
        val energyWidth = super.getWidth(textRenderer)
        var cX = 0
        data.modules.forEachIndexed { index, module ->
            val level = data.levelProvider(module)
            cX += (level * 5) + 18
            if (index + 1 % 5 == 0)
                return cX
        }
        return cX.coerceAtLeast(energyWidth)
    }

    override fun extractImage(font: Font, x: Int, y: Int, w: Int, h: Int, ctx: GuiGraphicsExtractor) {
        super.extractImage(font, x, y, w, h, ctx)
        if (Minecraft.getInstance().hasShiftDown()) return

        var cX = x
        var cY = y + 18
        data.modules.sortedByDescending { data.levelProvider(it) }.forEachIndexed { index, module ->
            val level = data.levelProvider(module)
            cX += level * 5
            repeat(level) {
                cX -= 5
                ctx.item(ItemStack(module.item.asItem()), cX, cY)
            }
            cX += (level * 5) + 18
            if (index + 1 % 5 == 0) {
                cY += 18
                cX = x
            }
        }
    }
}
