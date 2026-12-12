package me.steven.indrev.blockentities.storage

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.utils.identifier
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.data.AtlasIds
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.core.Direction
import net.minecraft.world.phys.Vec3
import kotlin.math.absoluteValue
import kotlin.math.floor
import kotlin.math.sin

class LazuliFluxRenderState : BlockEntityRenderState() {
        var width: Float = 0f
        var color: Int = 0
        var gameTime: Long = 0
        var tickDelta: Float = 0f
    }

class LazuliFluxContainerBlockEntityRenderer : BlockEntityRenderer<LazuliFluxContainerBlockEntity, LazuliFluxRenderState> {

    override fun createRenderState(): LazuliFluxRenderState = LazuliFluxRenderState()

    override fun extractRenderState(
        entity: LazuliFluxContainerBlockEntity,
        state: LazuliFluxRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        state.width = ((entity.energy.toFloat() / entity.energyCapacity.toFloat()) * 0.5f) + 0.25f
        state.color = when (entity.tier) {
            Tier.MK1 -> 0xFFBB19
            Tier.MK2 -> 0x5D3DFF
            Tier.MK3 -> 0xFD47FF
            else -> 0xFF4070
        }
        state.gameTime = entity.level?.gameTime ?: 0
        state.tickDelta = tickDelta
    }

    override fun submit(state: LazuliFluxRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        // 26.2: AtlasManager is keyed by atlas definition id, not texture location
        val sprite = Minecraft.getInstance().atlasManager.getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(identifier("block/lazuli_flux_container_lf_level"))
        val renderType = RenderTypes.entityTranslucent(sprite.atlasLocation())
        val offset = 0.001

        fun drawOverlay() {
            drawOverlay(poseStack, collector, state, sprite, renderType)
        }

        poseStack.pushPose()
        poseStack.translate(0.0, 0.0, -offset)
        drawOverlay()
        poseStack.translate(0.0, 0.0, offset)

        poseStack.translate(0.5, 0.5, 0.5)
        poseStack.mulPose(Axis.YP.rotationDegrees(90f))
        poseStack.translate(-0.5, -0.5, -0.5)
        poseStack.translate(0.0, 0.0, -offset)
        drawOverlay()
        poseStack.translate(0.0, 0.0, offset)

        poseStack.translate(0.5, 0.5, 0.5)
        poseStack.mulPose(Axis.YP.rotationDegrees(90f))
        poseStack.translate(-0.5, -0.5, -0.5)
        poseStack.translate(0.0, 0.0, -offset)
        drawOverlay()
        poseStack.translate(0.0, 0.0, offset)

        poseStack.translate(0.5, 0.5, 0.5)
        poseStack.mulPose(Axis.YP.rotationDegrees(90f))
        poseStack.translate(-0.5, -0.5, -0.5)
        poseStack.translate(0.0, 0.0, -offset)
        drawOverlay()
        poseStack.popPose()
    }

    private fun drawOverlay(poseStack: PoseStack, collector: SubmitNodeCollector, state: LazuliFluxRenderState, sprite: net.minecraft.client.renderer.texture.TextureAtlasSprite, renderType: net.minecraft.client.renderer.rendertype.RenderType) {
        val width = state.width
        val maxX = floor(width * 16) / 16f

        val a = ((state.color shr 24) and 0xFF) / 255f
        val r = ((state.color shr 16) and 0xFF) / 255f
        val g = ((state.color shr 8) and 0xFF) / 255f
        val b = (state.color and 0xFF) / 255f

        // 26.2: getU/getV take normalized [0,1] fractions; these were 0-16 pixel offsets.
        val maxU = sprite.getU(4f / 16f)
        val minU = sprite.getU(floor(width * 16).toFloat() / 16f)
        val v0 = sprite.getV(0f)
        val v1 = sprite.getV(16f / 16f)

        collector.submitCustomGeometry(poseStack, renderType, { pose, buffer ->
            fun vertex(x: Float, y: Float, u: Float, v: Float, alpha: Float = a) {
                // 26.2: the entity vertex format requires a normal; omitting it throws "Missing elements in vertex".
                buffer.addVertex(pose, x, y, 0.0f).setColor(r, g, b, alpha).setUv(u, v).setLight(EMISSIVE_LIGHT).setOverlay(OverlayTexture.NO_OVERLAY).setNormal(0f, 0f, 1f)
            }

            // main level quad (x from 0.25 to maxX, full height)
            vertex(0.25f, 0f, minU, v1)
            vertex(maxX, 0f, maxU, v1)
            vertex(maxX, 1f, maxU, v0)
            vertex(0.25f, 1f, minU, v0)

            if (width < 0.75 && width > 0.25) {
                val xx = (floor(width * 16) + 1) / 16f
                val opacity = sin((state.gameTime + state.tickDelta) / 8).absoluteValue
                vertex(xx, 0f, minU, v1, opacity)
                vertex(0.25f, 0f, maxU, v1, opacity)
                vertex(0.25f, 1f, maxU, v0, opacity)
                vertex(xx, 1f, minU, v0, opacity)
            }
        })
    }

    companion object {
        private const val EMISSIVE_LIGHT = 15728880
    }
}
