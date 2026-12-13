package me.steven.indrev.blockentities.miningrig

import me.steven.indrev.utils.rotate

import me.steven.indrev.blocks.machine.DrillBlock
import me.steven.indrev.registry.IRExtraModels
import me.steven.indrev.registry.IRItemRegistry
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.block.dispatch.BlockStateModel
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.util.RandomSource
import net.minecraft.world.phys.Vec3

class DrillRenderState : BlockEntityRenderState() {
        var model: BlockStateModel? = null
        var working: Boolean = false
        var position: Double = 0.0
        var gameTime: Long = 0
        var tickDelta: Float = 0f
    }

class DrillBlockEntityRenderer : BlockEntityRenderer<DrillBlockEntity, DrillRenderState> {

    override fun createRenderState(): DrillRenderState = DrillRenderState()

    override fun extractRenderState(
        entity: DrillBlockEntity,
        state: DrillRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        state.model = when (entity.inventory[0].item) {
            IRItemRegistry.STONE_DRILL_HEAD -> Minecraft.getInstance().modelManager.getModel(IRExtraModels.STONE_DRILL_HEAD)
            IRItemRegistry.IRON_DRILL_HEAD -> Minecraft.getInstance().modelManager.getModel(IRExtraModels.IRON_DRILL_HEAD)
            IRItemRegistry.DIAMOND_DRILL_HEAD -> Minecraft.getInstance().modelManager.getModel(IRExtraModels.DIAMOND_DRILL_HEAD)
            IRItemRegistry.NETHERITE_DRILL_HEAD -> Minecraft.getInstance().modelManager.getModel(IRExtraModels.NETHERITE_DRILL_HEAD)
            else -> null
        }
        state.working = entity.position <= 0.0 && entity.blockState.getValue(DrillBlock.WORKING)
        state.position = entity.position
        state.gameTime = entity.level?.gameTime ?: 0
        state.tickDelta = tickDelta
    }

    override fun submit(state: DrillRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val model = state.model ?: return
        poseStack.pushPose()
        poseStack.translate(0.5, 0.0, 0.5)
        if (state.working) {
            poseStack.rotate(Axis.YP, (state.gameTime + state.tickDelta) * 12)
        }
        poseStack.translate(-0.5, state.position, -0.5)
        val parts = mutableListOf<BlockStateModelPart>()
        model.collectParts(RandomSource.create(), parts)
        collector.submitBlockModel(poseStack, Sheets.cutoutBlockItemSheet(), parts, intArrayOf(), state.lightCoords, OverlayTexture.NO_OVERLAY, 0)
        poseStack.popPose()
    }

    override fun shouldRenderOffScreen(): Boolean = true
}
