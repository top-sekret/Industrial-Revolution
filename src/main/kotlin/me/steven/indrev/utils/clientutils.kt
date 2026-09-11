package me.steven.indrev.utils

import com.mojang.blaze3d.systems.RenderSystem
import io.github.cottonmc.cotton.gui.client.BackgroundPainter
import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.config.GeneratorConfig
import me.steven.indrev.config.HeatMachineConfig
import me.steven.indrev.config.LFCConfig
import net.fabricmc.api.EnvType
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.KeyMapping
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.GameRenderer
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.item.ItemStack
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.ChatFormatting
import net.minecraft.resources.ResourceLocation
import kotlin.math.atan2

val isClient = FabricLoader.getInstance().environmentType == EnvType.CLIENT

val UPGRADE_SLOT_PANEL_PAINTER: BackgroundPainter = BackgroundPainter.createLightDarkVariants(
    BackgroundPainter.createNinePatch(ResourceLocation("libgui", "textures/widget/panel_light.png")).setPadding(4),
    BackgroundPainter.createNinePatch(ResourceLocation("libgui", "textures/widget/panel_dark.png")).setPadding(4)
)

fun draw2Colors(matrices: PoseStack, x1: Int, y1: Int, x2: Int, y2: Int, color1: Long, color2: Long) {
    val matrix = matrices.last().pose()

    var j: Int
    var xx1 = x1.toFloat()
    var xx2 = x2.toFloat()
    var yy1 = x1.toFloat()
    var yy2 = x2.toFloat()

    if (x1 < x2) {
        j = x1
        xx1 = x2.toFloat()
        xx2 = j.toFloat()
    }

    if (y1 < y2) {
        j = y1
        yy1 = y2.toFloat()
        yy2 = j.toFloat()
    }

    val f1 = (color1 shr 24 and 255) / 255.0f
    val g1 = (color1 shr 16 and 255) / 255.0f
    val h1 = (color1 shr 8 and 255) / 255.0f
    val k1 = (color1 and 255) / 255.0f

    val f2 = (color2 shr 24 and 255) / 255.0f
    val g2 = (color2 shr 16 and 255) / 255.0f
    val h2 = (color2 shr 8 and 255) / 255.0f
    val k2 = (color2 and 255) / 255.0f

    RenderSystem.setShader { GameRenderer.getPositionColorShader() }
    RenderSystem.enableBlend()
    //RenderSystem.disableTexture()
    RenderSystem.defaultBlendFunc()
    Tesselator.getInstance().builder.run {
        begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR)
        vertex(matrix, xx1, yy1, 0.0f).color(g1, h1, k1, f1).endVertex()
        vertex(matrix, xx1, yy2, 0.0f).color(g1, h1, k1, f1).endVertex()
        vertex(matrix, xx2, yy2, 0.0f).color(g1, h1, k1, f1).endVertex()
        vertex(matrix, xx1, yy1, 0.0f).color(g1, h1, k1, f1).endVertex()
        end()
      //  BufferRenderer.draw(this)
        begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR)
        vertex(matrix, xx1, yy1, 0.0f).color(g2, h2, k2, f2).endVertex()
        vertex(matrix, xx2, yy2, 0.0f).color(g2, h2, k2, f2).endVertex()
        vertex(matrix, xx2, yy1, 0.0f).color(g2, h2, k2, f2).endVertex()
        vertex(matrix, xx1, yy1, 0.0f).color(g2, h2, k2, f2).endVertex()
        end()
      //  BufferRenderer.draw(this)
    }
  //  RenderSystem.enableTexture()
    RenderSystem.disableBlend()
}

fun drawCircle(context: GuiGraphics, value: Int, max: Int, x: Int, y: Int, width: Int, colorProvider: (Int, Int) -> Int) {
    val maxRadius = width / 2 - 1
    val minRadius = maxRadius - 3

    val maxAngle = value * 360 / max.toDouble()

    for (xOffset in -maxRadius until maxRadius) {
        for (yOffset in -maxRadius until maxRadius) {
            val squaredDist = xOffset * xOffset + yOffset * yOffset
            val angle = Math.toDegrees(atan2(-xOffset.toDouble(), yOffset.toDouble())) + 180

            if (squaredDist >= minRadius * minRadius && squaredDist < maxRadius * maxRadius && angle < maxAngle) {
                val color = colorProvider(x + xOffset, y + yOffset)
                ScreenDrawing.coloredRect(context, x + xOffset + width / 2, y + yOffset + width / 2, 1, 1, color)
            }

        }
    }
}

