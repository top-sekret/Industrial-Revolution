package me.steven.indrev.blockentities.laser

import me.steven.indrev.blocks.machine.FacingMachineBlock
import me.steven.indrev.utils.identifier
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BeaconRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.resources.ResourceLocation
import net.minecraft.core.Direction
import com.mojang.math.Axis

class LaserBlockEntityRenderer : BlockEntityRenderer<LaserBlockEntity> {

    override fun render(
        entity: LaserBlockEntity?,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource?,
        light: Int,
        overlay: Int
    ) {
        entity ?: return
        if (!entity.isEmittingLaser()) return
        val direction = entity.blockState.getValue(FacingMachineBlock.FACING)
        matrices?.run {
            pushPose()
            translate(direction.step().x.toDouble(), direction.step().y.toDouble(), direction.step().z.toDouble())
            translate(0.5, 0.5, 0.5)

            val rotation = direction.let {
                when {
                    it.axis.isHorizontal -> Axis.of(it.getCounterClockWise().step()).rotationDegrees(90f)
                    it == Direction.DOWN -> Axis.of(Direction.EAST.step()).rotationDegrees(180f)
                    else -> Axis.of(it.step()).rotationDegrees(90f)
                }
            }
            mulPose(rotation)
            translate(-0.5, -0.5, -0.5)
            BeaconRenderer.renderBeaconBeam(
                matrices,
                vertexConsumers,
                TEXTURE,
                tickDelta,
                1.0f,
                entity.level!!.gameTime,
                0,
                3,
                floatArrayOf(1f, 1f, 1f),
                0.085f,
                0.1f
            )
            popPose()
        }

    }

    override fun shouldRenderOffScreen(blockEntity: LaserBlockEntity?): Boolean = true

    companion object {
        val TEXTURE: ResourceLocation = identifier("textures/entity/laser.png")
    }
}