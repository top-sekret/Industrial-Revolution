package me.steven.indrev.blockentities.farms

import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.world.phys.Vec3

class ChopperBlockEntityRenderer : AOEMachineBlockEntityRenderer() {
    override fun extractRenderState(
        blockEntity: AOEMachineBlockEntity<*>,
        state: AOEMachineRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(blockEntity, state, tickDelta, cameraPosition, breakProgress)
        if (blockEntity.renderWorkingArea) {
            val pos = blockEntity.blockPos
            val area = blockEntity.getWorkingArea().move(-pos.x.toDouble(), -pos.y.toDouble(), -pos.z.toDouble()).inflate(4.0, 0.0, 4.0)
            state.boxes = state.boxes + BoxLine(area, 0xFFFF3333.toInt())
        }
    }
}
