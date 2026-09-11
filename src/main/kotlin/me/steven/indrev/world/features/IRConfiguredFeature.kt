package me.steven.indrev.world.features

import net.fabricmc.fabric.api.biome.v1.BiomeModification
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext
import net.minecraft.data.registries.VanillaRegistries
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.Registry
import net.minecraft.resources.ResourceKey
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.dimension.LevelStem
import net.minecraft.world.level.levelgen.GenerationStep
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature
import net.minecraft.data.worldgen.features.FeatureUtils
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.placement.PlacedFeature
import net.minecraft.data.worldgen.placement.PlacementUtils
import net.minecraft.world.level.levelgen.placement.PlacementModifier


class IRConfiguredFeature(
    val identifier: ResourceLocation,
    val step: GenerationStep.Decoration,
    val configuredFeature: ConfiguredFeature<*, *>,
    val modifiers: List<PlacementModifier>,
    val biomePredicate: (BiomeSelectionContext) -> Boolean
) {
    val configuredFeatureKey = ResourceKey.create(Registries.CONFIGURED_FEATURE, identifier)
    val placedFeatureKey = ResourceKey.create(Registries.PLACED_FEATURE, identifier)
    init {

        /*BuiltinRegistries.add(BuiltinRegistries.CONFIGURED_FEATURE, configuredFeatureKey.value, configuredFeature)
        BuiltinRegistries.add(BuiltinRegistries.PLACED_FEATURE, placedFeatureKey.value, placedFeature(configuredFeature))*/
    }

    companion object {
        //TODO
        val IS_OVERWORLD: (BiomeSelectionContext) -> Boolean = { ctx -> ctx.canGenerateIn(LevelStem.OVERWORLD) }
        val IS_NETHER: (BiomeSelectionContext) -> Boolean = { ctx -> ctx.canGenerateIn(LevelStem.NETHER) }
    }
}