package me.steven.indrev.blockentities

import me.steven.indrev.utils.rotate

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.blocks.models.MachineBlockStateModel
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.core.Direction
import net.minecraft.world.phys.Vec3

class MachineWorkingOverlayState : BlockEntityRenderState() {
    var working = false
    var mesh: Mesh? = null
    var sprite: TextureAtlasSprite? = null
    // facing rotation around the block center, same mapping as MachineBlockStateModel.facingRotationY
    var rotY = 0f
}

/**
 * 26.2: machines whose working-overlay texture is emissive (electric furnace, solid infuser) draw
 * it in the chunk mesh via emitQuads, which can no longer be fullbright (per-quad emissive is
 * write-only). This BER draws the model's emissiveWorkingMesh with FULL_LIGHT while the BE's
 * workingState is true — the same mechanism the cable glow and tank fluid use. The mesh is baked
 * unrotated; the facing rotation is applied here via poseStack around the block center.
 */
class MachineWorkingOverlayBER : BlockEntityRenderer<MachineBlockEntity<*>, MachineWorkingOverlayState> {

    override fun createRenderState(): MachineWorkingOverlayState = MachineWorkingOverlayState()

    override fun extractRenderState(
        entity: MachineBlockEntity<*>,
        state: MachineWorkingOverlayState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        state.working = entity.workingState
        if (!state.working) return
        val model = Minecraft.getInstance().modelManager.blockStateModelSet.get(entity.blockState) as? MachineBlockStateModel ?: return
        state.mesh = model.emissiveWorkingMesh
        state.sprite = model.workingOverlays.firstOrNull { it != null && model.emissives.contains(it) }
        state.rotY = when ((entity.blockState.block as? MachineBlock)?.getFacing(entity.blockState)) {
            Direction.EAST -> 270f
            Direction.SOUTH -> 180f
            Direction.WEST -> 90f
            else -> 0f
        }
    }

    override fun submit(state: MachineWorkingOverlayState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val mesh = state.mesh ?: return
        val sprite = state.sprite ?: return
        if (!state.working) return
        val renderType: RenderType = RenderTypes.entityCutout(sprite.atlasLocation())
        if (state.rotY != 0f) {
            poseStack.pushPose()
            poseStack.translate(0.5f, 0.5f, 0.5f)
            poseStack.rotate(Axis.YP, state.rotY)
            poseStack.translate(-0.5f, -0.5f, -0.5f)
            drawEmissiveOverlay(mesh, poseStack, collector, renderType)
            poseStack.popPose()
        } else {
            drawEmissiveOverlay(mesh, poseStack, collector, renderType)
        }
    }
}