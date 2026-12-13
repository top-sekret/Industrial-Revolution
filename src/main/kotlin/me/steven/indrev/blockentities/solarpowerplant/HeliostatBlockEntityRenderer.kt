package me.steven.indrev.blockentities.solarpowerplant

import me.steven.indrev.utils.rotate

import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.block.MovingBlockRenderState
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CrossCollisionBlock
import net.minecraft.world.phys.Vec3

class HeliostatRenderState : BlockEntityRenderState() {
        var glass: MovingBlockRenderState? = null
        var yaw: Float = 0f
        var pitch: Float = 0f
    }

class HeliostatBlockEntityRenderer : BlockEntityRenderer<HeliostatBlockEntity, HeliostatRenderState> {

    override fun createRenderState(): HeliostatRenderState = HeliostatRenderState()

    override fun extractRenderState(
        entity: HeliostatBlockEntity,
        state: HeliostatRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        val level = entity.level as? ClientLevel ?: run {
            state.glass = null
            return
        }
        val glassState = Blocks.GLASS_PANE.defaultBlockState().setValue(CrossCollisionBlock.WEST, true).setValue(CrossCollisionBlock.EAST, true)
        val glass = MovingBlockRenderState()
        glass.randomSeedPos = entity.blockPos
        glass.blockPos = entity.blockPos
        glass.blockState = glassState
        glass.biome = level.getBiome(entity.blockPos)
        glass.cardinalLighting = level.cardinalLighting()
        glass.lightEngine = level.lightEngine
        state.glass = glass
        state.yaw = entity.yaw
        state.pitch = entity.pitch
    }

    override fun submit(state: HeliostatRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val glass = state.glass ?: return
        poseStack.pushPose()
        poseStack.translate(0.5, 0.5, 0.5)
        poseStack.rotate(Axis.YN, state.yaw)
        poseStack.rotate(Axis.XP, state.pitch)
        poseStack.translate(-0.5, -0.5, -0.5)
        collector.submitMovingBlock(poseStack, glass, state.lightCoords)
        poseStack.popPose()
    }
}
