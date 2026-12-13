package me.steven.indrev.world.features

import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.dimension.LevelStem
import net.minecraft.world.level.levelgen.GenerationStep

/**
 * 26.3: the configured/placed feature split is gone - features and their placement now live
 * in datapack JSON (data/indrev/worldgen/feature + placed_feature, same id as [identifier]).
 * This class only carries the biome-injection metadata for Fabric's BiomeModifications.
 */
class IRConfiguredFeature(
    val identifier: Identifier,
    val step: GenerationStep.Decoration,
    val biomePredicate: (BiomeSelectionContext) -> Boolean
) {
    val placedFeatureKey = ResourceKey.create(Registries.PLACED_FEATURE, identifier)

    companion object {
        val IS_OVERWORLD: (BiomeSelectionContext) -> Boolean = { ctx -> ctx.canGenerateIn(LevelStem.OVERWORLD) }
        val IS_NETHER: (BiomeSelectionContext) -> Boolean = { ctx -> ctx.canGenerateIn(LevelStem.NETHER) }
    }
}