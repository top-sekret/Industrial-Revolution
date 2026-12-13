package me.steven.indrev.blockentities.laser

import me.steven.indrev.utils.rotate

import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.phys.Vec3

class CapsuleRenderState : BlockEntityRenderState() {
        var item: ItemStackRenderState? = null
        var gameTime: Long = 0
        var tickDelta: Float = 0f
        var activeLasers: Int = 0
    }

class CapsuleBlockEntityRenderer(private val context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<CapsuleBlockEntity, CapsuleRenderState> {

    override fun createRenderState(): CapsuleRenderState = CapsuleRenderState()

    override fun extractRenderState(
        entity: CapsuleBlockEntity,
        state: CapsuleRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        val itemStack = entity.inventory[0]
        if (itemStack.isEmpty) {
            state.item = null
            return
        }
        state.item = ItemStackRenderState().also {
            context.itemModelResolver.updateForTopItem(it, itemStack, ItemDisplayContext.GROUND, entity.level, null, 0)
        }
        state.gameTime = entity.level?.gameTime ?: 1
        state.tickDelta = tickDelta
        state.activeLasers = entity.getActiveLasersCount()
    }

    override fun submit(state: CapsuleRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val item = state.item ?: return
        poseStack.pushPose()
        poseStack.translate(0.5, 0.35, 0.5)
        poseStack.scale(1.2f, 1.2f, 1.2f)
        poseStack.rotate(Axis.YP, (state.gameTime + state.tickDelta) * 16 * state.activeLasers)
        item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, -1)
        poseStack.popPose()
    }
}
