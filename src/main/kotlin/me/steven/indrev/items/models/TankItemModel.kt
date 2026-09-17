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
import net.minecraft.world.level.material.Fluids
import org.joml.Matrix4fc

class TankItemModelUnbaked(private val wrapped: ItemModel.Unbaked) : ItemModel.Unbaked, ModelDebugName {

    override fun debugName(): String = "indrev:tank_item"

    override fun type(): MapCodec<out ItemModel.Unbaked> = net.minecraft.client.renderer.item.EmptyModel.Unbaked.MAP_CODEC

    override fun bake(bakingContext: ItemModel.BakingContext, transformation: Matrix4fc): ItemModel {
        return TankItemModel(wrapped.bake(bakingContext, transformation))
    }

    override fun resolveDependencies(resolver: ResolvableModel.Resolver) {
        wrapped.resolveDependencies(resolver)
    }
}

class TankItemModel(wrapped: ItemModel) : WrapperBakedItemModel(wrapped) {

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

        val fluid: Fluid = volume.resource.fluid ?: Fluids.EMPTY
        val fluidModel = Minecraft.getInstance().modelManager.fluidStateModelSet.get(fluid.defaultFluidState())
        val sprite = fluidModel.stillMaterial().sprite()

        val p = (volume.amount() / 81000f / 8f).coerceAtMost(0.9f)

        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()
        drawFluidQuads(emitter, sprite, p)

        val layer = state.newLayer()
        val quads = layer.prepareQuadList()
        builder.forEachMutable { quad ->
            quads.add(quad.toBakedQuad(sprite))
        }
    }

    private fun drawFluidQuads(emitter: net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter, sprite: net.minecraft.client.renderer.texture.TextureAtlasSprite, p: Float) {
        val material = Material.Baked(sprite, true)
        emitter.chunkLayer(net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT)
        emitter.square(net.minecraft.core.Direction.UP, 0.09375f, 0.09f, 0.9f, 0.90625f, (0.9f - p) + 0.09575f)
        emitter.materialBake(material, 0)
        emitter.emit()

        emitter.square(net.minecraft.core.Direction.NORTH, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.materialBake(material, 0)
        emitter.emit()
        emitter.square(net.minecraft.core.Direction.SOUTH, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.materialBake(material, 0)
        emitter.emit()
        emitter.square(net.minecraft.core.Direction.EAST, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.materialBake(material, 0)
        emitter.emit()
        emitter.square(net.minecraft.core.Direction.WEST, 0.09375f, 0.06f, 0.9f, p, 0.09575f)
        emitter.materialBake(material, 0)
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
