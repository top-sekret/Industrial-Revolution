package me.steven.indrev.datagen.generators

import me.steven.indrev.datagen.DataGenerator
import me.steven.indrev.datagen.ImageFactory
import net.minecraft.resources.ResourceLocation
import java.awt.image.BufferedImage
import java.io.File

class MetalSpriteGenerator(
    val root: File,
    namespace: String,
    fallback: (ResourceLocation) -> ImageFactory<ResourceLocation>
) : DataGenerator<ResourceLocation, BufferedImage>(File(root, "textures"), namespace, fallback) {
    override fun generate(): Int {
        var count = 0
        generators.forEach { (tag, _) ->
            if (generate(tag, tag))
                count++
        }
        return count
    }
}