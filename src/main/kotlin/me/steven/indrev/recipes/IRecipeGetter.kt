package me.steven.indrev.recipes

import me.steven.indrev.utils.IRFluidTank
import me.steven.indrev.utils.asMutableList
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.server.level.ServerLevel

interface IRecipeGetter<T : Recipe<Container>>  {
    fun getMatchingRecipe(world: ServerLevel, itemStack: ItemStack): Collection<T>

    fun getMatchingRecipe(world: ServerLevel, fluidInput: FluidVariant): Collection<T>

    fun getMatchingRecipe(world: ServerLevel, stacks: List<ItemStack>, fluids: List<IRFluidTank>): Collection<T> {
        return when {
            stacks.isEmpty() && fluids.isEmpty() -> emptyList()
            stacks.isEmpty() -> fluids.flatMap { getMatchingRecipe(world, it.resource) }
            fluids.isEmpty() -> stacks.flatMap { getMatchingRecipe(world, it) }
            else -> stacks.flatMap { getMatchingRecipe(world, it) }.asMutableList().also { results ->
                results.addAll(fluids.flatMap { getMatchingRecipe(world, it.resource) })
            }
        }
    }
}