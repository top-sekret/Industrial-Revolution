package me.steven.indrev.blocks.models.pipes

import com.mojang.datafixers.util.Pair
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry
import net.fabricmc.fabric.api.renderer.v1.Renderer
import net.fabricmc.fabric.api.renderer.v1.RendererAccess
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial
import net.fabricmc.fabric.api.renderer.v1.mesh.Mesh
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext
import net.fabricmc.fabric.api.rendering.data.v1.RenderAttachedBlockView
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.ItemBlockRenderTypes
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.resources.model.BlockModelRotation
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.ModelState
import net.minecraft.client.resources.model.UnbakedModel
import net.minecraft.client.renderer.block.model.ItemOverrides
import net.minecraft.client.renderer.block.model.ItemTransforms
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.Material
import net.minecraft.world.item.ItemStack
import net.minecraft.resources.ResourceLocation
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.BlockAndTintGetter
import java.util.function.Function
import java.util.function.Supplier

abstract class BasePipeModel(val tier: Tier, val type: String) : BakedModel, FabricBakedModel, UnbakedModel {

    abstract val spriteIdCollection: MutableList<Material>
    private val modelIdCollection = mutableListOf(
        identifier("block/${type}_center_${tier.toString().lowercase()}"),
        identifier("block/${type}_side_${tier.toString().lowercase()}")
    )
    val modelArray = arrayOfNulls<BakedModel>(7)
    val spriteArray = arrayOfNulls<TextureAtlasSprite>(4)
    protected val meshArray = arrayOfNulls<Mesh>(7)
    lateinit var transform: ItemTransforms

    override fun bake(
        loader: ModelBaker,
        textureGetter: Function<Material, TextureAtlasSprite>,
        rotationContainer: ModelState?,
        modelId: ResourceLocation?
    ): BakedModel {
        spriteIdCollection.forEachIndexed { idx, spriteIdentifier ->
            spriteArray[idx] = textureGetter.apply(spriteIdentifier)
        }

        val center = loader.getModel(modelIdCollection[0]).bake(loader, textureGetter, rotationContainer, modelId)!!
        meshArray[0] = buildDefaultMesh(0, center)
        transform = center.transforms
        val sideModel = loader.getModel(modelIdCollection[1])
        meshArray[1] = buildDefaultMesh(1, sideModel.bake(loader, textureGetter, BlockModelRotation.X270_Y0, modelId)!!) // NORTH
        meshArray[2] = buildDefaultMesh(2, sideModel.bake(loader, textureGetter, BlockModelRotation.X270_Y90, modelId)!!) // EAST
        meshArray[3] = buildDefaultMesh(3, sideModel.bake(loader, textureGetter, BlockModelRotation.X270_Y180, modelId)!!)// SOUTH
        meshArray[4] = buildDefaultMesh(4, sideModel.bake(loader, textureGetter, BlockModelRotation.X270_Y270, modelId)!!)// WEST
        meshArray[5] = buildDefaultMesh(5, sideModel.bake(loader, textureGetter, BlockModelRotation.X180_Y0, modelId)!!) // UP
        meshArray[6] = buildDefaultMesh(6, sideModel.bake(loader, textureGetter, BlockModelRotation.X0_Y0, modelId)!!) // DOWN

        return this
    }

    open fun buildDefaultMesh(index: Int, model: BakedModel): Mesh {
        modelArray[index] = model
        val renderer: Renderer = RendererAccess.INSTANCE.renderer!!
        val builder: MeshBuilder = renderer.meshBuilder()
        val emitter = builder.emitter
        model.getQuads(null, null, null).forEach { q ->
            emitter.fromVanilla(q, null, null)
            emitter.emit()
        }
        return builder.build()
    }

    /**
     * Used for DashLoader compat
     */
    fun buildMeshes() {
        modelArray.forEachIndexed { index, model -> meshArray[index] = buildDefaultMesh(index, model!!) }
    }

    override fun getDependencies(): MutableCollection<ResourceLocation> = modelIdCollection

    /*override fun getTextureDependencies(
        unbakedModelGetter: Function<Identifier, UnbakedModel>?,
        unresolvedTextureReferences: MutableSet<Pair<String, String>>?
    ): MutableCollection<SpriteIdentifier> = spriteIdCollection*/

    override fun getQuads(state: BlockState?, face: Direction?, random: RandomSource?): MutableList<BakedQuad> = mutableListOf()

    override fun useAmbientOcclusion(): Boolean = true

    override fun isGui3d(): Boolean = false

    override fun usesBlockLight(): Boolean = true

    override fun isCustomRenderer(): Boolean = false

    override fun getParticleIcon(): TextureAtlasSprite = spriteArray[0]!!

    override fun getTransforms(): ItemTransforms = transform

    override fun getOverrides(): ItemOverrides = ItemOverrides.EMPTY

    override fun isVanillaAdapter(): Boolean = false

    override fun resolveParents(modelLoader: Function<ResourceLocation, UnbakedModel>?) {

    }

    override fun emitBlockQuads(
        world: BlockAndTintGetter,
        state: BlockState,
        pos: BlockPos,
        randSupplier: Supplier<RandomSource>,
        context: RenderContext
    ) {
        val renderData = (world as RenderAttachedBlockView).getBlockEntityRenderAttachment(pos) as? BasePipeBlockEntity.PipeRenderData ?: return
        if (renderData.cover != null) {
            val coverState = renderData.cover
            val model = Minecraft.getInstance().modelManager.blockModelShaper.getBlockModel(coverState)
            val color =
                255 shl 24 or (ColorProviderRegistry.BLOCK[coverState.block]?.getColor(coverState, world, pos, 0) ?: -1)

            val emitter = context.emitter
            val renderLayer = BlendMode.fromRenderLayer(ItemBlockRenderTypes.getChunkRenderType(coverState))
            val material = RENDER_LAYER_MATERIAL_MAP.computeIfAbsent(renderLayer) {
                RendererAccess.INSTANCE.renderer!!.materialFinder().blendMode(0, renderLayer).find()
            }
            DIRECTIONS.forEach { dir ->
                model.getQuads(coverState, dir, randSupplier.get()).forEach { quad ->
                    emitter.fromVanilla(quad, material, dir)
                    if (quad.isTinted()) {
                        emitter.spriteColor(0, color, color, color, color)
                    }
                    emitter.emit()
                }
            }
            if (coverState.canOcclude()) return
        }

        context.meshConsumer().accept(meshArray[0])
        if (renderData.connections.contains(Direction.NORTH)) context.meshConsumer().accept(meshArray[1])
        if (renderData.connections.contains(Direction.EAST)) context.meshConsumer().accept(meshArray[2])
        if (renderData.connections.contains(Direction.SOUTH)) context.meshConsumer().accept(meshArray[3])
        if (renderData.connections.contains(Direction.WEST)) context.meshConsumer().accept(meshArray[4])
        if (renderData.connections.contains(Direction.UP)) context.meshConsumer().accept(meshArray[5])
        if (renderData.connections.contains(Direction.DOWN)) context.meshConsumer().accept(meshArray[6])
    }

    override fun emitItemQuads(stack: ItemStack?, p1: Supplier<RandomSource>, context: RenderContext) {
        context.meshConsumer().accept(meshArray[0])
    }

    companion object {
        val RENDER_LAYER_MATERIAL_MAP = hashMapOf<BlendMode, RenderMaterial>()
        val DIRECTIONS = Direction.values()
    }
}