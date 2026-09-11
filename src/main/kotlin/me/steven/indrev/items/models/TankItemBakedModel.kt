package me.steven.indrev.items.models

import com.mojang.datafixers.util.Pair
import me.steven.indrev.utils.IRFluidAmount
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.ModelState
import net.minecraft.client.resources.model.UnbakedModel
import net.minecraft.client.renderer.block.model.ItemOverrides
import net.minecraft.client.renderer.block.model.ItemTransforms
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.ModelResourceLocation
import net.minecraft.client.resources.model.Material
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceLocation
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.BlockAndTintGetter
import java.util.function.Function
import java.util.function.Supplier

class TankItemBakedModel : UnbakedModel, BakedModel, FabricBakedModel {

    private val modelIdentifier = ModelResourceLocation(
        identifier("tank"),
        "down=false,up=false"
    )

    private val transform: ItemTransforms by lazy {
        Minecraft.getInstance().modelManager.getModel(
            ModelResourceLocation(ResourceLocation("stone"), "")
        ).transforms
    }

    override fun isVanillaAdapter(): Boolean = false

    override fun emitItemQuads(stack: ItemStack, randSupplier: Supplier<RandomSource>, context: RenderContext) {
        val tankModel = Minecraft.getInstance().modelManager.getModel(
            modelIdentifier
        )
        context.fallbackConsumer().accept(tankModel)

        val stackTag = stack.orCreateTag

        val volume = readNbt(stackTag) ?: return

        val player = Minecraft.getInstance().player
        val world = player?.level()
        val pos = player?.blockPosition()

        val fluid = volume.resource.fluid ?: Fluids.EMPTY
        val fluidRenderHandler = FluidRenderHandlerRegistry.INSTANCE.get(fluid) ?: return
        val fluidColor = fluidRenderHandler.getFluidColor(world, pos, fluid.defaultFluidState())
        val fluidSprite = fluidRenderHandler.getFluidSprites(world, pos, fluid.defaultFluidState())[0]
        val color = 255 shl 24 or fluidColor
        context.pushTransform { quad ->
            quad.spriteColor(0, color, color, color, color)
            true
        }

        val emitter = context.emitter

        val p = (volume.amount()/81000f / 8f).coerceAtMost(0.9f)
        emitter.draw(Direction.UP, fluidSprite, 0.09375f, 0.09f, 0.9f, 0.90625f, (0.9f - p) + 0.09575f)
        emitter.draw(Direction.NORTH, fluidSprite, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.draw(Direction.SOUTH, fluidSprite, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.draw(Direction.EAST, fluidSprite, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.draw(Direction.WEST, fluidSprite, 0.09375f, 0.06f, 0.9f, p, 0.09575f)

        context.popTransform()
    }

    private fun QuadEmitter.draw(
        side: Direction,
        sprite: TextureAtlasSprite,
        left: Float,
        bottom: Float,
        right: Float,
        top: Float,
        depth: Float
    ) {
        square(side, left, bottom, right, top, depth)
        spriteBake(0, sprite, MutableQuadView.BAKE_LOCK_UV)
        spriteColor(0, -1, -1, -1, -1)
        emit()
    }

    override fun emitBlockQuads(
        p0: BlockAndTintGetter?,
        p1: BlockState?,
        p2: BlockPos?,
        p3: Supplier<RandomSource>?,
        p4: RenderContext?
    ) {
    }

    override fun getOverrides(): ItemOverrides = ItemOverrides.EMPTY

    override fun getQuads(state: BlockState?, face: Direction?, random: RandomSource?): MutableList<BakedQuad> = mutableListOf()

    override fun getParticleIcon() = null

    override fun isGui3d(): Boolean = false

    override fun getTransforms(): ItemTransforms = transform

    override fun useAmbientOcclusion(): Boolean = true

    override fun usesBlockLight(): Boolean = false

    override fun isCustomRenderer(): Boolean = false

    private fun readNbt(tag: CompoundTag?): IRFluidAmount? {
        val tanksTag = tag?.getCompound("tanks")

        tanksTag?.allKeys?.forEach { key ->
            val index = key.toInt()
            val tankTag = tanksTag.getCompound(key).getCompound("fluids")
            return IRFluidAmount(FluidVariant.fromNbt(tankTag.getCompound("variant")), tankTag.getLong("amt"))
        }
        return null
    }

    override fun getDependencies(): MutableCollection<ResourceLocation> = mutableListOf()

    override fun resolveParents(modelLoader: Function<ResourceLocation, UnbakedModel>?) {
    }
    override fun bake(
        loader: ModelBaker?,
        textureGetter: Function<Material, TextureAtlasSprite>?,
        rotationContainer: ModelState?,
        modelId: ResourceLocation?
    ): BakedModel = this
}