package me.steven.indrev.utils

import com.mojang.datafixers.util.Pair
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.client.resources.model.BakedModel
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

object EmptyModel : UnbakedModel, BakedModel, FabricBakedModel {
    override fun getDependencies(): MutableCollection<ResourceLocation> = mutableListOf()
    override fun resolveParents(modelLoader: Function<ResourceLocation, UnbakedModel>?) {
    }

    override fun bake(
        loader: ModelBaker?,
        textureGetter: Function<Material, TextureAtlasSprite>?,
        rotationContainer: ModelState?,
        modelId: ResourceLocation?
    ): BakedModel = this

    override fun getQuads(state: BlockState?, face: Direction?, random: RandomSource?): MutableList<BakedQuad> = mutableListOf()

    override fun useAmbientOcclusion(): Boolean = false

    override fun isGui3d(): Boolean = false

    override fun usesBlockLight(): Boolean = false

    override fun isCustomRenderer(): Boolean = false

    override fun getParticleIcon(): TextureAtlasSprite? = null

    override fun getTransforms(): ItemTransforms = ItemTransforms.NO_TRANSFORMS

    override fun getOverrides(): ItemOverrides = ItemOverrides.EMPTY

    override fun isVanillaAdapter(): Boolean = false

    override fun emitBlockQuads(
        blockView: BlockAndTintGetter?,
        state: BlockState?,
        pos: BlockPos?,
        randomSupplier: Supplier<RandomSource>?,
        context: RenderContext?
    ) {
    }

    override fun emitItemQuads(stack: ItemStack?, randomSupplier: Supplier<RandomSource>?, context: RenderContext?) {
    }
}