package me.steven.indrev.blockentities.cables

import com.mojang.blaze3d.vertex.PoseStack
import me.steven.indrev.blockentities.drawEmissiveOverlay
import me.steven.indrev.blocks.machine.pipes.BasePipeBlock
import me.steven.indrev.blocks.machine.pipes.CableBlock
import me.steven.indrev.blocks.models.pipes.CableBlockStateModel
import net.minecraft.client.Minecraft
import net.minecraft.core.Direction
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.world.phys.Vec3
import kotlin.math.ln

class PipeBERState : BlockEntityRenderState() {
    var isCable = false
    var cableModel: CableBlockStateModel? = null
    // bit (meshIndex) set for each direction whose arm is CONNECTED; meshIndex matches meshArray
    // (1=NORTH, 2=EAST, 3=SOUTH, 4=WEST, 5=UP, 6=DOWN).
    var connectedMeshMask: Int = 0
    // temporally smoothed display level (0..1) lerped toward the BE's synced energyFlow each
    // frame; 0 is the cutoff — no emissive overlay is drawn and the dark chunk-mesh base shows.
    var glowLevel: Float = 0f
}

/**
 * 26.2: chunk-mesh quads cannot be fullbright anymore (per-quad emissive data is write-only and
 * per-vertex lightmaps are dropped), so the cable's emissive center + inner wire overlays are drawn
 * here instead — the same BER custom-geometry + FULL_LIGHT mechanism the tank fluid uses. This
 * reproduces 1.20's disableDiffuse+emissive look without a lightLevel halo.
 */
class PipeBlockEntityRenderer : BlockEntityRenderer<BasePipeBlockEntity, PipeBERState> {

    override fun createRenderState(): PipeBERState = PipeBERState()

    override fun extractRenderState(
        entity: BasePipeBlockEntity,
        state: PipeBERState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        // The pipe BE types are shared with fluid/item pipes; only cables have the emissive overlays.
        state.isCable = entity.blockState.block is CableBlock
        state.cableModel = if (state.isCable)
            Minecraft.getInstance().modelManager.blockStateModelSet.get(entity.blockState) as? CableBlockStateModel
        else null
        if (state.isCable) {
            // Temporal smoothing: glide the displayed level toward the synced target so flow
            // changes (and binary-mode 0/1 jumps) fade instead of stepping.
            var shown = entity.clientGlow + (entity.energyFlow - entity.clientGlow) * GLOW_SMOOTH
            if (entity.energyFlow <= 0f && shown < CUTOFF) shown = 0f
            entity.clientGlow = shown
            state.glowLevel = shown
            var mask = 0
            for ((dir, meshIdx) in DIR_MESH) {
                if (entity.connections[dir] == BasePipeBlock.ConnectionType.CONNECTED) mask = mask or (1 shl meshIdx)
            }
            state.connectedMeshMask = mask
        }
    }

    override fun submit(state: PipeBERState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val model = state.cableModel ?: return
        // Flow cutoff: no emissive overlay while the network delivers nothing (dark chunk-mesh base).
        if (state.glowLevel <= 0f) return
        val sprite = model.spriteArray[1] ?: return
        // center + wire overlays all live in the blocks atlas, so one cutout render type covers them.
        val renderType = RenderTypes.entityCutout(sprite.atlasLocation())
        // Logarithmic curve: wide dynamic range, so both trickle and full flow read clearly.
        val brightness = MIN_BRIGHT + (1f - MIN_BRIGHT) * (ln(1f + CURVE_K * state.glowLevel) / ln(1f + CURVE_K))
        model.centerOverlayMesh?.let { drawEmissiveOverlay(it, poseStack, collector, renderType, brightness) }
        for ((_, meshIdx) in DIR_MESH) {
            if (state.connectedMeshMask and (1 shl meshIdx) != 0) {
                model.sideOverlayMeshes[meshIdx]?.let { drawEmissiveOverlay(it, poseStack, collector, renderType, brightness) }
            }
        }
    }

    companion object {
        // Floor so the smallest visible glow level still reads.
        const val MIN_BRIGHT = 0.25f
        // Log-curve steepness: curve(x) = ln(1 + K·x) / ln(1 + K); larger K boosts low flows.
        const val CURVE_K = 10f
        // Per-frame lerp rate toward the synced flow level (temporal smoothing).
        const val GLOW_SMOOTH = 0.2f
        // Displayed levels below this snap to the 0 cutoff (glow fully off).
        const val CUTOFF = 0.01f
        // direction -> meshArray index, matching BasePipeBlockStateModel.emitQuads.
        private val DIR_MESH = listOf(
            Direction.NORTH to 1, Direction.EAST to 2, Direction.SOUTH to 3,
            Direction.WEST to 4, Direction.UP to 5, Direction.DOWN to 6
        )
    }
}