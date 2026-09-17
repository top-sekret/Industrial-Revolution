package me.steven.indrev.datagen

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.registry.WorldGeneration.configuredFeatures
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider
import net.minecraft.data.registries.RegistriesDatapackGenerator
import net.minecraft.core.HolderLookup
import net.minecraft.core.RegistrySetBuilder
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.core.Holder
import net.minecraft.world.level.levelgen.placement.*
import java.util.concurrent.CompletableFuture

class IndustrialRevolutionDatagen : DataGeneratorEntrypoint {
    override fun onInitializeDataGenerator(datagen: FabricDataGenerator) {
        val pack = datagen.createPack()
        pack.addProvider(FabricDataGenerator.Pack.RegistryDependentFactory(::IRBlockTagProvider))
        pack.addProvider(FabricDataGenerator.Pack.RegistryDependentFactory { output, future ->
            object : FabricDynamicRegistryProvider(output, future) {
                override fun getName(): String {
                    return "sf"
                }

                override fun configure(registries: HolderLookup.Provider, entries: Entries) {
                    for (feature in configuredFeatures) {
                        entries.add(feature.configuredFeatureKey, feature.configuredFeature)
                        entries.add(feature.placedFeatureKey, PlacedFeature(Holder.direct(feature.configuredFeature), feature.modifiers))
                    }
                }
            }
        })
    }

    override fun buildRegistry(registryBuilder: RegistrySetBuilder) {
        registryBuilder.add(Registries.CONFIGURED_FEATURE) { registerable ->
            for (feature in configuredFeatures) {
                registerable.register(
                    feature.configuredFeatureKey,
                    feature.configuredFeature
                )
            }
        }

        registryBuilder.add(Registries.PLACED_FEATURE) { registerable ->
            for (feature in configuredFeatures) {
                registerable.register(
                    feature.placedFeatureKey,
                    PlacedFeature(Holder.direct(feature.configuredFeature), feature.modifiers)
                )
            }
        }



    }

    class IRBlockTagProvider(datagen: FabricPackOutput, future: CompletableFuture<HolderLookup.Provider>) : FabricTagsProvider.BlockTagsProvider(datagen, future) {
        override fun addTags(arg: HolderLookup.Provider) {
            BuiltInRegistries.BLOCK.keySet().forEach { id ->
                if (id.namespace == IndustrialRevolution.MOD_ID) {
                  /*  val block = Registries.BLOCK.get(id)
                    if (block.defaultState.material == Material.METAL || block.defaultState.material == Material.STONE || block.defaultState.material == Material.GLASS) {
                        getOrCreateTagBuilder(BlockTags.PICKAXE_MINEABLE).add(block)
                    }
                    if (block.defaultState.material == Material.WOOD) {
                        getOrCreateTagBuilder(BlockTags.AXE_MINEABLE).add(block)
                    }*/
                }
            }
        }
    }
}