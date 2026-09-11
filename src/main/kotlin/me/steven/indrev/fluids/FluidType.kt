package me.steven.indrev.fluids

import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.resource.ResourceManagerHelper
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.PackType
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.resources.ResourceLocation
import java.util.*

enum class FluidType(val stillId: ResourceLocation, val flowId: ResourceLocation) {
    LAVA(identifier("block/gray_lava_still"), identifier("block/gray_lava_flow")),
    WATER(ResourceLocation("block/water_still"), ResourceLocation("block/water_flow")),
    GAS(identifier("block/gas"), identifier("block/gas"));

    var sprites = arrayOfNulls<TextureAtlasSprite>(2)

    fun registerReloadListener() {
    /*    ClientSpriteRegistryCallback.event(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE)
            .register(ClientSpriteRegistryCallback { _, registry ->
                registry.register(stillId)
                registry.register(flowId)
            })*/
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES)
            .registerReloadListener(object : SimpleSynchronousResourceReloadListener {
                override fun onResourceManagerReload(manager: ResourceManager?) {
                    val atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                    sprites[0] = atlas.apply(stillId)
                    sprites[1] = atlas.apply(flowId)
                }

                override fun getFabricId(): ResourceLocation =
                    identifier("${this@FluidType.name.lowercase(Locale.getDefault())}_reload_listener")
            })
    }
}