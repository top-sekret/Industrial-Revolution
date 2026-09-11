package me.steven.indrev.gui.tooltip.energy

import com.mojang.blaze3d.systems.RenderSystem
import me.steven.indrev.utils.getEnergyString
import me.steven.indrev.utils.identifier
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
import net.minecraft.client.renderer.MultiBufferSource
import me.steven.indrev.utils.literal
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.ChatFormatting
import org.joml.Matrix4f

open class EnergyTooltipComponent(private val data: EnergyTooltipData) : ClientTooltipComponent {
    override fun getHeight(): Int = 18

    override fun getWidth(textRenderer: Font): Int {
        val percentage = if (data.maxEnergy > 0) data.energy * 100 / data.maxEnergy else 0
        val text =
            literal("${getEnergyString(data.energy)} LF (${percentage.toInt()}%)").withStyle(ChatFormatting.GRAY)
        return textRenderer.width(text) + 20
    }

    override fun renderImage(textRenderer: Font, x: Int, y: Int, ctx: GuiGraphics) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f)
        RenderSystem.setShaderTexture(0, identifier("textures/gui/energy_icon.png"))
        ctx.blit(identifier("textures/gui/energy_icon.png"), x, y, 0, 0f, 0f, 18, 18, 18, 18)
    }

    override fun renderText(
        textRenderer: Font,
        x: Int,
        y: Int,
        matrix4f: Matrix4f,
        immediate: MultiBufferSource.BufferSource
    ) {
        val percentage = if (data.maxEnergy > 0) data.energy * 100 / data.maxEnergy else 0
        val text =
            literal("${getEnergyString(data.energy)} LF (${percentage.toInt()}%)").withStyle(ChatFormatting.GRAY)
        textRenderer.drawInBatch(text.getVisualOrderText(), x.toFloat() + 19, (y.toFloat() + 9) - textRenderer.lineHeight / 2, -1, true, matrix4f, immediate, Font.DisplayMode.NORMAL, 0, 15728880)
    }
}