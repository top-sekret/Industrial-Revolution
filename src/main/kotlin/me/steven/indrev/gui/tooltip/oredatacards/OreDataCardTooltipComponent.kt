package me.steven.indrev.gui.tooltip.oredatacards

import me.steven.indrev.api.OreDataCards
import me.steven.indrev.utils.drawCircle
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.entity.ItemRenderer
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.item.ItemStack
import me.steven.indrev.utils.literal
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.ChatFormatting
import org.joml.Matrix4f

class OreDataCardTooltipComponent(val data: OreDataCardTooltipData) : ClientTooltipComponent {
    override fun getHeight(): Int {
        return 18 * (if (data.cardData.rng == 0) 3 else 4) + (18* data.cardData.entries.size / 4) + 18
    }

    override fun getWidth(textRenderer: Font): Int {
        val text = literal("Cycle: ").withStyle { s -> s.withColor(0x007E7E) }.append(literal("${data.cardData.speed} ticks (${data.cardData.energyRequired} LF/tick)").withStyle(ChatFormatting.WHITE))
        return textRenderer.width(text) + 9
    }

    override fun renderText(
        textRenderer: Font,
        x: Int,
        y: Int,
        matrix: Matrix4f?,
        vertexConsumers: MultiBufferSource.BufferSource?
    ) {

        val speed = literal("Cycle: ").withStyle { s -> s.withColor(0x007E7E) }.append(literal("${data.cardData.speed} ticks (${data.cardData.energyRequired} LF/tick)").withStyle(ChatFormatting.WHITE))
        textRenderer.drawInBatch(speed, x.toFloat() + 3, y.toFloat() + 4 + 18 * 3 + (18 * (data.cardData.entries.size / 4)),  -1, false, matrix, vertexConsumers, Font.DisplayMode.NORMAL, 0, 15728880)

        val dataTxt = "${(data.cardData.maxCycles - data.cardData.used) * 100 / OreDataCards.MAX_SIZE}%"
        val width = textRenderer.width(dataTxt)
        textRenderer.drawInBatch(dataTxt, x.toFloat() + textRenderer.width(speed)  - 17- width / 2, y.toFloat() + 15, -1, false, matrix, vertexConsumers, Font.DisplayMode.NORMAL, 0, 15728880)
        textRenderer.drawInBatch("Types", x.toFloat() + 3, y.toFloat() + 5,  0x007E7E, false, matrix, vertexConsumers, Font.DisplayMode.NORMAL, 0, 15728880)

        val richness = literal("Richness: ").withStyle { s -> s.withColor(0x007E7E) }.append(literal("${(data.cardData.richness * 100).toInt()}%").withStyle(ChatFormatting.WHITE))
        textRenderer.drawInBatch(richness, x.toFloat() + 3, y.toFloat() + 4 + 18 * 2 + (18 * (data.cardData.entries.size / 4)),  -1, false, matrix, vertexConsumers, Font.DisplayMode.NORMAL, 0, 15728880)

        if (data.cardData.rng == -1) {
            textRenderer.drawInBatch("-RNG", x.toFloat(), y.toFloat() + 16 * 5,  -1, false, matrix, vertexConsumers, Font.DisplayMode.NORMAL, 0, 15728880)
        } else if (data.cardData.rng == 1) {
            textRenderer.drawInBatch("+RNG", x.toFloat(), y.toFloat() + 16 * 5,  -1, false, matrix, vertexConsumers, Font.DisplayMode.NORMAL, 0, 15728880)
        }
    }

    override fun renderImage(
        textRenderer: Font, x: Int, y: Int, ctx: GuiGraphics
    ) {
        val matrices = ctx.pose()

        val text = literal("Cycle: ").withStyle { s -> s.withColor(0x007E7E) }.append(literal("${data.cardData.speed} ticks (${data.cardData.energyRequired} LF/tick)").withStyle(ChatFormatting.WHITE))

        data.cardData.entries.forEachIndexed { index, entry ->
            ctx.renderItemDecorations(textRenderer, ItemStack(entry.item), x + 6 + (index % 3 * 18), y + 17 + (18 * (index / 3)))
        }

        matrices.pushPose()
        matrices.translate(0.0, 0.0,0.0)
        val width = 18 * 2
        val offset = textRenderer.width(text) - width
        drawCircle(ctx, 1,1, x + offset, y, width) { _, _ -> 0x22FFFFFF.toInt() }
        drawCircle(ctx, data.cardData.maxCycles, OreDataCards.MAX_SIZE, x + offset, y, width) { _, _ -> 0xFF0000FF.toInt() }
        drawCircle(ctx, data.cardData.used, OreDataCards.MAX_SIZE, x + offset, y, width) { _, _ -> 0xFFFF0000.toInt() }
        matrices.popPose()
    }


}