package me.steven.indrev.compat.rei

import me.shedaniel.rei.api.client.plugins.REIClientPlugin
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry
import me.shedaniel.rei.api.common.util.EntryStacks
import me.shedaniel.rei.plugin.common.displays.DefaultInformationDisplay
import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.compat.rei.categories.IRMachineRecipeCategory
import me.steven.indrev.compat.rei.categories.IRModuleCraftingRecipeCategory
import me.steven.indrev.compat.rei.categories.IRSawmillRecipeCategory
import me.steven.indrev.compat.rei.plugins.IRMachinePlugin
import me.steven.indrev.recipes.machines.*
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.hide
import net.minecraft.world.level.block.Block
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.AbstractCookingRecipe
import me.steven.indrev.utils.literal
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting
import java.util.*
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.distinctBy
import kotlin.collections.forEach
import kotlin.collections.indexOf
import kotlin.collections.mutableMapOf
import kotlin.collections.sumOf
import kotlin.math.roundToInt

object REIPlugin : REIClientPlugin {

    override fun registerEntries(entryRegistry: EntryRegistry?) {
        fun registerCharged(vararg items: Item) {
            items.forEach { item ->
                entryRegistry?.addEntriesAfter(EntryStacks.of(item),
                    EntryStacks.of(ItemStack(item).also { it.set(team.reborn.energy.api.EnergyStorage.ENERGY_COMPONENT, energyOf(it)!!.capacity) }))
            }
        }

        registerCharged(
            IRItemRegistry.MINING_DRILL_MK1,
            IRItemRegistry.MINING_DRILL_MK2,
            IRItemRegistry.MINING_DRILL_MK3,
            IRItemRegistry.MINING_DRILL_MK4,
            IRItemRegistry.MODULAR_ARMOR_HELMET,
            IRItemRegistry.MODULAR_ARMOR_CHEST,
            IRItemRegistry.MODULAR_ARMOR_LEGGINGS,
            IRItemRegistry.MODULAR_ARMOR_BOOTS,
            IRItemRegistry.PORTABLE_CHARGER_ITEM,
            IRItemRegistry.BATTERY
        )

        entryRegistry?.addEntriesAfter(EntryStacks.of(IRItemRegistry.GAMER_AXE_ITEM),
            EntryStacks.of(ItemStack(IRItemRegistry.GAMER_AXE_ITEM).also {
                it.set(team.reborn.energy.api.EnergyStorage.ENERGY_COMPONENT, energyOf(it)!!.capacity)
                it.set(IRDataComponents.GAMER_AXE_ACTIVE, true)
                it.set(IRDataComponents.GAMER_AXE_PROGRESS, 1f)
            }))

        entryRegistry?.removeEntryIf { e -> hide(e.identifier ?: return@removeEntryIf false) }
    }

    override fun registerCategories(registry: CategoryRegistry) {
        registry.add(
            IRMachineRecipeCategory(
                PulverizerRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.PULVERIZER_REGISTRY.block(Tier.MK1)),
                "indrev.category.rei.pulverizing"
            )
        )

        registry.add(
            IRMachineRecipeCategory(
                InfuserRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.SOLID_INFUSER_REGISTRY.block(Tier.MK1)),
                "indrev.category.rei.infusing"
            )
        )

        registry.add(
            IRMachineRecipeCategory(
                CompressorRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.COMPRESSOR_REGISTRY.block(Tier.MK1)),
                "indrev.category.rei.compressing"
            )
        )

        registry.add(
            IRMachineRecipeCategory(
                RecyclerRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.RECYCLER_REGISTRY.block(Tier.MK2)),
                "indrev.category.rei.recycling"
            )
        )

        registry.add(
            IRMachineRecipeCategory(
                FluidInfuserRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.FLUID_INFUSER_REGISTRY.block(Tier.MK1)),
                "indrev.category.rei.fluid_infusing"
            )
        )

        registry.add(
            IRMachineRecipeCategory(
                CondenserRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.CONDENSER_REGISTRY.block(Tier.MK4)),
                "indrev.category.rei.condensing"
            )
        )

        registry.add(
            IRMachineRecipeCategory(
                SmelterRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.SMELTER_REGISTRY.block(Tier.MK4)),
                "indrev.category.rei.smelting"
            )
        )

        registry.add(
            IRSawmillRecipeCategory(
                SawmillRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.SAWMILL_REGISTRY.block(Tier.MK4)),
                "indrev.category.rei.sawmill"
            )
        )

        registry.add(
            IRModuleCraftingRecipeCategory(
                ModuleRecipe.IDENTIFIER,
                EntryStacks.of(MachineRegistry.MODULAR_WORKBENCH_REGISTRY.block(Tier.MK4)),
                "indrev.category.rei.module"
            )
        )
    }

    override fun registerDisplays(registry: DisplayRegistry) {
        registry.beginFiller<IRRecipe, IRMachinePlugin>(IRRecipe::class.java)
            .filter { recipe -> recipe.id.namespace == IndustrialRevolution.MOD_ID && recipe !is AbstractCookingRecipe }
            .fillMultiple { recipe -> listOf(IRMachinePlugin(recipe)) }

        MachineRegistry.MAP.entries.distinctBy { (_, v) -> v }.forEach { (_, machineRegistry) ->
            if (machineRegistry.upgradeable && machineRegistry.tiers.size > 1) {
                machineRegistry.forEachBlock { tier, block ->
                    val entryStack = EntryStacks.of(block)
                    if (tier != Tier.CREATIVE && tier != Tier.MK1) {
                        val info = DefaultInformationDisplay.createFromEntry(entryStack, translatable(block.descriptionId))
                        info.lines(translatable("indrev.category.rei.upgrading",
                            translatable("item.indrev.tier_upgrade_" + tier.toString()
                                .lowercase(Locale.getDefault())).withStyle(ChatFormatting.DARK_GRAY),
                            translatable(machineRegistry.block(machineRegistry.tiers[machineRegistry.tiers.indexOf(tier) - 1]).descriptionId).withStyle(ChatFormatting.DARK_GRAY),
                            tier.toString()))
                        registry.add(info)
                    }
                }
            }
        }

    }

    /*override fun registerOthers(recipeHelper: RecipeHelper?) {
        MachineRegistry.PULVERIZER_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                PULVERIZING,
                EntryStacks.of(block)
            )
        }
        MachineRegistry.SOLID_INFUSER_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                INFUSING,
                EntryStacks.of(block)
            )
        }
        MachineRegistry.COMPRESSOR_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                COMPRESSING,
                EntryStacks.of(block)
            )
        }
        MachineRegistry.RECYCLER_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                RECYCLING,
                EntryStacks.of(block)
            )
        }
        MachineRegistry.FLUID_INFUSER_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                FLUID_INFUSER,
                EntryStacks.of(block)
            )
        }
        MachineRegistry.CONDENSER_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                CONDENSER,
                EntryStacks.of(block)
            )
        }
        MachineRegistry.SMELTER_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                SMELTER,
                EntryStacks.of(block)
            )
        }
        MachineRegistry.SAWMILL_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                SAWMILL,
                EntryStacks.of(block)
            )
        }
        MachineRegistry.MODULAR_WORKBENCH_REGISTRY.forEachBlock { _, block ->
            recipeHelper?.registerWorkingStations(
                MODULE,
                EntryStacks.of(block)
            )
        }
    }*/
}