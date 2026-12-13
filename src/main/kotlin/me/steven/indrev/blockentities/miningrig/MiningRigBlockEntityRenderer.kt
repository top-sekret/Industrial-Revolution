package me.steven.indrev.blockentities.miningrig

import me.steven.indrev.utils.rotate

import me.steven.indrev.blockentities.drawEmissiveOverlay
import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import me.steven.indrev.blocks.models.MinerBlockStateModel
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.core.Direction
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.phys.Vec3

class MiningRigRenderState : BlockEntityRenderState() {
        var item: ItemStackRenderState? = null
        var direction: Direction? = null
        var gameTime: Long = 0
        var tickDelta: Float = 0f
        // 26.2: emissive screen overlay is drawn via BER fullbright (chunk-mesh emissive is write-only)
        var screenMesh: Mesh? = null
        var screenRenderType: RenderType? = null
    }

class MiningRigBlockEntityRenderer(private val context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<MiningRigBlockEntity, MiningRigRenderState> {

    override fun createRenderState(): MiningRigRenderState = MiningRigRenderState()

    override fun extractRenderState(
        entity: MiningRigBlockEntity,
        state: MiningRigRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        if (!entity.workingState) {
            state.item = null
            return
        }
        state.item = ItemStackRenderState().also {
            context.itemModelResolver.updateForTopItem(it, entity.lastMinedItem, ItemDisplayContext.GUI, entity.level, null, 0)
        }
        state.direction = entity.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING)
        state.gameTime = entity.level?.gameTime ?: 1
        state.tickDelta = tickDelta
        val model = Minecraft.getInstance().modelManager.blockStateModelSet.get(entity.blockState) as? MinerBlockStateModel
        state.screenMesh = model?.screenMeshes?.getOrNull(state.direction!!.ordinal)
        model?.screenSprite?.let { state.screenRenderType = RenderTypes.entityCutout(it.atlasLocation()) }
    }

    override fun submit(state: MiningRigRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val direction = state.direction ?: return
        // Screen glow first, with the raw block-local pose (the item display below transforms it).
        state.screenMesh?.let { mesh ->
            state.screenRenderType?.let { drawEmissiveOverlay(mesh, poseStack, collector, it) }
        }
        val item = state.item ?: return
        poseStack.pushPose()
        when (direction) {
            Direction.NORTH -> poseStack.translate(0.34, 0.6, -0.01)
            Direction.SOUTH -> poseStack.translate(0.66, 0.6, 1.01)
            Direction.WEST -> poseStack.translate(-0.01, 0.6, 0.66)
            Direction.EAST -> poseStack.translate(1.01, 0.6, 0.34)
            else -> {
                poseStack.popPose()
                return
            }
        }
        poseStack.rotate(Axis.YN, direction.toYRot())
        poseStack.scale(0.3f, 0.3f, 0.01f)
        item.submit(poseStack, collector, 15728880, OverlayTexture.NO_OVERLAY, 0)
        poseStack.popPose()
    }
}
