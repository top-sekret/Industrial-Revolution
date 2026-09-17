package me.steven.indrev.recipes.machines

import me.steven.indrev.recipes.machines.IRFluidRecipe.Companion.irFluidRecipeSerializer
import me.steven.indrev.recipes.machines.entries.InputEntry
import me.steven.indrev.recipes.machines.entries.OutputEntry
import me.steven.indrev.utils.IRFluidAmount
import me.steven.indrev.utils.identifier
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.resources.Identifier

class SmelterRecipe(
    override val input: Array<InputEntry>,
    override val outputs: Array<OutputEntry>,
    override val fluidOutput: Array<IRFluidAmount>,
    override val ticks: Int,
) : IRFluidRecipe() {
    override val fluidInput: Array<IRFluidAmount> = emptyArray()

    override fun getType(): IRRecipeType<*> = TYPE


    override fun getSerializer(): RecipeSerializer<SmelterRecipe> = SERIALIZER

    companion object {
        val IDENTIFIER = identifier("smelter")
        val TYPE = IRRecipeType<SmelterRecipe>(IDENTIFIER)

        val SERIALIZER = irFluidRecipeSerializer<SmelterRecipe> { ingredients, output, fluidInput, fluidOutput, ticks -> SmelterRecipe(ingredients, output, fluidOutput, ticks) }
    }
}