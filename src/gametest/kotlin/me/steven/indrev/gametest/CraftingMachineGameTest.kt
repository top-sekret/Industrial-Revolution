package me.steven.indrev.gametest

import me.steven.indrev.recipes.machines.CompressorRecipe
import me.steven.indrev.recipes.machines.InfuserRecipe
import me.steven.indrev.recipes.machines.PulverizerRecipe
import me.steven.indrev.recipes.machines.RecyclerRecipe
import me.steven.indrev.recipes.machines.SawmillRecipe
import me.steven.indrev.recipes.machines.SmelterRecipe
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.item.crafting.RecipeType

/**
 * Crafting machines: each evaluates one deterministic recipe that uses all (or most) input
 * kinds, fed straight into the machine inventory, and asserts its outputs arrive.
 */
class CraftingMachineGameTest : MachineTestBase() {

    override fun test() {
        testCrafting(MachineRegistry.ELECTRIC_FURNACE_REGISTRY, RecipeType.SMELTING)
        testCrafting(MachineRegistry.PULVERIZER_REGISTRY, PulverizerRecipe.TYPE)
        testCrafting(MachineRegistry.COMPRESSOR_REGISTRY, CompressorRecipe.TYPE)
        testCrafting(MachineRegistry.SOLID_INFUSER_REGISTRY, InfuserRecipe.TYPE)
        testCrafting(MachineRegistry.SAWMILL_REGISTRY, SawmillRecipe.TYPE)
        testCrafting(MachineRegistry.RECYCLER_REGISTRY, RecyclerRecipe.TYPE)
        testSmelter()
    }

    private fun testCrafting(registry: MachineRegistry, type: RecipeType<*>) {
        val be = placeMachine(registry)
        power(be)
        val picked = pickRecipe(type)
        feedRecipe(be, picked)
        assertOutputs(be, picked)
    }

    /** Smelter recipes are fluid-output only (no item outputs), so assert the output tank. */
    private fun testSmelter() {
        val be = placeMachine(MachineRegistry.SMELTER_REGISTRY)
        power(be)
        val picked = pickRecipe(SmelterRecipe.TYPE, requireOutputs = false)
        feedRecipe(be, picked)
        waitFor("smelter produces fluid output", 3000) {
            compute {
                val hasFluid = be.fluidComponent!![0].amount > 0
                if (!hasFluid) be.energy = Long.MAX_VALUE
                hasFluid
            }
        }
    }
}