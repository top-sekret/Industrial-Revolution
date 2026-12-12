package me.steven.indrev.gametest

import me.steven.indrev.recipes.machines.CondenserRecipe
import me.steven.indrev.recipes.machines.ElectrolysisRecipe
import me.steven.indrev.recipes.machines.FluidInfuserRecipe
import me.steven.indrev.registry.MachineRegistry
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant

/**
 * Fluid machines: condenser (fluid in -> item out), fluid infuser (item + fluid in -> item
 * out), electrolytic separator (fluid in -> fluids out, no item slots).
 */
class FluidMachineGameTest : MachineTestBase() {

    override fun test() {
        testCondenser()
        testFluidInfuser()
        testElectrolyticSeparator()
    }

    private fun testCondenser() {
        val be = placeMachine(MachineRegistry.CONDENSER_REGISTRY)
        power(be)
        val picked = pickRecipe(CondenserRecipe.TYPE, needFluid = true, needItems = false)
        feedRecipe(be, picked)
        assertOutputs(be, picked)
    }

    private fun testFluidInfuser() {
        val be = placeMachine(MachineRegistry.FLUID_INFUSER_REGISTRY)
        power(be)
        // prefer a recipe using both item and fluid inputs
        val picked = pickRecipe(FluidInfuserRecipe.TYPE, needFluid = true, needItems = true)
        feedRecipe(be, picked)
        assertOutputs(be, picked)
    }

    private fun testElectrolyticSeparator() {
        val be = placeMachine(MachineRegistry.ELECTROLYTIC_SEPARATOR_REGISTRY)
        power(be)
        // water electrolyzes into hydrogen + oxygen; assert an output tank fills up
        val picked = pickRecipe(ElectrolysisRecipe.TYPE, needFluid = true, needItems = false, requireOutputs = false)
        feedRecipe(be, picked)
        waitFor("electrolytic separator produces output fluids", 3000) {
            compute {
                val produced = tankAmount(be, 1) > 0 || tankAmount(be, 2) > 0
                if (!produced) be.energy = Long.MAX_VALUE
                produced
            }
        }
    }
}