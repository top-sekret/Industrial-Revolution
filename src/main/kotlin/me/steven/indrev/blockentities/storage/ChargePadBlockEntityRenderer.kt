package me.steven.indrev.blockentities.storage

import me.steven.indrev.utils.rotate

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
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
import net.minecraft.core.Direction
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.phys.Vec3
import kotlin.math.abs
import kotlin.math.sin

class ChargePadRenderState : BlockEntityRenderState() {
        var item: ItemStackRenderState? = null
        var x: Float = 0f
        var z: Float = 0f
        var gameTime: Long = 0
        var tickDelta: Float = 0f
    }

class ChargePadBlockEntityRenderer(private val context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<ChargePadBlockEntity, ChargePadRenderState> {

    override fun createRenderState(): ChargePadRenderState = ChargePadRenderState()

    override fun extractRenderState(
        entity: ChargePadBlockEntity,
        state: ChargePadRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        val stack = entity.inventoryComponent?.inventory?.getItem(0)
        if (stack == null || stack.isEmpty) {
            state.item = null
            return
        }
        val facing = entity.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING).getClockWise()
        var x = abs(facing.stepX.toFloat()) * 0.5f
        var z = abs(facing.stepZ.toFloat()) * 0.5f
        if (facing.stepX == -1) {
            z = x
        } else if (facing.stepZ == 1) {
            x = z
        }
        when (facing.axis) {
            Direction.Axis.X -> z += 0.2f
            Direction.Axis.Z -> x += 0.2f
            else -> {
                state.item = null
                return
            }
        }
        state.item = ItemStackRenderState().also {
            context.itemModelResolver.updateForTopItem(it, stack, ItemDisplayContext.GROUND, entity.level, null, 0)
        }
        state.x = x
        state.z = z
        state.gameTime = entity.level?.gameTime ?: 1
        state.tickDelta = tickDelta
    }

    override fun submit(state: ChargePadRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val item = state.item ?: return
        poseStack.pushPose()
        val offset = sin((state.gameTime + state.tickDelta) / 16.0) / 32.0
        poseStack.translate(state.x.toDouble(), 1.1 + offset, state.z.toDouble())
        poseStack.rotate(Axis.YP, (state.gameTime + state.tickDelta) * 4)
        poseStack.scale(0.5f, 0.5f, 0.5f)
        item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, -1)
        poseStack.popPose()
    }
}
