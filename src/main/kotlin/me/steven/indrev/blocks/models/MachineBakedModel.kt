package me.steven.indrev.blocks.models

import com.mojang.datafixers.util.Pair
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.utils.blockSpriteId
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.renderer.v1.Renderer
import net.fabricmc.fabric.api.renderer.v1.RendererAccess
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode
import net.fabricmc.fabric.api.renderer.v1.mesh.Mesh
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.ModelState
import net.minecraft.client.resources.model.UnbakedModel
import net.minecraft.client.renderer.block.model.ItemOverrides
import net.minecraft.client.renderer.block.model.ItemTransforms
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.ModelResourceLocation
import net.minecraft.client.resources.model.Material
import net.minecraft.world.item.ItemStack
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.resources.ResourceLocation
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import com.mojang.math.Axis
import net.minecraft.util.RandomSource
import net.minecraft.world.level.BlockAndTintGetter
import org.joml.Vector3f
import java.util.Locale
import java.util.function.Function
import java.util.function.Supplier


open class MachineBakedModel(val id: String) : UnbakedModel, BakedModel, FabricBakedModel {

    var baseSpriteId = Material(InventoryMenu.BLOCK_ATLAS, identifier("block/${id.replace(Regex("_mk[0-4]"), "")}"))

    var overlayIds: MutableList<Material> = mutableListOf()
    var workingOverlayIds: MutableList<Material> = mutableListOf()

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

    override fun bake(
        loader: ModelBaker,
        textureGetter: Function<Material, TextureAtlasSprite>,
        rotationContainer: ModelState?,
        modelId: ResourceLocation?
    ): BakedModel {
        baseSprite = textureGetter.apply(baseSpriteId)
        overlayIds.processSprites(overlays, textureGetter)
        workingOverlayIds.processSprites(workingOverlays, textureGetter)
        if (isEmissive(baseSprite)) emissives.add(baseSprite!!)

        buildDefaultMesh()
        buildWorkingStateMesh()

        return this
    }

    open fun buildDefaultMesh() {
        val renderer: Renderer = RendererAccess.INSTANCE.renderer!!
        val builder: MeshBuilder = renderer.meshBuilder()
        val emitter = builder.emitter

        for (direction in Direction.values()) {
            emitter.draw(direction, baseSprite!!, -1)
            overlays.forEach { overlay -> emitter.draw(direction, overlay!!, -1) }
        }
        defaultMesh = builder.build()
    }

     fun buildWorkingStateMesh() {
        val renderer: Renderer = RendererAccess.INSTANCE.renderer!!
        val builder: MeshBuilder = renderer.meshBuilder()
        val emitter = builder.emitter

        for (direction in Direction.values()) {
            emitter.draw(direction, baseSprite!!, -1)
            workingOverlays.forEach { overlay -> emitter.draw(direction, overlay!!, -1) }
            overlays.forEach { overlay -> emitter.draw(direction, overlay!!, -1) }
        }
        workingStateMesh = builder.build()
    }

    private fun List<Material>.processSprites(arr: Array<TextureAtlasSprite?>, textureGetter: Function<Material, TextureAtlasSprite>) {
        forEachIndexed { index, id ->
            val sprite = textureGetter.apply(id)
            if (sprite.contents().name() != MissingTextureAtlasSprite.getLocation()) {
                arr[index] = sprite
                if (isEmissive(sprite))
                    emissives.add(sprite)
            }
        }
    }

    //don't judge me
    fun isEmissive(sprite: TextureAtlasSprite?) = sprite?.contents()?.name()?.toString()?.contains("emissive") == true

    override fun getDependencies(): MutableCollection<ResourceLocation> = mutableListOf()
    override fun resolveParents(modelLoader: Function<ResourceLocation, UnbakedModel>?) {

    }

    /*    override fun getTextureDependencies(
            unbakedModelGetter: Function<Identifier, UnbakedModel>?,
            unresolvedTextureReferences: MutableSet<Pair<String, String>>?
        ): MutableCollection<SpriteIdentifier> {
            val list = mutableListOf(baseSpriteId)
            list.addAll(overlayIds)
            list.addAll(workingOverlayIds)
            return list
        }*/

    override fun getQuads(state: BlockState?, face: Direction?, random: RandomSource?): MutableList<BakedQuad> =
        mutableListOf()

    override fun useAmbientOcclusion(): Boolean = true

    override fun isGui3d(): Boolean = false

    override fun usesBlockLight(): Boolean = true

    override fun isCustomRenderer(): Boolean = false

    override fun getParticleIcon(): TextureAtlasSprite? = baseSprite

    override fun getTransforms(): ItemTransforms = TRANSFORM

    override fun getOverrides(): ItemOverrides = ItemOverrides.EMPTY

    override fun isVanillaAdapter(): Boolean = false

    override fun emitBlockQuads(
        blockView: BlockAndTintGetter,
        state: BlockState,
        pos: BlockPos,
        randomSupplier: Supplier<RandomSource>,
        ctx: RenderContext
    ) {
        val block = state.block as? MachineBlock ?: return
        val direction = block.getFacing(state)
        val blockEntity = blockView.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return
        ctx.pushTransform(rotateQuads(direction))
        val m = if (blockEntity.workingState) workingStateMesh else defaultMesh
        ctx.meshConsumer().accept(m)
        ctx.popTransform()
    }

    override fun emitItemQuads(stack: ItemStack?, randomSupplier: Supplier<RandomSource>?, ctx: RenderContext) {
        ctx.meshConsumer().accept(defaultMesh)
    }

    protected fun QuadEmitter.draw(
        side: Direction,
        sprite: TextureAtlasSprite,
        color: Int = -1
    ) {
        square(side, 0f, 0f, 1f, 1f, 0f)
        spriteBake(0, sprite, MutableQuadView.BAKE_LOCK_UV)
        spriteColor(0, color, color, color, color)
        if (emissives.contains(sprite))
            material(MATERIAL)
        val uv =
            if (sprite.contents().width() == 16 && sprite.contents().height() == 16) MachineTextureUV.FULL
            else MachineTextureUV.BY_DIRECTION[side]!!
        sprite(0, 0, sprite.getU(uv.u1.toDouble()), sprite.getV(uv.v1.toDouble()))
        sprite(1, 0, sprite.getU(uv.u1.toDouble()), sprite.getV(uv.v2.toDouble()))
        sprite(2, 0, sprite.getU(uv.u2.toDouble()), sprite.getV(uv.v2.toDouble()))
        sprite(3, 0, sprite.getU(uv.u2.toDouble()), sprite.getV(uv.v1.toDouble()))
        emit()
    }

    /**
     * Original code belongs to Haven-King.
     * Source: https://github.com/Haven-King/Automotion
     */
    fun rotateQuads(direction: Direction): RenderContext.QuadTransform = RenderContext.QuadTransform { q ->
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

    companion object {
        val MATERIAL by lazy {
            RendererAccess.INSTANCE.renderer?.materialFinder()!!.clear()
                .spriteDepth(1)
                .blendMode(0, BlendMode.CUTOUT)
                .disableAo(0, true)
                .disableDiffuse(0, true)
                .emissive(0, true)
                ?.find()
        }
        val TRANSFORM: ItemTransforms by lazy {
            Minecraft.getInstance().modelManager.getModel(
                ModelResourceLocation(ResourceLocation("stone"), "")
            ).transforms
        }
    }
}