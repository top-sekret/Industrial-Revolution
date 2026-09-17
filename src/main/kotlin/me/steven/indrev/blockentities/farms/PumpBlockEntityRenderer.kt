package me.steven.indrev.blockentities.farms

import me.steven.indrev.registry.IRExtraModels
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.block.dispatch.BlockStateModel
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.util.RandomSource
import net.minecraft.world.phys.Vec3
import kotlin.math.floor

class PumpRenderState : BlockEntityRenderState() {
        var model: BlockStateModel? = null
        var pipePosition: Double = 0.0
    }

class PumpBlockEntityRenderer : BlockEntityRenderer<PumpBlockEntity, PumpRenderState> {

    override fun createRenderState(): PumpRenderState = PumpRenderState()

    override fun extractRenderState(
        entity: PumpBlockEntity,
        state: PumpRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        state.model = Minecraft.getInstance().modelManager.getModel(IRExtraModels.PUMP_PIPE)
        state.pipePosition = entity.pipePosition
    }

    override fun submit(state: PumpRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val model = state.model ?: return
        val parts = mutableListOf<BlockStateModelPart>()
        model.collectParts(RandomSource.create(), parts)

        fun renderModel() {
            collector.submitBlockModel(poseStack, Sheets.cutoutBlockItemSheet(), parts, intArrayOf(), state.lightCoords, OverlayTexture.NO_OVERLAY, -1)
        }

        val currentY = floor(state.pipePosition).toInt()
        for (y in 1..currentY) {
            poseStack.pushPose()
            poseStack.translate(0.0, -y.toDouble(), 0.0)
            renderModel()
            poseStack.popPose()
        }
        if (currentY.toDouble() != state.pipePosition) {
            poseStack.pushPose()
            poseStack.scale(1.01f, 1f, 1.01f)
            poseStack.translate(-0.005, -state.pipePosition, -0.005)
            renderModel()
            poseStack.popPose()
        }
    }

    override fun shouldRenderOffScreen(): Boolean = true
}
