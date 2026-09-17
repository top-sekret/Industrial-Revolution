package me.steven.indrev.registry

import com.google.common.collect.ImmutableList
import me.steven.indrev.config.IRConfig
import me.steven.indrev.utils.identifier
import me.steven.indrev.world.features.IRConfiguredFeature
import me.steven.indrev.world.features.SulfurCrystalFeature
import net.fabricmc.fabric.api.biome.v1.BiomeModifications
import net.minecraft.world.level.block.Blocks
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.Registry
import net.minecraft.core.Holder
import net.minecraft.tags.BlockTags
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest
import net.minecraft.util.valueproviders.UniformInt
import net.minecraft.world.level.biome.Biomes
import net.minecraft.world.level.levelgen.GenerationStep
import net.minecraft.world.level.levelgen.VerticalAnchor
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.LakeFeature
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration
import net.minecraft.world.level.levelgen.placement.CountPlacement
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement
import net.minecraft.world.level.levelgen.placement.InSquarePlacement
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider

object WorldGeneration {
    fun init() {
        val config = IRConfig.oregen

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

    private var STONE_ORE_REPLACEABLES: RuleTest = TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES)
    private var DEEPSLATE_ORE_REPLACEABLES: RuleTest = TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES)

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

    private val tinTargets = ImmutableList.of(
        OreConfiguration.target(
            STONE_ORE_REPLACEABLES,
            IRBlockRegistry.TIN_ORE().orElseThrow().value().defaultBlockState()
        ),
        OreConfiguration.target(
            DEEPSLATE_ORE_REPLACEABLES,
            IRBlockRegistry.DEEPSLATE_TIN_ORE().orElseThrow().value().defaultBlockState()
        )
    )

    private val tinFeature =
        IRConfiguredFeature(
            identifier("tin_ore"),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            ConfiguredFeature(Feature.ORE, OreConfiguration(tinTargets, 10)),

            listOf(
                CountPlacement.of(14),
                InSquarePlacement.spread(),
                HeightRangePlacement.triangle(VerticalAnchor.aboveBottom(-48), VerticalAnchor.absolute(48))
            ),
            IRConfiguredFeature.IS_OVERWORLD
        )

    private val leadTargets = ImmutableList.of(
        OreConfiguration.target(
            STONE_ORE_REPLACEABLES,
            IRBlockRegistry.LEAD_ORE().orElseThrow().value().defaultBlockState()
        ),
        OreConfiguration.target(
            DEEPSLATE_ORE_REPLACEABLES,
            IRBlockRegistry.DEEPSLATE_LEAD_ORE().orElseThrow().value().defaultBlockState()
        )
    )

    private val leadFeature =
        IRConfiguredFeature(
            identifier("lead_ore"),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            ConfiguredFeature(Feature.ORE, OreConfiguration(leadTargets, 6)),

            listOf(
                CountPlacement.of(11),
                InSquarePlacement.spread(),
                HeightRangePlacement.triangle(VerticalAnchor.aboveBottom(-32), VerticalAnchor.absolute(32))
            ),
            IRConfiguredFeature.IS_OVERWORLD
        )

    private val silverTargets = ImmutableList.of(
        OreConfiguration.target(
            STONE_ORE_REPLACEABLES,
            IRBlockRegistry.SILVER_ORE().orElseThrow().value().defaultBlockState()
        ),
        OreConfiguration.target(
            DEEPSLATE_ORE_REPLACEABLES,
            IRBlockRegistry.DEEPSLATE_SILVER_ORE().orElseThrow().value().defaultBlockState()
        )
    )

    private val silverFeature =
        IRConfiguredFeature(
            identifier("silver_ore"),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            ConfiguredFeature(Feature.ORE, OreConfiguration(silverTargets, 8)),

            listOf(
                CountPlacement.of(9),
                InSquarePlacement.spread(),
                HeightRangePlacement.triangle(VerticalAnchor.aboveBottom(-32), VerticalAnchor.absolute(32))
            ),
            IRConfiguredFeature.IS_OVERWORLD
        )

    private val tungstenTargets = ImmutableList.of(
        OreConfiguration.target(
            DEEPSLATE_ORE_REPLACEABLES,
            IRBlockRegistry.DEEPSLATE_TUNGSTEN_ORE().orElseThrow().value().defaultBlockState()
        )
    )

    private val tungstenFeature =
        IRConfiguredFeature(
            identifier("tungsten_ore"),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            ConfiguredFeature(Feature.ORE, OreConfiguration(tungstenTargets, 5)),

            listOf(
                CountPlacement.of(8),
                InSquarePlacement.spread(),
                HeightRangePlacement.triangle(VerticalAnchor.aboveBottom(-16), VerticalAnchor.absolute(16))
            ),
            IRConfiguredFeature.IS_OVERWORLD
        )

    private val nikoliteTargets = ImmutableList.of(
        OreConfiguration.target(
            STONE_ORE_REPLACEABLES,
            IRBlockRegistry.NIKOLITE_ORE().orElseThrow().value().defaultBlockState()
        ),
        OreConfiguration.target(
            DEEPSLATE_ORE_REPLACEABLES,
            IRBlockRegistry.DEEPSLATE_NIKOLITE_ORE().orElseThrow().value().defaultBlockState()
        )
    )

    private val nikoliteFeature =
        IRConfiguredFeature(
            identifier("nikolite_ore"),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            ConfiguredFeature(Feature.ORE, OreConfiguration(nikoliteTargets, 7)),

            listOf(
                CountPlacement.of(8),
                InSquarePlacement.spread(),
                HeightRangePlacement.triangle(VerticalAnchor.aboveBottom(-16), VerticalAnchor.absolute(16))
            ),
            IRConfiguredFeature.IS_OVERWORLD
        )

    private val sulfurCrystalFeature: SulfurCrystalFeature = Registry.register(
        BuiltInRegistries.FEATURE,
        identifier("sulfur_crystal"),
        SulfurCrystalFeature(NoneFeatureConfiguration.CODEC)
    )

    private val sulfurFeatureOverworld =
        IRConfiguredFeature(
            identifier("sulfur_crystal_overworld"),
            GenerationStep.Decoration.UNDERGROUND_DECORATION,
            ConfiguredFeature(sulfurCrystalFeature, NoneFeatureConfiguration.INSTANCE),

            listOf(
                CountPlacement.of(12),
                HeightRangePlacement.uniform(VerticalAnchor.bottom(), VerticalAnchor.absolute(16))
            ),
            IRConfiguredFeature.IS_OVERWORLD
        )

    private val sulfurFeatureNether =
        IRConfiguredFeature(
            identifier("sulfur_crystal_nether"),
            GenerationStep.Decoration.UNDERGROUND_DECORATION,
            ConfiguredFeature(sulfurCrystalFeature, NoneFeatureConfiguration.INSTANCE),

            listOf(
                CountPlacement.of(20),
                HeightRangePlacement.uniform(VerticalAnchor.bottom(), VerticalAnchor.top())
            ),
            IRConfiguredFeature.IS_NETHER
        )

    private val acidLakesFeature = IRConfiguredFeature(
        identifier("sulfuric_acid_lake"),
        GenerationStep.Decoration.LAKES,
        ConfiguredFeature(
            Feature.LAKE,
            LakeFeature.Configuration(
                BlockStateProvider.simple(IRFluidRegistry.SULFURIC_ACID.defaultBlockState()),
                BlockStateProvider.simple(Blocks.COARSE_DIRT.defaultBlockState()),
                BlockPredicate.alwaysTrue(),
                BlockPredicate.not(BlockPredicate.matchesTag(BlockTags.FEATURES_CANNOT_REPLACE)),
                BlockPredicate.not(BlockPredicate.matchesTag(BlockTags.LAVA_POOL_STONE_CANNOT_REPLACE))
            )
        ),

        listOf(
            CountPlacement.of(UniformInt.of(0, 60))
        )

    ) { ctx -> ctx.biomeKey == Biomes.SWAMP }
}