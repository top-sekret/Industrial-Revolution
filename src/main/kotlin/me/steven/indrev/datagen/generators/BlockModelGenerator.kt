package me.steven.indrev.datagen.generators

import com.google.gson.JsonObject
import me.steven.indrev.datagen.DataGenerator
import me.steven.indrev.datagen.JsonFactory
import net.minecraft.world.level.block.Block
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.Registry
import java.io.File

class BlockModelGenerator(val root: File, namespace: String, fallback: (Block) -> JsonFactory<Block>)
    : DataGenerator<Block, JsonObject?>(File(root, "models/block"), namespace, fallback) {

    override fun generate(): Int {
        var count = 0
        generators.forEach { (block, _) ->
            if (generate(BuiltInRegistries.BLOCK.getKey(block), block))
                count++
        }
        return count
    }

    companion object {
        val CUBE_ALL: (Block) -> JsonFactory<Block> = { item ->
            object : JsonFactory<Block> {
                override fun generate(): JsonObject {
                    val id = BuiltInRegistries.BLOCK.getKey(item)
                    val obj = JsonObject()
                    obj.addProperty("parent", "block/cube_all")
                    val texturesObj = JsonObject()
                    texturesObj.addProperty("all", "${id.namespace}:block/${id.path}")
                    obj.add("textures", texturesObj)
                    return obj
                }
            }
        }
    }
}