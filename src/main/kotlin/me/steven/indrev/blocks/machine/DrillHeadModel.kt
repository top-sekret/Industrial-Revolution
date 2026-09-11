package me.steven.indrev.blocks.machine

import com.mojang.datafixers.util.Pair
import me.steven.indrev.utils.identifier
import net.minecraft.client.resources.model.*
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.Material
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.resources.ResourceLocation
import java.util.function.Function

class DrillHeadModel(val variant: String) : UnbakedModel {

    private val spriteIdCollection = mutableListOf(
        Material(InventoryMenu.BLOCK_ATLAS, identifier("item/${variant}_drill_head"))
    )

    private val modelIdentifier = identifier("block/${variant}_drill_head")
    private var bakedModel: BakedModel? = null

    override fun bake(
        baker: ModelBaker,
        textureGetter: Function<Material, TextureAtlasSprite>?,
        rotationContainer: ModelState?,
        modelId: ResourceLocation?
    ): BakedModel? {
        bakedModel = baker.getModel(modelIdentifier).bake(baker, textureGetter, rotationContainer, modelId)
        return bakedModel
    }

    override fun resolveParents(modelLoader: Function<ResourceLocation, UnbakedModel>?) {

    }

    override fun getDependencies(): MutableCollection<ResourceLocation> = mutableListOf()
    /*override fun getTextureDependencies(
        unbakedModelGetter: Function<Identifier, UnbakedModel>?,
        unresolvedTextureReferences: MutableSet<Pair<String, String>>?
    ): MutableCollection<SpriteIdentifier> {
        return spriteIdCollection
    }*/
}