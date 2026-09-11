package me.steven.indrev.blocks.models

import com.mojang.datafixers.util.Pair
import me.steven.indrev.blockentities.miningrig.MiningRigBlockEntity
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.utils.blockSpriteId
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.ModelState
import net.minecraft.client.resources.model.ModelBakery
import net.minecraft.client.resources.model.UnbakedModel
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.Material
import net.minecraft.resources.ResourceLocation
import net.minecraft.core.BlockPos
import net.minecraft.util.RandomSource
import net.minecraft.world.level.BlockAndTintGetter
import java.util.function.Function
import java.util.function.Supplier

class MinerBakedModel(id: String) : MachineBakedModel(id) {

    private val screenSpriteId = blockSpriteId("block/mining_rig_screen_emissive")
    var screenSprite: TextureAtlasSprite? = null

    override fun bake(
        loader: ModelBaker,
        textureGetter: Function<Material, TextureAtlasSprite>,
        rotationContainer: ModelState?,
        modelId: ResourceLocation?
    ): BakedModel {
        screenSprite = textureGetter.apply(screenSpriteId)
        emissives.add(screenSprite!!)
        return super.bake(loader, textureGetter, rotationContainer, modelId)
    }

   /* override fun getTextureDependencies(
        unbakedModelGetter: Function<Identifier, UnbakedModel>?,
        unresolvedTextureReferences: MutableSet<Pair<String, String>>?
    ): MutableCollection<SpriteIdentifier> {
        val deps = super.getTextureDependencies(unbakedModelGetter, unresolvedTextureReferences)
        deps.add(screenSpriteId)
        return deps
    }*/

    override fun emitBlockQuads(
        blockView: BlockAndTintGetter,
        state: BlockState,
        pos: BlockPos,
        randomSupplier: Supplier<RandomSource>,
        ctx: RenderContext
    ) {
        super.emitBlockQuads(blockView, state, pos, randomSupplier, ctx)
        val block = state.block as? MachineBlock ?: return
        val direction = block.getFacing(state)
        val blockEntity = blockView.getBlockEntity(pos) as? MiningRigBlockEntity ?: return

        if (blockEntity.workingState)
            ctx.emitter.draw(direction, screenSprite!!)
    }
}