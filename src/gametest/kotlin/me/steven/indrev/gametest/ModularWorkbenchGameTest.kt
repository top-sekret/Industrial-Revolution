package me.steven.indrev.gametest

import me.steven.indrev.blockentities.modularworkbench.ModularWorkbenchBlockEntity
import me.steven.indrev.recipes.machines.ModuleRecipe
import me.steven.indrev.registry.MachineRegistry

/**
 * Modular workbench: selecting the recipe (by holder key) and feeding its inputs into the
 * 1-14 input slots crafts the module into slot 15 after ~400 ticks (no energy involved).
 */
class ModularWorkbenchGameTest : MachineTestBase() {

    override fun test() {
        val be = placeMachine(MachineRegistry.MODULAR_WORKBENCH_REGISTRY)
        val picked = pickRecipe(ModuleRecipe.TYPE)
        feedRecipe(be, picked)
        compute {
            val workbench = level.getBlockEntity(be.blockPos) as? ModularWorkbenchBlockEntity
                ?: error("no ModularWorkbenchBlockEntity")
            workbench.selectedRecipe = picked.id // setter resolves the recipe by holder key
        }
        assertOutputs(be, picked, 2000)
    }
}