package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.widget.WWidget
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen

class WPlayerRender : WWidget() {
    override fun paint(ctx: GuiGraphicsExtractor, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        val player = Minecraft.getInstance().player ?: return
        InventoryScreen.extractEntityInInventoryFollowsMouse(
            ctx, x, y, x + width, y + height, 30, 0.0625f,
            mouseX.toFloat(), mouseY.toFloat(), player
        )
    }
}