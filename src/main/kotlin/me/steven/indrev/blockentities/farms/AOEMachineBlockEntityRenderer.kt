package me.steven.indrev.blockentities.farms

import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import com.mojang.blaze3d.vertex.PoseStack

open class AOEMachineBlockEntityRenderer : BlockEntityRenderer<AOEMachineBlockEntity<*>> {
    override fun render(
        blockEntity: AOEMachineBlockEntity<*>,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        if (blockEntity.renderWorkingArea) {
            val pos = blockEntity.blockPos
            val area = blockEntity.getWorkingArea().move(-pos.x.toDouble(), -pos.y.toDouble(), -pos.z.toDouble())
            val vc = vertexConsumers.getBuffer(RenderType.lines())
            LevelRenderer.renderLineBox(matrices, vc, area,  1f, 0f, 1f, 1f)
        }
    }

    override fun shouldRenderOffScreen(blockEntity: AOEMachineBlockEntity<*>?): Boolean = true

}