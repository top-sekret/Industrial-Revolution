package me.steven.indrev.blocks.models.pipes

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.blocks.machine.pipes.BasePipeBlock
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.renderer.v1.Renderer
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel
import net.minecraft.client.Minecraft
import net.minecraft.client.color.block.BlockColors
import net.minecraft.client.renderer.block.BlockAndTintGetter
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation
import net.minecraft.client.renderer.block.dispatch.BlockStateModel
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.renderer.chunk.ChunkSectionLayer
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.ModelDebugName
import net.minecraft.client.resources.model.ResolvedModel
import net.minecraft.client.resources.model.UnbakedModel
import net.minecraft.client.resources.model.cuboid.CuboidModel
import net.minecraft.client.resources.model.sprite.Material
import net.minecraft.data.AtlasIds
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.resources.Identifier
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import com.mojang.math.Quadrant
import java.util.Locale
import java.util.function.Predicate

abstract class BasePipeBlockStateModel(val tier: Tier, val type: String) : BlockStateModel, FabricBlockStateModel, ModelDebugName {

    abstract val spriteIdCollection: MutableList<Identifier>
    private val modelIdCollection = mutableListOf(
        identifier("block/${type}_center_${tier.toString().lowercase()}"),
        identifier("block/${type}_side_${tier.toString().lowercase()}")
    )
    val meshArray = arrayOfNulls<Mesh>(7)
    val spriteArray = arrayOfNulls<TextureAtlasSprite>(4)

    override fun debugName(): String = "indrev:${type}_${tier.toString().lowercase()}"

    open fun bake(loader: ModelBaker) {
        val materials = loader.materials()
        spriteIdCollection.forEachIndexed { idx, spriteIdentifier ->
            spriteArray[idx] = materials.get(Material(spriteIdentifier), this).sprite()
        }

        meshArray[0] = buildDefaultMesh(0, loader, modelIdCollection[0], rotationOf(Quadrant.R0, Quadrant.R0))
        meshArray[1] = buildDefaultMesh(1, loader, modelIdCollection[1], rotationOf(Quadrant.R270, Quadrant.R0)) // NORTH
        meshArray[2] = buildDefaultMesh(2, loader, modelIdCollection[1], rotationOf(Quadrant.R270, Quadrant.R90)) // EAST
        meshArray[3] = buildDefaultMesh(3, loader, modelIdCollection[1], rotationOf(Quadrant.R270, Quadrant.R180)) // SOUTH
        meshArray[4] = buildDefaultMesh(4, loader, modelIdCollection[1], rotationOf(Quadrant.R270, Quadrant.R270)) // WEST
        meshArray[5] = buildDefaultMesh(5, loader, modelIdCollection[1], rotationOf(Quadrant.R180, Quadrant.R0)) // UP
        meshArray[6] = buildDefaultMesh(6, loader, modelIdCollection[1], rotationOf(Quadrant.R0, Quadrant.R0)) // DOWN
    }

    protected fun rotationOf(x: Quadrant, y: Quadrant): BlockModelRotation =
        BlockModelRotation.get(Quadrant.fromXYZAngles(x, y, Quadrant.R0))

    open fun buildDefaultMesh(index: Int, loader: ModelBaker, modelId: Identifier, rotation: BlockModelRotation): Mesh {
        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()
        bakeModelQuads(loader, modelId, rotation).forEach { quad ->
            emitter.fromBakedQuad(quad)
            emitter.emit()
        }
        return builder.immutableCopy()
    }

    protected fun bakeModelQuads(loader: ModelBaker, modelId: Identifier, rotation: BlockModelRotation): List<net.minecraft.client.resources.model.geometry.BakedQuad> {
        // 26.2: the baker only resolves models reachable from blockstate/item JSON, so these
        // code-only sub-models are never discovered — load them straight from their JSON files
        val cuboid = loadSubModel(modelId) ?: return emptyList()
        val resolved = DirectResolvedModel(cuboid)
        val geometry = cuboid.geometry() ?: return emptyList()
        val quadCollection = geometry.bake(resolved.getTopTextureSlots(), loader, rotation, this)
        return quadCollection.getAll()
    }

