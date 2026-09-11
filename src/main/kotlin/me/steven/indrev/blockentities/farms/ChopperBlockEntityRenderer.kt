package me.steven.indrev.blockentities.farms

import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import com.mojang.blaze3d.vertex.PoseStack

class ChopperBlockEntityRenderer : AOEMachineBlockEntityRenderer() {
    override fun render(
        blockEntity: AOEMachineBlockEntity<*>,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        super.render(blockEntity, tickDelta, matrices, vertexConsumers, light, overlay)
        if (blockEntity.renderWorkingArea) {
            val pos = blockEntity.blockPos
            val area = blockEntity.getWorkingArea().move(-pos.x.toDouble(), -pos.y.toDouble(), -pos.z.toDouble()).inflate(4.0, 0.0, 4.0)
            val vc = vertexConsumers.getBuffer(RenderType.lines())
            LevelRenderer.renderLineBox(matrices, vc, area, 1f, 0.2f, 0.2f, 1f)
        }

    }
}