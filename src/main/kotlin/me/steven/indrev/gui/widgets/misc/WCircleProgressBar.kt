package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.WWidget
import me.steven.indrev.utils.drawCircle
import net.minecraft.client.gui.GuiGraphics
import com.mojang.blaze3d.vertex.PoseStack
import kotlin.math.*

open class WCircleProgressBar(val value: () -> Int, val max: () -> Int, val colorProvider: (Int, Int) -> Int) : WWidget() {


    override fun paint(context: GuiGraphics, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        val matrices = context.pose()
        matrices.pushPose()
        matrices.translate(0.0, 0.0, 300.0)

        drawCircle(context, value(), max(), x, y, width, colorProvider)

        matrices.popPose()
    }
}