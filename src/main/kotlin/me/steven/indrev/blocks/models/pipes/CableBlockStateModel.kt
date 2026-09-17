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

    override fun buildDefaultMesh(index: Int, loader: ModelBaker, modelId: Identifier, rotation: BlockModelRotation): Mesh {
        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()
        if (index == 0) {
            val sprite = spriteArray[1]!!
            bakeModelQuads(loader, modelId, rotation).forEach { quad ->
                emitter.fromBakedQuad(quad)
                emitter.emit()
                emitter.fromBakedQuad(quad)
                emitter.materialBake(Material.Baked(sprite, false), 0)
                emitter.uv(0, sprite.getU(3f), sprite.getV(3f))
                emitter.uv(1, sprite.getU(3f), sprite.getV(13f))
                emitter.uv(2, sprite.getU(13f), sprite.getV(13f))
                emitter.uv(3, sprite.getU(13f), sprite.getV(3f))
                emitter.emissive(true)
                emitter.emit()
            }
        } else {
            bakeModelQuads(loader, modelId, rotation).forEach { quad ->
                emitter.fromBakedQuad(quad)
                emitter.emit()
            }
        }
        return builder.immutableCopy()
    }
}
