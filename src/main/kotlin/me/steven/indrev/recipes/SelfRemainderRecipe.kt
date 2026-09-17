package me.steven.indrev.recipes

import com.mojang.serialization.Codec
import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import me.steven.indrev.FabricRecipeRemainder
import me.steven.indrev.utils.identifier
import net.minecraft.core.NonNullList
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.crafting.CraftingBookCategory
import net.minecraft.world.item.crafting.CraftingInput
import net.minecraft.world.item.crafting.CraftingRecipe
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.NormalCraftingRecipe
import net.minecraft.world.item.crafting.PlacementInfo
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.level.Level

class SelfRemainderRecipe(
    commonInfo: Recipe.CommonInfo,
    bookInfo: CraftingRecipe.CraftingBookInfo,
    private val result: ItemStackTemplate,
    private val ingredients: List<Ingredient>
) : NormalCraftingRecipe(commonInfo, bookInfo) {

    override fun matches(input: CraftingInput, level: Level): Boolean {
        if (input.ingredientCount() != ingredients.size) return false
        return if (input.size() == 1 && ingredients.size == 1) ingredients.first().test(input.getItem(0))
        else input.stackedContents().canCraft(this, null)
    }

    override fun assemble(input: CraftingInput): ItemStack = result.create()

    override fun getRemainingItems(input: CraftingInput): NonNullList<ItemStack> {
        val defaultedList = NonNullList.withSize(input.size(), ItemStack.EMPTY)
        for (i in 0 until input.size()) {
            val invStack = input.getItem(i)
            if (invStack.item is FabricRecipeRemainder) {
                defaultedList[i] = (invStack.item as FabricRecipeRemainder).getRemainder(invStack.copy(), null) ?: ItemStack.EMPTY
            }
        }
        return defaultedList
    }

    override fun createPlacementInfo(): PlacementInfo = PlacementInfo.create(ingredients)

    override fun getSerializer(): RecipeSerializer<SelfRemainderRecipe> = SERIALIZER

    companion object {
        val IDENTIFIER = identifier("selfremainder")

        private val MAP_CODEC: MapCodec<SelfRemainderRecipe> = RecordCodecBuilder.mapCodec { i ->
            i.group(
                Codec.BOOL.optionalFieldOf("show_notification", true).forGetter { it.showNotification() },
                CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter { it.category() },
                Codec.STRING.optionalFieldOf("group", "").forGetter { it.group() },
                ItemStackTemplate.CODEC.fieldOf("result").forGetter { it.result },
                Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter { it.ingredients }
            ).apply(i) { showNotification, category, group, result, ingredients ->
                SelfRemainderRecipe(Recipe.CommonInfo(showNotification), CraftingRecipe.CraftingBookInfo(category, group), result, ingredients)
            }
        }

        private val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, SelfRemainderRecipe> = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, { r: SelfRemainderRecipe -> Recipe.CommonInfo(r.showNotification()) },
            CraftingRecipe.CraftingBookInfo.STREAM_CODEC, { r -> CraftingRecipe.CraftingBookInfo(r.category(), r.group()) },
            ItemStackTemplate.STREAM_CODEC, { it.result },
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), { it.ingredients },
            { commonInfo, bookInfo, result, ingredients -> SelfRemainderRecipe(commonInfo, bookInfo, result, ingredients) }
        )

        val SERIALIZER = RecipeSerializer(MAP_CODEC, STREAM_CODEC)
    }
}
