package me.steven.indrev.recipes.machines

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import me.steven.indrev.components.CraftingComponent
import me.steven.indrev.recipes.machines.entries.InputEntry
import me.steven.indrev.recipes.machines.entries.OutputEntry
import me.steven.indrev.utils.IRFluidTank
import me.steven.indrev.utils.asMutableList
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.Registry
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.core.NonNullList
import net.minecraft.util.RandomSource
import net.minecraft.world.level.Level

interface IRRecipe : Recipe<Container> {
    val identifier: ResourceLocation
    val input: Array<InputEntry>
    val outputs: Array<OutputEntry>
    val ticks: Int

    override fun getId(): ResourceLocation = identifier

    @Deprecated("Unsupported method for Industrial Revolution's recipes", replaceWith = ReplaceWith("craft(Random)"), DeprecationLevel.ERROR)
    override fun assemble(inv: Container?, registryManager: RegistryAccess?): ItemStack = throw IllegalArgumentException("Unsupported method for Industrial Revolution's recipes")
    @Deprecated("Unsupported method for Industrial Revolution's recipes", replaceWith = ReplaceWith("output"), DeprecationLevel.ERROR)
    override fun getResultItem(registryManager: RegistryAccess?): ItemStack = outputs.firstOrNull()?.stack ?: ItemStack.EMPTY
    @Deprecated("Unsupported method for Industrial Revolution's recipes", replaceWith = ReplaceWith("input"), DeprecationLevel.ERROR)
    override fun getIngredients(): NonNullList<Ingredient> = NonNullList.create()
    @Deprecated("Unsupported method for Industrial Revolution's recipes", replaceWith = ReplaceWith("matches(Inventory, FluidVolume?)"), DeprecationLevel.ERROR)
    override fun matches(inv: Container?, world: Level?): Boolean = throw IllegalArgumentException("Unsupported method for Industrial Revolution's recipes")

    override fun getType(): IRRecipeType<*>

    fun canStart(component: CraftingComponent<*>): Boolean {
        return component.outputSlots!!.isEmpty() || outputs.all { component.fits(it.stack) }
    }

    override fun isIncomplete(): Boolean {
        return input.isEmpty() || input.any { entry -> entry.ingredient.items.isEmpty() }
    }

    override fun isSpecial(): Boolean = true

    fun craft(random: RandomSource?): List<ItemStack> {
        val produced = ArrayList<ItemStack>(outputs.size)
        outputs.forEach { (stack, chance) ->
            if (chance >= 1.0 || random != null && random.nextDouble() > chance) produced.add(stack.copy())
        }
        return produced
    }

    fun matches(inv: List<ItemStack>, fluidVolume: List<IRFluidTank>): Boolean {
        if (inv.isEmpty()) return true
        else if (inv.size == 1 && input.size == 1) return matches(inv.first(), fluidVolume)
        val remainder = input.map { it.copy() }.asMutableList()
        for (stack in inv) {
            val result = remainder.firstOrNull { (ingredient, count) -> ingredient.test(stack) && stack.count >= count } ?: continue
            result.count -= stack.count
            if (result.count <= 0) remainder.remove(result)
        }
        return remainder.isEmpty()
    }

    fun matches(stack: ItemStack, fluidVolume: List<IRFluidTank>): Boolean {
        assert(input.size == 1)
        val (ingredient, count) = input.first()
        if (ingredient.test(stack) && stack.count >= count) return true
        return false
    }

    open class IRRecipeSerializer<T : IRRecipe>(private val factory: (ResourceLocation, Array<InputEntry>, Array<OutputEntry>, Int) -> T) : RecipeSerializer<T> {
        override fun fromJson(id: ResourceLocation, json: JsonObject): T {
            val ingredients = ingredientsFromElement(json["ingredients"])
            val ticks = json.get("processTime").asInt
            val output = itemStacksFromElement(json["output"])
            return factory(id, ingredients, output, ticks)
        }

        override fun fromNetwork(id: ResourceLocation, buf: FriendlyByteBuf): T {
            val size = buf.readInt()
            val ingredients = mutableListOf<InputEntry>()
            (0 until size).forEach { _ ->
                val ingredient = Ingredient.fromNetwork(buf)
                val count = buf.readInt()
                ingredients.add(InputEntry(ingredient, count))
            }
            val ticks = buf.readInt()
            val outputSize = buf.readInt()
            val output = mutableListOf<OutputEntry>()
            (0 until outputSize).forEach { _ ->
                val stack = buf.readItem()
                val chance = buf.readDouble()
                output.add(OutputEntry(stack, chance))
            }
            return factory(id, ingredients.toTypedArray(), output.toTypedArray(), ticks)
        }

        override fun toNetwork(buf: FriendlyByteBuf, recipe: T) {
            buf.writeInt(recipe.input.size)
            recipe.input.forEach { (ingredient, count) ->
                ingredient.toNetwork(buf)
                buf.writeInt(count)
            }
            buf.writeInt(recipe.ticks)
            buf.writeInt(recipe.outputs.size)
            recipe.outputs.forEach { (stack, chance) ->
                buf.writeItem(stack)
                buf.writeDouble(chance)
            }
        }
    }

    companion object {

        fun ingredientsFromElement(jsonElement: JsonElement?): Array<InputEntry> {
            return when (jsonElement) {
                is JsonArray ->
                    jsonElement.map { ingredientFromJson(it.asJsonObject) }.toTypedArray()
                is JsonObject ->
                    arrayOf(ingredientFromJson(jsonElement))
                null -> return emptyArray()
                else -> throw IllegalArgumentException("expected json object or array at 'ingredients', received $jsonElement")
            }
        }

        fun itemStacksFromElement(jsonElement: JsonElement?): Array<OutputEntry> {
            return when (jsonElement) {
                is JsonArray ->
                    jsonElement.map { itemStackFromJson(it.asJsonObject)!! }.sortedByDescending { it.chance }.toTypedArray()
                is JsonObject ->
                    listOf(itemStackFromJson(jsonElement) ?: return emptyArray()).toTypedArray()
                null -> return emptyArray()
                else -> throw IllegalArgumentException("expected json object or array at 'ingredients', received $jsonElement")
            }
        }

        fun ingredientFromJson(json: JsonObject): InputEntry {
            val ing = Ingredient.fromJson(json)
            val count = GsonHelper.getAsInt(json, "count", 1)
            return InputEntry(ing, count)
        }

        fun itemStackFromJson(json: JsonObject): OutputEntry? {
            val itemId = json.get("item").asString
            if (itemId == "empty") return null
            val item = BuiltInRegistries.ITEM.get(ResourceLocation(itemId))
            val output = ItemStack { item }
            if (output.isEmpty) println("empty $itemId")
            output.count = GsonHelper.getAsInt(json, "count", 1)
            val chance = GsonHelper.getAsFloat(json, "chance", 1f).toDouble()
            return OutputEntry(output, chance)
        }
    }
}