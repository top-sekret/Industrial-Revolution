package me.steven.indrev.blockentities.generators

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import me.steven.indrev.utils.IRFluidTank
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.core.Direction
import com.mojang.math.Axis

class HeatGeneratorBlockEntityRenderer : BlockEntityRenderer<HeatGeneratorBlockEntity> {
    override fun render(
        entity: HeatGeneratorBlockEntity?,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        val volume = entity?.fluidComponent?.get(0) ?: return
        if (!volume.isEmpty) {
            matrices?.run {
                pushPose()
                val direction = entity.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING)
                    .let { if (it.axis == Direction.Axis.X) it.opposite else it }
                translate(0.5, 0.5, 0.5)
                mulPose(Axis.YP.rotationDegrees(direction.toYRot()))
                translate(-0.5, -0.5, -0.5)
                matrices.renderFluid(volume, vertexConsumers)
                popPose()
            }
        }
    }

    private fun PoseStack.renderFluid(inputVolume: IRFluidTank, vcp: MultiBufferSource) {
        /*val yMax = (((inputVolume.amount / (4f*81000)) * 10.0) / 16.0).coerceAtLeast(0.1)
        val face =
            listOf(
                FluidRenderFace.createFlatFaceZ(0.01, 0.1, 0.99, 0.99, yMax, 0.99, 2.0, true, false),
                FluidRenderFace.createFlatFaceY(0.01, yMax, 0.8, 0.99, yMax, 0.99, 2.0, true, false),
                FluidRenderFace.createFlatFaceX(0.01, 0.1, 0.8, 0.01, yMax, 0.99, 2.0, false, false),
                FluidRenderFace.createFlatFaceX(0.99, 0.1, 0.8, 0.99, yMax, 0.99, 2.0, true, false)
            )
        inputVolume.render(face, vcp, this)*/
    }

}