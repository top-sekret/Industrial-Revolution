package me.steven.indrev.blockentities.farms

import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3

data class BoxLine(val box: AABB, val color: Int)

class AOEMachineRenderState : BlockEntityRenderState() {
        var boxes: List<BoxLine> = emptyList()
    }

open class AOEMachineBlockEntityRenderer : BlockEntityRenderer<AOEMachineBlockEntity<*>, AOEMachineRenderState> {

    
    override fun createRenderState(): AOEMachineRenderState = AOEMachineRenderState()

    override fun extractRenderState(
        blockEntity: AOEMachineBlockEntity<*>,
        state: AOEMachineRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(blockEntity, state, tickDelta, cameraPosition, breakProgress)
        if (!blockEntity.renderWorkingArea) {
            state.boxes = emptyList()
            return
        }
        val pos = blockEntity.blockPos
        val area = blockEntity.getWorkingArea().move(-pos.x.toDouble(), -pos.y.toDouble(), -pos.z.toDouble())
        state.boxes = listOf(BoxLine(area, 0xFFFF00FF.toInt()))
    }

    override fun submit(state: AOEMachineRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        for (boxLine in state.boxes) {
            drawLineBox(poseStack, collector, boxLine.box, boxLine.color)
        }
    }

    override fun shouldRenderOffScreen(): Boolean = true

    companion object {
        fun drawLineBox(poseStack: PoseStack, collector: SubmitNodeCollector, box: AABB, color: Int) {
            val r = ((color shr 16) and 0xFF) / 255f
            val g = ((color shr 8) and 0xFF) / 255f
            val b = (color and 0xFF) / 255f
            val a = ((color shr 24) and 0xFF) / 255f
            collector.submitCustomGeometry(poseStack, RenderTypes.lines(), { pose, buffer ->
                fun line(x1: Double, y1: Double, z1: Double, x2: Double, y2: Double, z2: Double) {
                    // 26.2: the lines vertex format requires a normal and a line width in addition to position+color.
                    buffer.addVertex(pose, x1.toFloat(), y1.toFloat(), z1.toFloat()).setColor(r, g, b, a).setNormal(0f, 1f, 0f).setLineWidth(1f)
                    buffer.addVertex(pose, x2.toFloat(), y2.toFloat(), z2.toFloat()).setColor(r, g, b, a).setNormal(0f, 1f, 0f).setLineWidth(1f)
                }

                val x1 = box.minX
                val y1 = box.minY
                val z1 = box.minZ
                val x2 = box.maxX
                val y2 = box.maxY
                val z2 = box.maxZ
                line(x1, y1, z1, x2, y1, z1)
                line(x2, y1, z1, x2, y1, z2)
                line(x2, y1, z2, x1, y1, z2)
                line(x1, y1, z2, x1, y1, z1)
                line(x1, y2, z1, x2, y2, z1)
                line(x2, y2, z1, x2, y2, z2)
                line(x2, y2, z2, x1, y2, z2)
                line(x1, y2, z2, x1, y2, z1)
                line(x1, y1, z1, x1, y2, z1)
                line(x2, y1, z1, x2, y2, z1)
                line(x2, y1, z2, x2, y2, z2)
                line(x1, y1, z2, x1, y2, z2)
            })
        }
    }
}
