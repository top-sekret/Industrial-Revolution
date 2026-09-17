package me.steven.indrev.recipes.machines

import me.steven.indrev.recipes.machines.IRRecipe.Companion.irRecipeSerializer
import me.steven.indrev.recipes.machines.entries.InputEntry
import me.steven.indrev.recipes.machines.entries.OutputEntry
import me.steven.indrev.utils.identifier
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.resources.Identifier

class LaserRecipe(
    override val input: Array<InputEntry>,
    override val outputs: Array<OutputEntry>,
    override val ticks: Int
) : IRRecipe {

    override fun getType(): IRRecipeType<*> = TYPE


    override fun getSerializer(): RecipeSerializer<LaserRecipe> = SERIALIZER

    companion object {
        val IDENTIFIER = identifier("laser")
        val TYPE = IRRecipeType<LaserRecipe>(IDENTIFIER)

        val SERIALIZER = irRecipeSerializer<LaserRecipe> { input, output, ticks -> LaserRecipe(input, output, ticks) }
    }
}