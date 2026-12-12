package me.steven.indrev.recipes.machines

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.mojang.serialization.Codec
import com.mojang.serialization.JsonOps
import com.mojang.serialization.codecs.RecordCodecBuilder
import me.steven.indrev.components.CraftingComponent
import me.steven.indrev.recipes.machines.entries.InputEntry
import me.steven.indrev.recipes.machines.entries.OutputEntry
import me.steven.indrev.utils.IRFluidTank
import me.steven.indrev.utils.asMutableList
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.util.ExtraCodecs
import net.minecraft.core.component.DataComponentPatch
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.PlacementInfo
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeBookCategory
import net.minecraft.world.item.crafting.RecipeBookCategories
import net.minecraft.world.item.crafting.RecipeInput
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.util.GsonHelper
import net.minecraft.util.RandomSource
import net.minecraft.world.level.Level

// inline reified so toTypedArray() produces a properly typed array — a plain generic
// version erases to Object[] and throws ClassCastException when the codec is decoded.
inline fun <reified T> Codec<T>.irArrayCodec(): Codec<Array<T>> =
    Codec.list(this).xmap(
        { list -> list.toTypedArray() },
        { it.toList() }
    )

interface IRRecipe : Recipe<RecipeInput> {
    /** Identifier of this recipe's type, used as a stable stand-in for the per-holder recipe id. */
    val id: Identifier
        // 26.2: vanilla cooking recipes (AbstractCookingRecipe adapted via MixinAbstractCookingRecipe,
        // e.g. the electric furnace's smelting/blasting/smoking) carry vanilla RecipeTypes, so the
        // cast must fall back to their registry key (minecraft:smelting etc.) instead of crashing.
        get() = (getType() as? IRRecipeType<*>)?.id
            ?: BuiltInRegistries.RECIPE_TYPE.getKey(getType())
            ?: Identifier.withDefaultNamespace("unknown")

    val input: Array<InputEntry>
    val outputs: Array<OutputEntry>
    val ticks: Int

    @Deprecated("Unsupported method for Industrial Revolution's recipes", replaceWith = ReplaceWith("craft(Random)"), DeprecationLevel.ERROR)
    override fun assemble(input: RecipeInput): ItemStack = throw IllegalArgumentException("Unsupported method for Industrial Revolution's recipes")

    @Deprecated("Unsupported method for Industrial Revolution's recipes", replaceWith = ReplaceWith("matches(Inventory, FluidVolume?)"), DeprecationLevel.ERROR)
    override fun matches(input: RecipeInput, level: Level): Boolean = throw IllegalArgumentException("Unsupported method for Industrial Revolution's recipes")

    override fun isSpecial(): Boolean = true

    override fun showNotification(): Boolean = false

    override fun group(): String = ""

    override fun placementInfo(): PlacementInfo = PlacementInfo.NOT_PLACEABLE

    override fun recipeBookCategory(): RecipeBookCategory = RecipeBookCategories.CRAFTING_MISC

    fun canStart(component: CraftingComponent<*>): Boolean {
        return component.outputSlots!!.isEmpty() || outputs.all { component.fits(it.stack) }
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

    fun craft(random: RandomSource?): List<ItemStack> {
        val produced = ArrayList<ItemStack>(outputs.size)
        outputs.forEach { entry ->
            // chance = probability OF producing (recipe json "chance": 0.8 -> 80%); the old
            // "> chance" comparison produced with probability 1 - chance
            if (entry.chance >= 1.0 || random != null && random.nextDouble() < entry.chance) produced.add(entry.stack.copy())
        }
        return produced
    }

    companion object {
        fun <T : IRRecipe> irRecipeSerializer(factory: (Array<InputEntry>, Array<OutputEntry>, Int) -> T): RecipeSerializer<T> =
            RecipeSerializer(
                RecordCodecBuilder.mapCodec { builder ->
                    builder.group(
                        INPUT_ENTRY_CODEC.irArrayCodec().optionalFieldOf("ingredients", emptyArray()).forGetter { it.input },
                        Codec.INT.fieldOf("processTime").forGetter { it.ticks },
                        // optional: fluid-only recipes (e.g. electrolysis) have no item output
                        OUTPUT_ENTRY_CODEC.irArrayCodec().optionalFieldOf("output", emptyArray()).forGetter { it.outputs }
                    ).apply(builder) { input, ticks, output -> factory(input, output, ticks) }
                },
                StreamCodec.of(
                    { buf, recipe ->
                        buf.writeVarInt(recipe.input.size)
                        recipe.input.forEach { (ingredient, count) ->
                            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ingredient)
                            buf.writeVarInt(count)
                        }
                        buf.writeVarInt(recipe.ticks)
                        buf.writeVarInt(recipe.outputs.size)
                        recipe.outputs.forEach { entry ->
                            ItemStackTemplate.STREAM_CODEC.encode(buf, entry.template)
                            buf.writeDouble(entry.chance)
                        }
                    },
                    { buf ->
                        val size = buf.readVarInt()
                        val ingredients = Array(size) {
                            InputEntry(Ingredient.CONTENTS_STREAM_CODEC.decode(buf), buf.readVarInt())
                        }
                        val ticks = buf.readVarInt()
                        val outputSize = buf.readVarInt()
                        val output = Array(outputSize) {
                            OutputEntry(ItemStackTemplate.STREAM_CODEC.decode(buf), buf.readDouble())
                        }
                        factory(ingredients, output, ticks)
                    }
                )
            )

        val INPUT_ENTRY_CODEC: Codec<InputEntry> = RecordCodecBuilder.create { i ->
            i.group(
                Ingredient.CODEC.fieldOf("ingredient").forGetter { it.ingredient },
                Codec.INT.optionalFieldOf("count", 1).forGetter { it.count }
            ).apply(i) { ingredient, count -> InputEntry(ingredient, count) }
        }

        // 26.x: keep the output as a lazy template — ItemStack construction during registry
        // load fails with "Components not bound yet"
        val OUTPUT_ENTRY_CODEC: Codec<OutputEntry> = RecordCodecBuilder.create { i ->
            i.group(
                Item.CODEC.fieldOf("item").forGetter { it.template.item() },
                ExtraCodecs.intRange(1, 99).optionalFieldOf("count", 1).forGetter { it.template.count() },
                Codec.DOUBLE.optionalFieldOf("chance", 1.0).forGetter { it.chance }
            ).apply(i) { item, count, chance ->
                OutputEntry(ItemStackTemplate(item, count, DataComponentPatch.EMPTY), chance)
            }
        }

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
            val ing = Ingredient.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow()
            val count = GsonHelper.getAsInt(json, "count", 1)
            return InputEntry(ing, count)
        }

        fun itemStackFromJson(json: JsonObject): OutputEntry? {
            val itemId = json.get("item").asString
            if (itemId == "empty") return null
            val item = BuiltInRegistries.ITEM.get(Identifier.parse(itemId)).orElseThrow()
            val count = GsonHelper.getAsInt(json, "count", 1)
            val chance = GsonHelper.getAsFloat(json, "chance", 1f).toDouble()
            return OutputEntry(ItemStackTemplate(item, count, DataComponentPatch.EMPTY), chance)
        }
    }
}
