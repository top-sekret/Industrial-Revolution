package me.steven.indrev.recipes.machines

import me.steven.indrev.recipes.machines.IRFluidRecipe.Companion.irFluidRecipeSerializer
import me.steven.indrev.recipes.machines.entries.InputEntry
import me.steven.indrev.recipes.machines.entries.OutputEntry
import me.steven.indrev.utils.IRFluidAmount
import me.steven.indrev.utils.identifier
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.resources.Identifier

class FluidInfuserRecipe(
    override val input: Array<InputEntry>,
    override val outputs: Array<OutputEntry>,
    override val fluidInput: Array<IRFluidAmount>,
    override val fluidOutput: Array<IRFluidAmount>,
    override val ticks: Int,
) : IRFluidRecipe() {

    override fun getType(): IRRecipeType<*> = TYPE


    override fun getSerializer(): RecipeSerializer<FluidInfuserRecipe> = SERIALIZER

    companion object {
        val IDENTIFIER = identifier("fluid_infuse")
        val TYPE = IRRecipeType<FluidInfuserRecipe>(IDENTIFIER)

        val SERIALIZER = irFluidRecipeSerializer<FluidInfuserRecipe> { ingredients, output, fluidInput, fluidOutput, ticks -> FluidInfuserRecipe(ingredients, output, fluidInput, fluidOutput, ticks) }
    }
}