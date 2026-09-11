package me.steven.indrev.recipes

import com.google.gson.JsonObject
import me.steven.indrev.FabricRecipeRemainder
import me.steven.indrev.utils.identifier
import net.minecraft.world.inventory.TransientCraftingContainer
import net.minecraft.world.inventory.CraftingContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.ShapelessRecipe
import net.minecraft.world.item.crafting.CraftingBookCategory
import net.minecraft.core.RegistryAccess
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.core.NonNullList

class SelfRemainderRecipe(id: ResourceLocation, group: String, output: ItemStack, ingredients: NonNullList<Ingredient>) :
    ShapelessRecipe(id, group, CraftingBookCategory.MISC, output, ingredients) {

    override fun assemble(
        recipeInputInventory: CraftingContainer?,
        dynamicRegistryManager: RegistryAccess?
    ): ItemStack {
        return getResultItem(dynamicRegistryManager).copy()
    }

    override fun getRemainingItems(input: CraftingContainer): NonNullList<ItemStack> {
        val defaultedList = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY)
        for (i in 0 until input.getContainerSize()) {
            val invStack: ItemStack = input.getItem(i)
            if (invStack.item is FabricRecipeRemainder) {
                val remainder =
                    (invStack.item as FabricRecipeRemainder).getRemainder(invStack.copy(), input, null)
                defaultedList[i] = remainder
            }
        }
        return defaultedList
    }

    override fun getSerializer(): RecipeSerializer<*> = SERIALIZER

    companion object {
        val IDENTIFIER = identifier("selfremainder")
        val SERIALIZER = Serializer()

        class Serializer : ShapelessRecipe.Serializer() {
            override fun fromJson(identifier: ResourceLocation, jsonObject: JsonObject): SelfRemainderRecipe {
                val shaped = super.fromJson(identifier, jsonObject)!!
                val group = GsonHelper.getAsString(jsonObject, "group", "")
                return SelfRemainderRecipe(shaped.id, group!!, shaped.getResultItem(null), shaped.ingredients)
            }

            override fun fromNetwork(identifier: ResourceLocation?, packetByteBuf: FriendlyByteBuf?): SelfRemainderRecipe {
                val shaped = super.fromNetwork(identifier, packetByteBuf)
                return SelfRemainderRecipe(shaped.id, shaped.group, shaped.getResultItem(null), shaped.ingredients)
            }
        }
    }
}