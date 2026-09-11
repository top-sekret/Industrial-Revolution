package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.WWidget
import io.github.cottonmc.cotton.gui.widget.data.InputResult
import me.steven.indrev.packets.common.UpdateKnobValue.UPDATE_EFFICIENCY_PACKET
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.core.BlockPos
import com.mojang.math.Axis
import kotlin.math.atan2

class WKnob(var angle: Float = 30.0f, val pos: BlockPos) : WWidget() {

    override fun paint(ctx: GuiGraphics, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        val matrices = ctx.pose()
        matrices?.run {
            pushPose()
            translate(x.toDouble() + width / 2.0, y.toDouble() + width / 2.0, 0.0)
            mulPose(Axis.ZP.rotationDegrees(angle))
            translate(-x.toDouble() - width / 2.0, -y.toDouble() - width / 2.0, 0.0)
            ScreenDrawing.texturedRect(ctx, x, y, width, height, KNOB_TEXTURE_ID, -1)
            popPose()
        }

        val textRenderer = Minecraft.getInstance().font
        val text = String.format("%.1f", ((angle - 30) / 300f) * 100) + "%"
        ctx.drawString(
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

    override fun onMouseDrag(x: Int, y: Int, button: Int, deltaX: Double, deltaY: Double): InputResult {
        angle = calculateAngle(x.toFloat(), y.toFloat())
        return InputResult.PROCESSED
    }

    override fun onMouseUp(x: Int, y: Int, button: Int): InputResult {
        val buf = PacketByteBufs.create()

        buf.writeBlockPos(pos)
        buf.writeFloat((angle - 30) / 300f)
        ClientPlayNetworking.send(UPDATE_EFFICIENCY_PACKET, buf)
        return InputResult.PROCESSED
    }

    companion object {
        val KNOB_TEXTURE_ID = identifier("textures/gui/knob.png")
    }
}