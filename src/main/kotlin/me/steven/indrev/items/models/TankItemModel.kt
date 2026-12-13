package me.steven.indrev.items.models

import com.mojang.serialization.MapCodec
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.utils.IRFluidAmount
import me.steven.indrev.utils.fluidVariantFromNbt
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBakedItemModel
import net.fabricmc.fabric.api.client.renderer.v1.Renderer
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.item.ItemModel
import net.minecraft.client.renderer.item.ItemModelResolver
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.resources.model.ModelDebugName
import net.minecraft.client.resources.model.ResolvableModel
import net.minecraft.client.resources.model.sprite.Material
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.ItemOwner
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.material.Fluid
import org.joml.Matrix4fc

class TankItemModelUnbaked(private val wrapped: ItemModel.Unbaked) : ItemModel.Unbaked, ModelDebugName {

    override fun debugName(): String = "indrev:tank_item"

    override fun type(): MapCodec<out ItemModel.Unbaked> = net.minecraft.client.renderer.item.EmptyModel.Unbaked.MAP_CODEC

    override fun bake(bakingContext: ItemModel.BakingContext, transformation: Matrix4fc): ItemModel {
        // Item layers carry their own display transform (LayerRenderState.itemTransform); a layer
        // without one renders at raw block scale/position. Capture the block model's transforms so
        // the fluid layer aligns with the tank shell.
        val transforms = runCatching {
            bakingContext.blockModelBaker()
                .getModel(me.steven.indrev.utils.identifier("item/tank"))
                .getTopTransforms()
        }.getOrNull()
        return TankItemModel(wrapped.bake(bakingContext, transformation), transforms)
    }

    override fun resolveDependencies(resolver: ResolvableModel.Resolver) {
        wrapped.resolveDependencies(resolver)
    }
}

class TankItemModel(
    wrapped: ItemModel,
    private val transforms: net.minecraft.client.resources.model.cuboid.ItemTransforms?
) : WrapperBakedItemModel(wrapped) {

    override fun update(
        state: ItemStackRenderState,
        stack: ItemStack,
        resolver: ItemModelResolver,
        displayContext: ItemDisplayContext,
        level: ClientLevel?,
        owner: ItemOwner?,
        seed: Int
    ) {
        super.update(state, stack, resolver, displayContext, level, owner, seed)

        val nbt = stack.components.get(IRDataComponents.TANK_DATA) ?: return
        val volume = readNbt(nbt) ?: return
        // 26.2: GUI/slot rendering pre-bakes 3D item icons into a shared GPU atlas cached by
        // ItemStackRenderState model identity; without the fluid state in the identity, all tank
        // stacks collide in inventory/hotbar and show whichever was baked first.
        state.appendModelIdentityElement(volume.resource)
        state.appendModelIdentityElement(volume.amount())
        // Empty/blank tanks render no fluid (blank variants resolve to an empty sprite that
        // shows up as black quads).
        if (volume.amount() <= 0L) return
        val fluid: Fluid = volume.resource.fluid ?: return
        val fluidModel = Minecraft.getInstance().modelManager.fluidStateModelSet.get(fluid.defaultFluidState())
        val sprite = fluidModel.stillMaterial().sprite()
        // 26.2: BakedQuad carries no per-vertex color; item-layer quads tint through
        // tintIndex -> layer tint colors. The quads are baked with tintIndex 0.
        val fluidColor = net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering.getColor(volume.resource)

        val p = (volume.amount() / 81000f / 8f).coerceAtMost(0.9f)

        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()
        drawFluidQuads(emitter, sprite, p)

        val layer = state.newLayer()
        layer.tintLayers().add(fluidColor)
        // Align the fluid layer with the shell's display transform (gui/hand/ground rotations
        // and scale); without it the fluid renders at raw block size/position.
        transforms?.let { layer.setItemTransform(it.getTransform(displayContext)) }
        // 26.3: LayerRenderState only accepts a finished ItemQuads (prepareQuadList is gone)
        val baked = ArrayList<net.minecraft.client.resources.model.geometry.BakedQuad>()
        builder.forEachMutable { quad ->
            baked.add(quad.toBakedQuad(sprite))
        }
        layer.setQuads(net.minecraft.client.resources.model.geometry.ItemQuads.split(baked))
    }

    private fun drawFluidQuads(emitter: net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter, sprite: net.minecraft.client.renderer.texture.TextureAtlasSprite, p: Float) {
        val material = Material.Baked(sprite, true)
        // item-layer quads sample exactly their explicit UVs; without uv() calls the sprite
        // binding alone leaves degenerate UVs (single-color pixel)
        fun fullUv() {
            emitter.uv(0, sprite.getU(0f), sprite.getV(0f))
            emitter.uv(1, sprite.getU(0f), sprite.getV(1f))
            emitter.uv(2, sprite.getU(1f), sprite.getV(1f))
            emitter.uv(3, sprite.getU(1f), sprite.getV(0f))
        }
        // 26.2 FIX: materialBake clobbers the packed quad header (layer resets to SOLID);
        // set the chunk layer after every materialBake.
        // lightmap after materialBake (header clobber), chunk layer last; item layers render the
        // quad's own light values, so an unset (0) lightmap shows up as black fluid faces.
        emitter.square(net.minecraft.core.Direction.UP, 0.09375f, 0.09f, 0.9f, 0.90625f, (0.9f - p) + 0.09575f)
        emitter.materialBake(material, 0)
        fullUv()
        emitter.lightmap(15, 15)
        emitter.chunkLayer(net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT)
        emitter.emit()

        emitter.square(net.minecraft.core.Direction.NORTH, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.materialBake(material, 0)
        fullUv()
        emitter.lightmap(15, 15)
        emitter.chunkLayer(net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT)
        emitter.emit()
        emitter.square(net.minecraft.core.Direction.SOUTH, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.materialBake(material, 0)
        fullUv()
        emitter.lightmap(15, 15)
        emitter.chunkLayer(net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT)
        emitter.emit()
        emitter.square(net.minecraft.core.Direction.EAST, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.materialBake(material, 0)
        fullUv()
        emitter.lightmap(15, 15)
        emitter.chunkLayer(net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT)
        emitter.emit()
        emitter.square(net.minecraft.core.Direction.WEST, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.materialBake(material, 0)
        fullUv()
        emitter.lightmap(15, 15)
        emitter.chunkLayer(net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT)
        emitter.emit()
    }

    private fun readNbt(tag: CompoundTag?): IRFluidAmount? {
        val tanksTag = tag?.getCompound("tanks")?.orElse(null) ?: return null

        for (key in tanksTag.keySet()) {
            val tankTag = tanksTag.getCompound(key).orElse(null)?.getCompound("fluids")?.orElse(null) ?: continue
            val variantTag = tankTag?.getCompound("variant")?.orElse(null) ?: continue
            return IRFluidAmount(
                fluidVariantFromNbt(variantTag),
                tankTag.getLong("amt").orElse(0L)
            )
        }
        return null
    }
}
