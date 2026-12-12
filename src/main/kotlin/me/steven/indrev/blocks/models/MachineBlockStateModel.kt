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
    // 26.2: emissive working overlays can't be fullbright in the chunk mesh (per-quad emissive is
    // write-only), so MachineWorkingOverlayBER draws this mesh (only the emissive working overlays,
    // all directions, unrotated — facing rotation is applied via poseStack at submit time) with
    // FULL_LIGHT while the BE's workingState is true.
    var emissiveWorkingMesh: Mesh? = null

    fun factoryOverlay() {
        overlayIds.add(blockSpriteId("block/factory_overlay"))
    }

    fun tierOverlay(tier: Tier) {
        // 1.20.1 parity: creative machines render with the MK4 model, so they share its overlay
        // (there is no creative_overlay texture; referencing it logged missing-texture warnings).
        val name = if (tier == Tier.CREATIVE) "mk4" else tier.toString().lowercase(Locale.getDefault())
        overlayIds.add(blockSpriteId("block/${name}_overlay"))
    }

    open fun bakeSprites(baker: ModelBaker) {
        val materials = baker.materials()
        baseSprite = materials.get(Material(baseSpriteId), this).sprite()
        processSprites(overlayIds, overlays, materials)
        processSprites(workingOverlayIds, workingOverlays, materials)
        if (isEmissive(baseSprite)) emissives.add(baseSprite!!)

        buildDefaultMesh()
        buildWorkingStateMesh()
        buildEmissiveWorkingMesh()
    }

    fun buildEmissiveWorkingMesh() {
        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()

        for (direction in Direction.values()) {
            workingOverlays.forEach { overlay -> if (overlay != null && emissives.contains(overlay)) emitter.draw(direction, overlay, -1) }
        }
        emissiveWorkingMesh = builder.immutableCopy()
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

    // 26.2: do NOT put crack geometry in collectParts - Fabric's LevelRendererMixin cancels it
    // and re-runs the crack pass through FabricBlockStateModel.emitQuads with
    // BlockAndTintGetter.EMPTY; see emitQuads for the BE-less fallback.
    override fun collectParts(random: RandomSource, parts: MutableList<BlockStateModelPart>) {}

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
        state.block as? MachineBlock ?: return
        // 26.2: the destroy-crack pass re-emits through emitQuads with BlockAndTintGetter.EMPTY
        // (no chunk, no block entities), so the BE lookup must not abort the emission.
        val blockEntity = level.getBlockEntity(pos) as? MachineBlockEntity<*>
        val rotY = facingRotationY(state)
        for (dir in Direction.values()) {
            emitter.draw(dir, baseSprite!!, -1, rotY)
            if (blockEntity?.workingState == true) workingOverlays.forEach { if (it != null) emitter.draw(dir, it, -1, rotY) }
            overlays.forEach { if (it != null) emitter.draw(dir, it, -1, rotY) }
        }
    }

    // 26.2: rotation is applied per-vertex in draw() instead of via pushTransform, so Indigo
    // samples light/AO AFTER rotation (a pushed transform runs before the renderer's shading
    // transform and leaves faces lit for their unrotated direction) and cullFace() can name the
    // final world direction for proper neighbor culling.
    protected fun facingRotationY(state: BlockState): Float {
        val direction = (state.block as? MachineBlock)?.getFacing(state) ?: return 0f
        return when (direction) {
            Direction.EAST -> 270f
            Direction.SOUTH -> 180f
            Direction.WEST -> 90f
            else -> 0f
        }
    }

    protected fun QuadEmitter.draw(
        side: Direction,
        sprite: TextureAtlasSprite,
        color: Int = -1,
        rotY: Float = 0f
    ) {
        square(side, 0f, 0f, 1f, 1f, 0f)
        if (rotY != 0f) {
            val q = Axis.YP.rotationDegrees(rotY)
            val tmp = Vector3f()
            for (i in 0..3) {
                copyPos(i, tmp)
                tmp.sub(0.5f, 0.5f, 0.5f).rotate(q).add(0.5f, 0.5f, 0.5f)
                pos(i, tmp)
                if (hasNormal(i)) {
                    copyNormal(i, tmp)
                    tmp.rotate(q)
                    normal(i, tmp)
                }
            }
            cullFace(rotatedDirection(side, rotY))
        }
        materialBake(Material.Baked(sprite, false), 0)
        if (color != -1) color(0, color)
        if (emissives.contains(sprite))
            emissive(true)
        val uv =
            if (sprite.contents().width() == 16 && sprite.contents().height() == 16) MachineTextureUV.FULL
            else MachineTextureUV.BY_DIRECTION[side]!!
        // 26.2: getU/getV take a normalized [0,1] fraction of the sprite, not pixel offsets, so
        // MachineTextureUV (0-16 space, Blockbench convention, v=0 at the sprite top) is divided by 16.
        // No V flip: vanilla FaceBakery packs UVPair.pack(sprite.getU(fu), sprite.getV(fv)) directly —
        // the atlas is stored top-down and GL v=0 is the first (top) row, same as Fabric's QuadSpriteBaker.
        uv(0, sprite.getU(uv.u1 / 16f), sprite.getV(uv.v1 / 16f))
        uv(1, sprite.getU(uv.u1 / 16f), sprite.getV(uv.v2 / 16f))
        uv(2, sprite.getU(uv.u2 / 16f), sprite.getV(uv.v2 / 16f))
        uv(3, sprite.getU(uv.u2 / 16f), sprite.getV(uv.v1 / 16f))
        // 26.2 FIX: materialBake()'s postMaterialBake (atlas binding) clobbers the packed quad
        // header bits, resetting the chunk layer to SOLID — transparent overlays then render as
        // opaque sheets (flat monocolored faces). Set the layer LAST, like fromBakedQuad does.
        chunkLayer(ChunkSectionLayer.CUTOUT)
        emit()
    }

    private fun rotatedDirection(side: Direction, rotY: Float): Direction {
        val v = Vector3f(side.stepX.toFloat(), side.stepY.toFloat(), side.stepZ.toFloat())
        v.rotate(Axis.YP.rotationDegrees(rotY))
        val x = Math.round(v.x)
        val y = Math.round(v.y)
        val z = Math.round(v.z)
        return when {
            y != 0 -> if (y > 0) Direction.UP else Direction.DOWN
            x != 0 -> if (x > 0) Direction.EAST else Direction.WEST
            else -> if (z > 0) Direction.SOUTH else Direction.NORTH
        }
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
