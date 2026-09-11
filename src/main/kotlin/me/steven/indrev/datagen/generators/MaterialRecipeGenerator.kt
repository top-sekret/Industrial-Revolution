package me.steven.indrev.datagen.generators

import com.google.gson.JsonObject
import me.steven.indrev.datagen.DataGenerator
import me.steven.indrev.datagen.JsonFactory
import net.minecraft.resources.ResourceLocation
import java.io.File

class MaterialRecipeGenerator(
    val root: File,
    namespace: String,
    fallback: (String) -> JsonFactory<String>
) : DataGenerator<String, JsonObject?>(File(root, "recipes"), namespace, fallback) {

    fun register(id: ResourceLocation, factory: JsonFactory<String>) {
        generators[id.toString()] = factory
    }

    override fun generate(): Int {
        var count = 0
        generators.forEach { (tag, _) ->
            if (generate(ResourceLocation(tag), tag))
                count++
        }
        return count
    }

    companion object
}