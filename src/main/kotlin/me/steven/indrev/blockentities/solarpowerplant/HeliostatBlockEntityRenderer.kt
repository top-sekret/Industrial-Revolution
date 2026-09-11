package me.steven.indrev.blockentities.solarpowerplant

import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CrossCollisionBlock
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.ItemBlockRenderTypes
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis

class HeliostatBlockEntityRenderer : BlockEntityRenderer<HeliostatBlockEntity> {
    override fun render(
        entity: HeliostatBlockEntity?,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource?,
        light: Int,
        overlay: Int
    ) {
        if (entity == null) return

        matrices?.run {
            pushPose()
            val state = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.WEST, true).setValue(CrossCollisionBlock.EAST, true)
            matrices.translate(0.5, 0.5, 0.5)
            matrices.mulPose(Axis.YN.rotationDegrees(entity.yaw))
            matrices.mulPose(Axis.XP.rotationDegrees(entity.pitch))
            matrices.translate(-0.5, -0.5, -0.5)
            val buffer = vertexConsumers?.getBuffer(ItemBlockRenderTypes.getChunkRenderType(state))
            Minecraft.getInstance().blockRenderer.renderBatched(state, entity.blockPos, entity.level, this, buffer, false, entity.level!!.random)
            popPose()
        }
    }
}