package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.widget.WWidget
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.InventoryScreen

class WPlayerRender : WWidget() {
    override fun paint(ctx: GuiGraphicsExtractor, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        val player = Minecraft.getInstance().player ?: return
        // 26.2: extractEntityInInventoryFollowsMouse takes a bounding rect, not an anchor point.
        // Layout places this widget at the bottom-center anchor (old drawEntity semantics), so
        // build the rect around it: 26x54 box extending up-left/up-right from the anchor.
        // LibGui passes mouse coords relative to the widget (screenX - x), but vanilla expects
        // screen-absolute coords here — convert back by adding the widget's screen position.
        InventoryScreen.extractEntityInInventoryFollowsMouse(
            ctx, x - 13, y - 54, x + 13, y, 30, 0.0625f,
            (x + mouseX).toFloat(), (y + mouseY).toFloat(), player
        )
    }
}