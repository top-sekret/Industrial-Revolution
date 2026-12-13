package me.steven.indrev.blockentities.laser

import me.steven.indrev.blocks.machine.FacingMachineBlock
import me.steven.indrev.utils.identifier
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BeaconRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.core.Direction
import net.minecraft.resources.Identifier
import net.minecraft.world.phys.Vec3

class LaserRenderState : BlockEntityRenderState() {
        var emitting: Boolean = false
        var direction: Direction? = null
        var gameTime: Long = 0
        var tickDelta: Float = 0f
    }

class LaserBlockEntityRenderer : BlockEntityRenderer<LaserBlockEntity, LaserRenderState> {

    override fun createRenderState(): LaserRenderState = LaserRenderState()

    override fun extractRenderState(
        entity: LaserBlockEntity,
        state: LaserRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        if (!entity.isEmittingLaser()) {
            state.emitting = false
            return
        }
        state.emitting = true
        state.direction = entity.blockState.getValue(FacingMachineBlock.FACING)
        state.gameTime = entity.level?.gameTime ?: 0
        state.tickDelta = tickDelta
    }

    override fun submit(state: LaserRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        if (!state.emitting) return
        val direction = state.direction ?: return
        poseStack.pushPose()
        poseStack.translate(direction.step().x.toDouble(), direction.step().y.toDouble(), direction.step().z.toDouble())
        poseStack.translate(0.5, 0.5, 0.5)

        val rotation = when {
            direction.axis.isHorizontal -> Axis.of(direction.counterClockWise.step()).rotationDegrees(90f)
            direction == Direction.DOWN -> Axis.of(Direction.EAST.step()).rotationDegrees(180f)
            else -> Axis.of(direction.step()).rotationDegrees(90f)
        }
        poseStack.mulPose(rotation.get(org.joml.Matrix4f()))
        poseStack.translate(-0.5, -0.5, -0.5)
        BeaconRenderer.submitBeaconBeam(
            poseStack,
            collector,
            TEXTURE,
            1.0f,
            (state.gameTime % 40 + state.tickDelta).toFloat(),
            0,
            3,
            -1,
            0.085f,
            0.1f
        )
        poseStack.popPose()
    }

    override fun shouldRenderOffScreen(): Boolean = true

    companion object {
        val TEXTURE: Identifier = identifier("textures/entity/laser.png")
    }
}