    private fun loadSubModel(modelId: Identifier): CuboidModel? {
        return try {
            Minecraft.getInstance().getResourceManager()
                .getResource(Identifier.fromNamespaceAndPath(modelId.namespace, "models/${modelId.path}.json"))
                .orElseThrow()
                .openAsReader().use { CuboidModel.fromStream(it) }
        } catch (e: Exception) {
            LOGGER.warn("Failed to load pipe sub-model {}", modelId, e)
            null
        }
    }

    // 26.2: minimal ResolvedModel for a standalone cuboid (these sub-models have no parent chain)
    private class DirectResolvedModel(private val model: UnbakedModel) : ResolvedModel {
        override fun wrapped(): UnbakedModel = model
        override fun parent(): ResolvedModel? = null
        override fun debugName(): String = "indrev-pipe-submodel"
    }

    override fun collectParts(random: RandomSource, parts: MutableList<BlockStateModelPart>) {
        // dynamic model - geometry is emitted in emitQuads
    }

    // 26.2: AtlasManager is keyed by atlas definition id, not texture location
    override fun particleMaterial(): Material.Baked = Material.Baked(spriteArray[0] ?: Minecraft.getInstance().atlasManager.getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite(), false)

    override fun materialFlags(): Int = 0

    override fun emitQuads(
        emitter: QuadEmitter,
        level: BlockAndTintGetter,
        pos: BlockPos,
        state: BlockState,
        random: RandomSource,
        cull: Predicate<Direction?>
    ) {
        // 26.2: the destroy-crack pass re-emits with BlockAndTintGetter.EMPTY (no BE), so a
        // missing BE must fall back to the bare core mesh instead of aborting.
        val blockEntity = level.getBlockEntity(pos) as? BasePipeBlockEntity
        if (blockEntity?.coverState != null) {
            val coverState = blockEntity!!.coverState!!
            val model = Minecraft.getInstance().modelManager.blockStateModelSet.get(coverState)
            val color = 255 shl 24 or (Minecraft.getInstance().blockColors.getTintSource(coverState, 0)?.colorInWorld(coverState, level, pos) ?: -1)

            val parts = mutableListOf<BlockStateModelPart>()
            model.collectParts(random, parts)
            parts.forEach { part ->
                DIRECTIONS.forEach { dir ->
                    part.getQuads(dir).forEach { quad ->
                        emitter.fromBakedQuad(quad)
                        if (quad.materialInfo().isTinted()) {
                            emitter.color(0, color)
                        }
                        emitter.emit()
                    }
                }
            }
            if (coverState.canOcclude()) return
        }

        meshArray[0]?.outputTo(emitter)
        if (blockEntity == null) return
        // 26.2: only CONNECTED draws an arm (1.20 filtered via getRenderData); containsKey would
        // also match WRENCHED entries and disagree with the selection shape.
        if (blockEntity.connections[Direction.NORTH] == BasePipeBlock.ConnectionType.CONNECTED) meshArray[1]?.outputTo(emitter)
        if (blockEntity.connections[Direction.EAST] == BasePipeBlock.ConnectionType.CONNECTED) meshArray[2]?.outputTo(emitter)
        if (blockEntity.connections[Direction.SOUTH] == BasePipeBlock.ConnectionType.CONNECTED) meshArray[3]?.outputTo(emitter)
        if (blockEntity.connections[Direction.WEST] == BasePipeBlock.ConnectionType.CONNECTED) meshArray[4]?.outputTo(emitter)
        if (blockEntity.connections[Direction.UP] == BasePipeBlock.ConnectionType.CONNECTED) meshArray[5]?.outputTo(emitter)
        if (blockEntity.connections[Direction.DOWN] == BasePipeBlock.ConnectionType.CONNECTED) meshArray[6]?.outputTo(emitter)
    }

    companion object {
        private val LOGGER = org.slf4j.LoggerFactory.getLogger(BasePipeBlockStateModel::class.java)
        val DIRECTIONS = Direction.values()
    }
}
