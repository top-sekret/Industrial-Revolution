package me.steven.indrev.blockentities.storage

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.utils.identifier
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.core.Direction
import com.mojang.math.Axis
import kotlin.math.absoluteValue
import kotlin.math.floor
import kotlin.math.sin

class LazuliFluxContainerBlockEntityRenderer : BlockEntityRenderer<LazuliFluxContainerBlockEntity> {
    override fun render(
        entity: LazuliFluxContainerBlockEntity?,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource?,
        light: Int,
        overlay: Int
    ) {
        entity ?: return
        val width = ((entity.energy.toFloat() / entity.energyCapacity.toFloat()) * 0.5f) + 0.25f
        val sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(identifier("block/lazuli_flux_container_lf_level"))
        val color: Long = (255 shl 24 or when (entity.tier) {
            Tier.MK1 -> 0xffbb19
            Tier.MK2 -> 0x5d3dff
            Tier.MK3 -> 0xfd47ff
            else -> 0xff4070
        }).toLong()
        val maxX = floor((width * 16)) / 16f
        val time = entity.level!!.gameTime
        matrices?.run {
            val offset = 0.001
            pushPose()
            translate(-0.0, 0.0, -offset)
            drawOverlay(this, 0.25f, 0f, maxX, 1f, color, sprite, vertexConsumers, Direction.NORTH, width, tickDelta, time)
            translate(0.0, 0.0, offset)

            translate(0.5, 0.5, 0.5)
            mulPose(Axis.YP.rotationDegrees(90f))
            translate(-0.5, -0.5, -0.5)
            translate(0.0, 0.0, -offset)
            drawOverlay(this, 0.25f, 0f, maxX, 1f, color, sprite, vertexConsumers, Direction.EAST, width, tickDelta, time)
            translate(0.0, 0.0, offset)

            translate(0.5, 0.5, 0.5)
            mulPose(Axis.YP.rotationDegrees(90f))
            translate(-0.5, -0.5, -0.5)
            translate(-0.0, 0.0, -offset)
            drawOverlay(this, 0.25f, 0f, maxX, 1f, color, sprite, vertexConsumers, Direction.SOUTH, width, tickDelta, time)
            translate(0.0, 0.0, offset)

            translate(0.5, 0.5, 0.5)
            mulPose(Axis.YP.rotationDegrees(90f))
            translate(-0.5, -0.5, -0.5)
            translate(0.0, 0.0, -offset)
            drawOverlay(this, 0.25f, 0f, maxX, 1f, color, sprite, vertexConsumers, Direction.WEST, width, tickDelta, time)
            translate(0.0, 0.0, offset)
            popPose()
        }
    }

    private fun drawOverlay(matrices: PoseStack, x1: Float, y1: Float, x2: Float, y2: Float, color: Long, sprite: TextureAtlasSprite, vertexConsumers: MultiBufferSource?, direction: Direction, width: Float, tickDelta: Float, time: Long) {
        val matrix = matrices.last().pose()
        
        var xx1 = x1
        var xx2 = x2
        var yy1 = x1
        var yy2 = x2

        if (x1 < x2) {
            xx1 = x2
            xx2 = x1
        }

        if (y1 < y2) {
            yy1 = y2
            yy2 = y1
        }

        val a = (color shr 24 and 255) / 255.0f
        val r = (color shr 16 and 255) / 255.0f
        val g = (color shr 8 and 255) / 255.0f
        val b = (color and 255) / 255.0f

        val vec = direction.step()
        var maxU = sprite.getU(4.0)
        var minU = sprite.getU(floor(width.toDouble() * 16))

        val normal = matrices.last().normal()
        vertexConsumers?.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS))?.run {

            fun vertex(x: Float, y: Float, u: Float, v: Float, alpha: Float = a) {
                this@run.vertex(matrix, x, y, 0.0f).color(r, g, b, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(EMISSIVE_LIGHT).normal(normal, vec.x, vec.y, vec.z).endVertex()
            }

            vertex(xx1, yy1, minU, sprite.v0)
            vertex(xx1, yy2, minU, sprite.v1)
            vertex(xx2, yy2, maxU, sprite.v1)
            vertex(xx1, yy1, minU, sprite.v0)
            vertex(xx1, yy1, minU, sprite.v0)
            vertex(xx2, yy2, maxU, sprite.v1)
            vertex(xx2, yy1, maxU, sprite.v0)
            vertex(xx1, yy1, minU, sprite.v0)

            if (width < 0.75 && width > 0.25) {
                xx2 = xx1
                xx1 = (floor(width * 16) + 1) / 16f
                val opacity = sin((time + tickDelta) / 8).absoluteValue
                maxU = minU
                minU = sprite.getU(floor(width.toDouble() * 16) + 1)
                vertex(xx1, yy1, minU, sprite.v0, opacity)
                vertex(xx1, yy2, minU, sprite.v1, opacity)
                vertex(xx2, yy2, maxU, sprite.v1, opacity)
                vertex(xx1, yy1, minU, sprite.v0, opacity)
                vertex(xx1, yy1, minU, sprite.v0, opacity)
                vertex(xx2, yy2, maxU, sprite.v1, opacity)
                vertex(xx2, yy1, maxU, sprite.v0, opacity)
                vertex(xx1, yy1, minU, sprite.v0, opacity)
            }
        }
    }

    companion object {
        private const val EMISSIVE_LIGHT = 15728880
    }
}