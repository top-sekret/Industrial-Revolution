package me.steven.indrev.blocks.models

import com.mojang.datafixers.util.Pair
import me.steven.indrev.utils.identifier
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.ModelState
import net.minecraft.client.resources.model.ModelBakery
import net.minecraft.client.resources.model.UnbakedModel
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.Material
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.resources.ResourceLocation
import java.util.function.Function

class PumpPipeBakedModel : UnbakedModel {

    private val spriteIdCollection = mutableListOf(
        Material(InventoryMenu.BLOCK_ATLAS, identifier("block/pump_pipe"))
    )

    private val modelIdentifier = identifier("block/pump_pipe")
    private var bakedModel: BakedModel? = null

    override fun resolveParents(modelLoader: Function<ResourceLocation, UnbakedModel>?) {
    }

    override fun bake(
        loader: ModelBaker,
        textureGetter: Function<Material, TextureAtlasSprite>,
        rotationContainer: ModelState?,
        modelId: ResourceLocation?
    ): BakedModel? {
        bakedModel = loader.getModel(modelIdentifier).bake(loader, textureGetter, rotationContainer, modelId)
        return bakedModel
    }

    override fun getDependencies(): MutableCollection<ResourceLocation> = mutableListOf()

   /* override fun getTextureDependencies(
        unbakedModelGetter: Function<Identifier, UnbakedModel>?,
        unresolvedTextureReferences: MutableSet<Pair<String, String>>?
    ): MutableCollection<SpriteIdentifier> {
        return spriteIdCollection
    }*/
}