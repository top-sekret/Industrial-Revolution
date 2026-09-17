package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.WWidget
import net.minecraft.client.gui.GuiGraphicsExtractor
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.resources.Identifier

class WDynamicSprite(val provider: () -> Identifier) : WWidget() {
    override fun paint(ctx: GuiGraphicsExtractor, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        ScreenDrawing.texturedRect(ctx, x, y, width, height, provider(), -1)
    }
}