package me.steven.indrev.fluids

import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.resource.v1.ResourceLoader
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.data.AtlasIds
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.resources.Identifier
import java.util.*

enum class FluidType(val stillId: Identifier, val flowId: Identifier) {
    LAVA(identifier("block/gray_lava_still"), identifier("block/gray_lava_flow")),
    WATER(Identifier.parse("block/water_still"), Identifier.parse("block/water_flow")),
    GAS(identifier("block/gas"), identifier("block/gas"));

    var sprites = arrayOfNulls<TextureAtlasSprite>(2)

    fun registerReloadListener() {
        ResourceLoader.get(PackType.CLIENT_RESOURCES)
            .registerReloadListener(
                identifier("${this@FluidType.name.lowercase(Locale.getDefault())}_reload_listener"),
                object : SimpleReloadListener<Unit>() {
                    override fun prepare(state: PreparableReloadListener.SharedState): Unit = Unit

                    override fun apply(data: Unit, state: PreparableReloadListener.SharedState) {
                        // 26.2: AtlasManager is keyed by atlas definition id, not texture location
                        val atlas = Minecraft.getInstance().atlasManager.getAtlasOrThrow(AtlasIds.BLOCKS)
                        sprites[0] = atlas.getSprite(stillId)
                        sprites[1] = atlas.getSprite(flowId)
                    }
                }
            )
    }
}
