package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.widget.WWidget
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import com.mojang.blaze3d.vertex.PoseStack

class WPlayerRender : WWidget() {
    override fun paint(ctx:GuiGraphics, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        InventoryScreen.renderEntityInInventoryFollowsMouse(ctx, x, y, 30, -mouseX.toFloat(), -mouseY.toFloat(), Minecraft.getInstance().player)
    }
}