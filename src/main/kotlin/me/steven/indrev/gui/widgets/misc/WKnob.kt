package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.WWidget
import io.github.cottonmc.cotton.gui.widget.data.InputResult
import me.steven.indrev.packets.common.UpdateKnobValue
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.core.BlockPos
import kotlin.math.atan2

class WKnob(var angle: Float = 30.0f, val pos: BlockPos) : WWidget() {

    override fun paint(ctx: GuiGraphicsExtractor, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        val matrices = ctx.pose()
        matrices.pushMatrix()
        matrices.translate((x + width / 2).toFloat(), (y + width / 2).toFloat())
        matrices.rotate(Math.toRadians(angle.toDouble()).toFloat())
        matrices.translate((-x - width / 2).toFloat(), (-y - height / 2).toFloat())
        ScreenDrawing.texturedRect(ctx, x, y, width, height, KNOB_TEXTURE_ID, -1)
        matrices.popMatrix()

        val textRenderer = Minecraft.getInstance().font
        val text = String.format("%.1f", ((angle - 30) / 300f) * 100) + "%"
        ctx.text(
            Minecraft.getInstance().font,
            text,
            (x - textRenderer.width(text) / 2) + width / 2,
            (y - textRenderer.lineHeight / 2) + height / 2,
            -1,
            true
        )
    }

    private fun calculateAngle(x: Float, y: Float): Float {
        val px = (x / width.toFloat()) - 0.5
        val py = (1 - y / height.toFloat()) - 0.5
        var angle = -(Math.toDegrees(atan2(py, px))).toFloat() + 180
        if (angle > 360) angle -= 360
        return angle.coerceIn(30f, 330f)
    }

    override fun onMouseDrag(event: MouseButtonEvent, deltaX: Double, deltaY: Double): InputResult {
        angle = calculateAngle(event.x().toFloat(), event.y().toFloat())
        return InputResult.PROCESSED
    }

    override fun onMouseUp(event: MouseButtonEvent): InputResult {
        ClientPlayNetworking.send(UpdateKnobValue.Payload(pos, (angle - 30) / 300f))
        return InputResult.PROCESSED
    }

    companion object {
        val KNOB_TEXTURE_ID = identifier("textures/gui/knob.png")
    }
}