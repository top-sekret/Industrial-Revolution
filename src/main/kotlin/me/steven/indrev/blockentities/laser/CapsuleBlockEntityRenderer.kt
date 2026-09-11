package me.steven.indrev.blockentities.laser

import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.block.model.ItemTransforms
import net.minecraft.world.item.ItemDisplayContext
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis

class CapsuleBlockEntityRenderer : BlockEntityRenderer<CapsuleBlockEntity> {

    override fun render(
        entity: CapsuleBlockEntity?,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource?,
        light: Int,
        overlay: Int
    ) {
        entity ?: return
        val itemStack = entity.inventory[0]
        if (itemStack.isEmpty) return
        val lightCoord = LevelRenderer.getLightColor(entity.level, entity.blockPos)
        matrices?.run {
            pushPose()
            val time = entity.level?.gameTime ?: 1
            translate(0.5, 0.35, 0.5)
            scale(1.2f, 1.2f, 1.2f)
            mulPose(Axis.YP.rotationDegrees((time + tickDelta) * 16 * entity.getActiveLasersCount()))
            Minecraft.getInstance().itemRenderer.renderStatic(itemStack, ItemDisplayContext.GROUND, lightCoord, overlay, matrices, vertexConsumers, entity.level, 0)
            popPose()
        }
    }
}