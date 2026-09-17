package me.steven.indrev.recipes.machines

import me.steven.indrev.recipes.machines.IRRecipe.Companion.irRecipeSerializer
import me.steven.indrev.recipes.machines.entries.InputEntry
import me.steven.indrev.recipes.machines.entries.OutputEntry
import me.steven.indrev.utils.identifier
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.resources.Identifier

class PulverizerRecipe(
    override val input: Array<InputEntry>,
    override val outputs: Array<OutputEntry>,
    override val ticks: Int
) : IRRecipe {

    override fun getType(): IRRecipeType<*> = TYPE


    override fun getSerializer(): RecipeSerializer<PulverizerRecipe> = SERIALIZER

    companion object {
        val IDENTIFIER = identifier("pulverize")
        val TYPE = IRRecipeType<PulverizerRecipe>(IDENTIFIER)

        val SERIALIZER = irRecipeSerializer<PulverizerRecipe> { input, output, ticks -> PulverizerRecipe(input, output, ticks) }
    }
}