package me.steven.indrev.blocks.models.pipes

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.utils.blockSpriteId
import net.fabricmc.fabric.api.client.renderer.v1.Renderer
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.sprite.Material
import me.steven.indrev.utils.identifier
import net.minecraft.resources.Identifier
import java.util.Locale

class CableBlockStateModel(tier: Tier) : BasePipeBlockStateModel(tier, "cable") {
    override val spriteIdCollection = mutableListOf(
        blockSpriteId("block/cable_center"),
        blockSpriteId("block/cable_center_emissive_${tier.toString().lowercase()}"),
        blockSpriteId("block/cable_wrap"),
        blockSpriteId("block/cable_wire_emissive_${tier.toString().lowercase()}")
    )

    // 26.2: the emissive overlays are NOT part of the chunk mesh — per-quad emissive/lightmap
    // data is write-only in chunk rendering (and the jmx emissive material in the model JSON is
    // ignored by the vanilla baker). PipeBlockEntityRenderer draws them with FULL_LIGHT (the same
    // BER custom-geometry mechanism the tank fluid uses), reproducing 1.20's
    // disableDiffuse+emissive look without a lightLevel halo.
    var centerOverlayMesh: Mesh? = null
    // side/arm wire overlays, indexed like meshArray (1=NORTH..6=DOWN); empty when no wire quads.
    val sideOverlayMeshes = arrayOfNulls<Mesh>(7)

    override fun buildDefaultMesh(index: Int, loader: ModelBaker, modelId: Identifier, rotation: BlockModelRotation): Mesh {
        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()
        if (index == 0) {
            val sprite = spriteArray[1]!!
            val overlayBuilder = Renderer.get().mutableMesh()
            val overlayEmitter = overlayBuilder.emitter()
            bakeModelQuads(loader, modelId, rotation).forEach { quad ->
                // base layer stays in the chunk mesh (normal lighting, like 1.20's first emit)
                emitter.fromBakedQuad(quad)
                emitter.emit()
                // emissive overlay goes to the BER
                overlayEmitter.fromBakedQuad(quad)
                overlayEmitter.materialBake(Material.Baked(sprite, false), 0)
                // 26.2: getU/getV take normalized [0,1] fractions of the sprite; no V flip —
                // vanilla FaceBakery packs getU/getV directly (atlas is top-down, GL v=0 = top row).
                overlayEmitter.uv(0, sprite.getU(3f / 16f), sprite.getV(3f / 16f))
                overlayEmitter.uv(1, sprite.getU(3f / 16f), sprite.getV(13f / 16f))
                overlayEmitter.uv(2, sprite.getU(13f / 16f), sprite.getV(13f / 16f))
                overlayEmitter.uv(3, sprite.getU(13f / 16f), sprite.getV(3f / 16f))
                overlayEmitter.emit()
            }
            centerOverlayMesh = overlayBuilder.immutableCopy()
        } else {
            // Side model = outer wrap (normal) + inner wire. The wire stays in the chunk mesh as
            // the dark base (idle cables still show it) AND is copied to the BER overlay, which the
            // renderer draws fullbright only while the energy network is active. (1.20's jmx
            // emissive material is ignored by the 26.2 baker.) Split by the baked sprite name.
            val wireName = spriteArray[3]?.contents()?.name()
            val overlayBuilder = Renderer.get().mutableMesh()
            val overlayEmitter = overlayBuilder.emitter()
            bakeModelQuads(loader, modelId, rotation).forEach { quad ->
                emitter.fromBakedQuad(quad)
                emitter.emit()
                if (wireName != null && quad.materialInfo().sprite().contents().name() == wireName) {
                    overlayEmitter.fromBakedQuad(quad)
                    overlayEmitter.emit()
                }
            }
            sideOverlayMeshes[index] = overlayBuilder.immutableCopy()
        }
        return builder.immutableCopy()
    }
}
