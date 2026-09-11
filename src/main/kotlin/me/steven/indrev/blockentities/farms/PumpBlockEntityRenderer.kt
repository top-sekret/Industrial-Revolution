package me.steven.indrev.blockentities.farms

import me.steven.indrev.utils.identifier
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.ModelResourceLocation
import com.mojang.blaze3d.vertex.PoseStack
import kotlin.math.floor

class PumpBlockEntityRenderer : BlockEntityRenderer<PumpBlockEntity> {
    override fun render(
        entity: PumpBlockEntity,
        tickDelta: Float,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        matrices.run {

            pushPose()
            /*val inputVolume = entity.fluidComponent!![0]
            if (!inputVolume.isEmpty) {

                translate(0.5, 0.5, 0.5)
                var direction = entity.cachedState[HorizontalFacingMachineBlock.HORIZONTAL_FACING]
                if (direction.axis == Direction.Axis.X) direction = direction.opposite
                multiply(RotationAxis.POSITIVE_Y.rotationDegrees(direction.asRotation()))
                translate(-0.5, -0.5, -0.5)
                push()
                multiply(RotationAxis.NEGATIVE_X.rotationDegrees(22.5f))
                renderFluid(inputVolume, vertexConsumers)
                pop()

                push()
                multiply(RotationAxis.NEGATIVE_Z.rotationDegrees(22.5f))
                translate(0.5, 0.5, 0.5)
                multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(90f))
                translate(-0.5, -0.5, -0.5)
                matrices.translate(0.0, 0.38, 0.0765)
                renderFluid(inputVolume, vertexConsumers)
                pop()

                push()
                multiply(RotationAxis.POSITIVE_Z.rotationDegrees(22.5f))
                translate(0.5, 0.5, 0.5)
                multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(180f))
                translate(-0.5, -0.5, -0.5)
                matrices.translate(0.1284, 0.0, 0.1285)
                renderFluid(inputVolume, vertexConsumers)
                pop()
            }*/
            popPose()
            val currentY = floor(entity.pipePosition).toInt()
            for (y in 1..currentY) {
                pushPose()
                translate(0.0, -y.toDouble(), 0.0)
                renderModel(vertexConsumers, entity)
                popPose()
            }
            if (currentY.toDouble() != entity.pipePosition) {
                pushPose()
                scale(1.01f, 1f, 1.01f)
                translate(-0.005, -entity.pipePosition, -0.005)
                renderModel(vertexConsumers, entity)
                popPose()
            }
        }
    }

    private fun PoseStack.renderModel(vertexConsumers: MultiBufferSource, entity: PumpBlockEntity) {
        val model = Minecraft.getInstance().modelManager.getModel(ModelResourceLocation(identifier("pump_pipe"), ""))
        val buffer = vertexConsumers.getBuffer(RenderType.solid())
        val light = LevelRenderer.getLightColor(entity.level, entity.blockPos)
        Minecraft.getInstance().blockRenderer.modelRenderer.renderModel(
            last(), buffer, null, model, -1f, -1f, -1f, light, OverlayTexture.NO_OVERLAY
        )
    }

 //   private fun MatrixStack.renderFluid(inputVolume: IRFluidTank, vcp: VertexConsumerProvider) {

      //  inputVolume.render(FACES, vcp, this)
   // }

    override fun shouldRenderOffScreen(blockEntity: PumpBlockEntity?): Boolean = true

    companion object {
    /*    val FACES = listOf(
            FluidRenderFace.createFlatFaceZ(0.443, 0.15, 0.32, 0.556, 0.31, 0.32, 2.0, false, false),
            FluidRenderFace.createFlatFaceZ(0.443, 0.15, 0.32+ (0.55-0.443), 0.556, 0.31, 0.32+ (0.55-0.443), 2.0, true, false),
            FluidRenderFace.createFlatFaceX(0.443, 0.15, 0.323, 0.443, 0.31, 0.426, 2.0, false, false),
            FluidRenderFace.createFlatFaceX(0.443+ (0.55-0.443), 0.15, 0.323, 0.443+ (0.55-0.443), 0.31, 0.426, 2.0, true, false)
        )*/
    }
}