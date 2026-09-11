package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.WWidget
import io.github.cottonmc.cotton.gui.widget.data.HorizontalAlignment
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.network.chat.Component

class WText(
    private val string: () -> Component,
    private val alignment: HorizontalAlignment = HorizontalAlignment.CENTER,
    private val color: Int = -1
) : WWidget() {
    constructor(string: Component, alignment: HorizontalAlignment = HorizontalAlignment.CENTER, color: Int = -1) : this(
        { string },
        alignment,
        color
    )

    override fun paint(context: GuiGraphics?, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        var alignedX = x.toDouble()
        val text = string()
        if (alignment == HorizontalAlignment.CENTER) {
            alignedX -= Minecraft.getInstance().font.width(text) / 2.0
            context?.drawString(Minecraft.getInstance().font, text, alignedX.toInt(), y.toInt(), color, true)
            return
        }
        ScreenDrawing.drawString(context, text.getVisualOrderText(), alignment, alignedX.toInt(), y, this.width, color)
    }
}