fun buildEnergyTooltip(stack: ItemStack?, tooltip: MutableList<Component>?) {
    val handler = energyOf(stack) ?: return
    if (handler.amount > 0) {
        val percentage = handler.amount * 100 / handler.capacity
        tooltip?.add(literal("${getEnergyString(handler.amount)} LF (${percentage.toInt()}%)").withStyle(ChatFormatting.GRAY))
    }
}

fun buildMachineTooltip(config: Any, tooltip: MutableList<Component>?) {
    if (Screen.hasShiftDown()) {
        when (config) {
            is HeatMachineConfig -> {
                tooltip?.add(configText("maxInput", "lftick", config.maxInput))
                tooltip?.add(configText("maxEnergyStored", "lf", getEnergyString(config.maxEnergyStored)))
                tooltip?.add(configText("energyCost", "lftick", config.energyCost))
                val speed = config.processSpeed * 100
                if (speed >= 1000)
                    tooltip?.add(configText("processSpeed", "seconds", config.processSpeed / 20))
                else
                    tooltip?.add(configText("processSpeed", "${speed.toInt()}%"))
                tooltip?.add(configText("temperatureBoost", "${config.processTemperatureBoost * config.processSpeed * 100}%"))
            }
            is BasicMachineConfig -> {
                tooltip?.add(configText("maxInput", "lftick", config.maxInput))
                tooltip?.add(configText("maxEnergyStored", "lf", getEnergyString(config.maxEnergyStored)))
                tooltip?.add(configText("energyCost", "lftick", config.energyCost))
                val speed = config.processSpeed * 100
                if (speed >= 1000)
                    tooltip?.add(configText("processSpeed", "seconds", config.processSpeed / 20))
                else
                    tooltip?.add(configText("processSpeed", "${speed.toInt()}%"))
            }
            is GeneratorConfig -> {
                tooltip?.add(configText("maxOutput", "lftick", config.maxOutput))
                tooltip?.add(configText("maxEnergyStored", "lf", getEnergyString(config.maxEnergyStored)))
                tooltip?.add(configText("ratio", "lftick", config.ratio))
                if (config.temperatureBoost > 0)
                    tooltip?.add(configText("temperatureBoost", "lftick", config.temperatureBoost * config.ratio))
            }
            is LFCConfig -> {
                tooltip?.add(configText("maxInput", "lftick", config.maxInput))
                tooltip?.add(configText("maxOutput", "lftick", config.maxOutput))
                tooltip?.add(configText("maxEnergyStored", "lf", getEnergyString(config.maxEnergyStored)))
            }
        }
    } else {
        tooltip?.add(
            translatable("gui.indrev.tooltip.press_shift", literal("").append(KeyMapping.createNameSupplier("key.keyboard.left.shift").get()).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY)
        )
    }
}

private fun configText(key: String, value: String): Component {
    return translatable("gui.indrev.tooltip.$key").withStyle(ChatFormatting.AQUA)
        .append(literal(value).withStyle(ChatFormatting.GRAY))
}

private fun configText(key: String, unit: String, value: Any): Component {
    return translatable("gui.indrev.tooltip.$key").withStyle(ChatFormatting.AQUA)
        .append(translatable("gui.indrev.tooltip.$unit", value).withStyle(ChatFormatting.GRAY))
}

fun getEnergyString(energy: Long): String =
    when {
        energy >= 1000000000000 -> "${"%.1f".format(energy / 1000000000000f)}T"
        energy >= 1000000000 -> "${"%.1f".format(energy / 1000000000f)}B"
        energy >= 1000000 -> "${"%.1f".format(energy / 1000000f)}M"
        energy >= 1000 -> "${"%.1f".format(energy / 1000f)}k"
        else -> "%.1f".format(energy.toFloat())
    }