package me.steven.indrev.recipes.machines

import me.steven.indrev.recipes.machines.entries.InputEntry
import me.steven.indrev.recipes.machines.entries.OutputEntry
import me.steven.indrev.utils.IRFluidAmount
import me.steven.indrev.utils.identifier
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.resources.ResourceLocation

class CondenserRecipe(
    override val identifier: ResourceLocation,
    override val input: Array<InputEntry>,
    override val outputs: Array<OutputEntry>,
    override val fluidInput: Array<IRFluidAmount>,
    override val ticks: Int,
) : IRFluidRecipe() {
    override val fluidOutput: Array<IRFluidAmount> = emptyArray()

    override fun getType(): IRRecipeType<*> = TYPE

    override fun canCraftInDimensions(width: Int, height: Int): Boolean = true

    override fun getSerializer(): RecipeSerializer<*> = SERIALIZER

    companion object {
        val IDENTIFIER = identifier("condenser")
        val TYPE = IRRecipeType<CondenserRecipe>(IDENTIFIER)
        val SERIALIZER = Serializer()

        class Serializer : IRFluidRecipeSerializer<CondenserRecipe>({ id, ingredients, output, fluidInput, _, ticks -> CondenserRecipe(id, ingredients, output,
            fluidInput, ticks) })
    }
}