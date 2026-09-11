package me.steven.indrev.blockentities.farms

import me.steven.indrev.blocks.misc.BiomassComposterBlock
import me.steven.indrev.utils.bucket
import me.steven.indrev.utils.identifier
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.ModelResourceLocation
import com.mojang.blaze3d.vertex.PoseStack

class BiomassComposterBlockEntityRenderer : BlockEntityRenderer<BiomassComposterBlockEntity> {
    override fun render(
        entity: BiomassComposterBlockEntity,
        tickDelta: Float,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        if (entity.blockState.getValue(BiomassComposterBlock.CLOSED)) return
        matrices.run {

            if (entity.biomassLevel > 0) {
                pushPose()
                translate(0.0, ((((entity.biomassLevel - 1) * 2)) / 16.0), 0.0)

                val model = Minecraft.getInstance().modelManager.getModel(ModelResourceLocation(identifier("composting"), ""))
                Minecraft.getInstance().blockRenderer.modelRenderer.renderModel(
                    matrices.last(),
                    vertexConsumers.getBuffer(RenderType.translucent()),
                    null,
                    model,
                    -1f,
                    -1f,
                    -1f,
                    LevelRenderer.getLightColor(entity.level, entity.blockPos.above()),
                    OverlayTexture.NO_OVERLAY
                )
                popPose()
            }
            pushPose()
            val vol = entity.fluidInv.amount / bucket.toDouble()
            translate(0.0, vol, 0.0)
            //entity.fluidInv.render(FACE, vertexConsumers, matrices)
            popPose()
        }
    }

    companion object {
        //private val FACE = listOf(FluidRenderFace.createFlatFaceY(0.125, 0.0, 0.125, 0.875, 0.0, 0.875, 1.0, true, false))
    }
}