package me.steven.indrev.blocks.models

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.utils.blockSpriteId
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.renderer.v1.Renderer
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel
import net.minecraft.client.renderer.block.BlockAndTintGetter
import net.minecraft.client.renderer.block.dispatch.BlockStateModel
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.renderer.chunk.ChunkSectionLayer
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.data.AtlasIds
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.ModelDebugName
import net.minecraft.client.resources.model.sprite.Material
import net.minecraft.client.Minecraft
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.resources.Identifier
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import com.mojang.math.Axis
import net.minecraft.util.RandomSource
import org.joml.Vector3f
import java.util.Locale
import java.util.function.Predicate

open class MachineBlockStateModel(val id: String) : BlockStateModel, FabricBlockStateModel, ModelDebugName {

    override fun debugName(): String = "indrev:$id"

    var baseSpriteId = identifier("block/${id.replace(Regex("_mk[0-4]"), "")}")

    var overlayIds: MutableList<Identifier> = mutableListOf()
    var workingOverlayIds: MutableList<Identifier> = mutableListOf()

    var baseSprite: TextureAtlasSprite? = null
    val overlays: Array<TextureAtlasSprite?> by lazy { arrayOfNulls(overlayIds.size) }
    val workingOverlays: Array<TextureAtlasSprite?> by lazy { arrayOfNulls(workingOverlayIds.size) }

    val emissives = hashSetOf<TextureAtlasSprite>()

    var defaultMesh: Mesh? = null
    var workingStateMesh: Mesh? = null

    fun factoryOverlay() {
        overlayIds.add(blockSpriteId("block/factory_overlay"))
    }

    fun tierOverlay(tier: Tier) {
        overlayIds.add(blockSpriteId("block/${tier.toString().lowercase(Locale.getDefault())}_overlay"))
    }

    open fun bakeSprites(baker: ModelBaker) {
        val materials = baker.materials()
        baseSprite = materials.get(Material(baseSpriteId), this).sprite()
        processSprites(overlayIds, overlays, materials)
        processSprites(workingOverlayIds, workingOverlays, materials)
        if (isEmissive(baseSprite)) emissives.add(baseSprite!!)

        buildDefaultMesh()
        buildWorkingStateMesh()
    }

    private fun processSprites(ids: List<Identifier>, arr: Array<TextureAtlasSprite?>, materials: net.minecraft.client.resources.model.sprite.MaterialBaker) {
        ids.forEachIndexed { index, id ->
            val sprite = materials.get(Material(id), this).sprite()
            if (sprite.contents().name() != MissingTextureAtlasSprite.getLocation()) {
                arr[index] = sprite
                if (isEmissive(sprite))
                    emissives.add(sprite)
            }
        }
    }

    open fun buildDefaultMesh() {
        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()

        for (direction in Direction.values()) {
            emitter.draw(direction, baseSprite!!, -1)
            overlays.forEach { overlay -> if (overlay != null) emitter.draw(direction, overlay, -1) }
        }
        defaultMesh = builder.immutableCopy()
    }

    open fun buildWorkingStateMesh() {
        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()

        for (direction in Direction.values()) {
            emitter.draw(direction, baseSprite!!, -1)
            workingOverlays.forEach { overlay -> if (overlay != null) emitter.draw(direction, overlay, -1) }
            overlays.forEach { overlay -> if (overlay != null) emitter.draw(direction, overlay, -1) }
        }
        workingStateMesh = builder.immutableCopy()
    }

    //don't judge me
    fun isEmissive(sprite: TextureAtlasSprite?) = sprite?.contents()?.name()?.toString()?.contains("emissive") == true

    override fun collectParts(random: RandomSource, parts: MutableList<BlockStateModelPart>) {
        // dynamic model - geometry is emitted in emitQuads
    }

    // 26.2: AtlasManager is keyed by atlas definition id, not texture location
    override fun particleMaterial(): Material.Baked = Material.Baked(baseSprite ?: Minecraft.getInstance().atlasManager.getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite(), false)

    override fun materialFlags(): Int = 0

    override fun emitQuads(
        emitter: QuadEmitter,
        level: BlockAndTintGetter,
        pos: BlockPos,
        state: BlockState,
        random: RandomSource,
        cull: Predicate<Direction?>
    ) {
        val block = state.block as? MachineBlock ?: return
        val direction = block.getFacing(state)
        val blockEntity = level.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return
        emitter.pushTransform(rotateQuads(direction))
        val m = if (blockEntity.workingState) workingStateMesh else defaultMesh
        m?.outputTo(emitter)
        emitter.popTransform()
    }

    protected fun QuadEmitter.draw(
        side: Direction,
        sprite: TextureAtlasSprite,
        color: Int = -1
    ) {
        chunkLayer(ChunkSectionLayer.CUTOUT)
        square(side, 0f, 0f, 1f, 1f, 0f)
        materialBake(Material.Baked(sprite, false), 0)
        if (color != -1) color(0, color)
        if (emissives.contains(sprite))
            emissive(true)
        val uv =
            if (sprite.contents().width() == 16 && sprite.contents().height() == 16) MachineTextureUV.FULL
            else MachineTextureUV.BY_DIRECTION[side]!!
        uv(0, sprite.getU(uv.u1), sprite.getV(uv.v1))
        uv(1, sprite.getU(uv.u1), sprite.getV(uv.v2))
        uv(2, sprite.getU(uv.u2), sprite.getV(uv.v2))
        uv(3, sprite.getU(uv.u2), sprite.getV(uv.v1))
        emit()
    }

    /**
     * Original code belongs to Haven-King.
     * Source: https://github.com/Haven-King/Automotion
     */
    fun rotateQuads(direction: Direction): QuadTransform = QuadTransform { q ->
        val rotate = Axis.YP.rotationDegrees(
            when (direction) {
                Direction.NORTH -> 0f
                Direction.EAST -> 270f
                Direction.SOUTH -> 180f
                Direction.WEST -> 90f
                else -> 0f
            }
        )

        val tmp = Vector3f()
        for (i in 0..3) {
            q.copyPos(i, tmp)
            tmp.add(-0.5f, -0.5f, -0.5f)
            tmp.rotate(rotate)
            tmp.add(0.5f, 0.5f, 0.5f)
            q.pos(i, tmp)

            if (q.hasNormal(i)) {
                q.copyNormal(i, tmp)
                tmp.rotate(rotate)
                q.normal(i, tmp)
            }
        }
        q.cullFace(null)
        q.nominalFace(direction)
        true
    }

    enum class MachineTextureUV(val direction: Direction?, val u1: Float, val v1: Float, val u2: Float, val v2: Float) {
        FRONT(Direction.NORTH, 16f / 48f * 16f, 16f / 48f * 16f, 32f / 48f * 16f, 32f / 48f * 16f),
        LEFT(Direction.EAST, 0.0f, 16f / 48f * 16f, 16f / 48f * 16f, 32f / 48f * 16f),
        BACK(Direction.SOUTH, 32f / 48f * 16f, 32f / 48f * 16f, 16.0f, 16f),
        RIGHT(Direction.WEST, 32f / 48f * 16f, 16f / 48f * 16f, 16.0f, 32f / 48f * 16f),
        TOP(Direction.UP, 16f / 48f * 16f, 0.0f, 32f / 48f * 16f, 16f / 48f * 16f),
        BOTTOM(Direction.DOWN, 16f / 48f * 16f, 32f / 48f * 16f, 32f / 48f * 16f, 16.0f),
        FULL(null, 0f, 0f, 16f, 16f);

        companion object {
            val BY_DIRECTION = values().associateBy { it.direction }
        }
    }
}
