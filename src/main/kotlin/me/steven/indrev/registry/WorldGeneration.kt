package me.steven.indrev.registry

import me.steven.indrev.config.IRConfig
import me.steven.indrev.utils.identifier
import me.steven.indrev.world.features.IRConfiguredFeature
import me.steven.indrev.world.features.SulfurCrystalFeature
import net.fabricmc.fabric.api.biome.v1.BiomeModifications
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.level.biome.Biomes
import net.minecraft.world.level.levelgen.GenerationStep

/**
 * 26.3: features/placement are datapack-driven now. The feature + placed-feature JSON lives
 * under data/indrev/worldgen/{feature,placed_feature}/<id>.json; this object only registers
 * the custom sulfur-crystal feature type and wires biome injection (still config-gated).
 */
object WorldGeneration {
    fun init() {
        val config = IRConfig.oregen

        Registry.register(BuiltInRegistries.FEATURE_TYPE, identifier("sulfur_crystal"), SulfurCrystalFeature.CODEC)

        if (config.tin) {
            configuredFeatures.add(tinFeature)
        }
        if (config.nikolite) {
            configuredFeatures.add(nikoliteFeature)
        }
        if (config.lead) {
            configuredFeatures.add(leadFeature)
        }
        if (config.tungsten) {
            configuredFeatures.add(tungstenFeature)
        }
        if (config.silver) {
            configuredFeatures.add(silverFeature)
        }
        if (config.sulfurCrystals) {
            configuredFeatures.add(sulfurFeatureOverworld)
            configuredFeatures.add(sulfurFeatureNether)
        }
        if (config.sulfuricAcidLake) {
            configuredFeatures.add(acidLakesFeature)
        }
    }

    val configuredFeatures = mutableListOf<IRConfiguredFeature>()

    fun addFeatures() {
        configuredFeatures.forEach { feature ->
            BiomeModifications.addFeature(
                { ctx -> feature.biomePredicate(ctx) },
                feature.step,
                feature.placedFeatureKey
            )
        }
    }

    private val tinFeature =
        IRConfiguredFeature(identifier("tin_ore"), GenerationStep.Decoration.UNDERGROUND_ORES, IRConfiguredFeature.IS_OVERWORLD)

    private val leadFeature =
        IRConfiguredFeature(identifier("lead_ore"), GenerationStep.Decoration.UNDERGROUND_ORES, IRConfiguredFeature.IS_OVERWORLD)

    private val silverFeature =
        IRConfiguredFeature(identifier("silver_ore"), GenerationStep.Decoration.UNDERGROUND_ORES, IRConfiguredFeature.IS_OVERWORLD)

    private val tungstenFeature =
        IRConfiguredFeature(identifier("tungsten_ore"), GenerationStep.Decoration.UNDERGROUND_ORES, IRConfiguredFeature.IS_OVERWORLD)

    private val nikoliteFeature =
        IRConfiguredFeature(identifier("nikolite_ore"), GenerationStep.Decoration.UNDERGROUND_ORES, IRConfiguredFeature.IS_OVERWORLD)

    private val sulfurFeatureOverworld =
        IRConfiguredFeature(identifier("sulfur_crystal_overworld"), GenerationStep.Decoration.UNDERGROUND_DECORATION, IRConfiguredFeature.IS_OVERWORLD)

    private val sulfurFeatureNether =
        IRConfiguredFeature(identifier("sulfur_crystal_nether"), GenerationStep.Decoration.UNDERGROUND_DECORATION, IRConfiguredFeature.IS_NETHER)

    private val acidLakesFeature = IRConfiguredFeature(
        identifier("sulfuric_acid_lake"),
        GenerationStep.Decoration.LAKES,
        { ctx -> ctx.biomeKey == Biomes.SWAMP }
    )
}