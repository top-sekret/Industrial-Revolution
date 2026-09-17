package me.steven.indrev.compat.rei.plugins

import com.mojang.serialization.codecs.RecordCodecBuilder
import me.shedaniel.rei.api.common.category.CategoryIdentifier
import me.shedaniel.rei.api.common.display.Display
import me.shedaniel.rei.api.common.display.DisplaySerializer
import me.shedaniel.rei.api.common.entry.EntryIngredient
import me.shedaniel.rei.api.common.util.EntryIngredients
import me.shedaniel.rei.api.common.util.EntryStacks
import me.steven.indrev.recipes.machines.IRFluidRecipe
import me.steven.indrev.recipes.machines.IRRecipe
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import java.util.*

open class IRMachinePlugin(
    private val inputs: List<EntryIngredient>,
    private val outputs: List<EntryIngredient>,
    private val categoryId: Identifier,
    private val location: Identifier,
    val recipe: IRRecipe? = null
) : Display {

    constructor(recipe: IRRecipe) : this(
        getInputs(recipe),
        getOutputs(recipe),
        recipe.id,
        recipe.id,
        recipe
    )

    override fun getInputEntries(): List<EntryIngredient> = inputs

    override fun getOutputEntries(): List<EntryIngredient> = outputs

    override fun getCategoryIdentifier(): CategoryIdentifier<*> {
        return CategoryIdentifier.of<IRMachinePlugin>(categoryId)
    }

    override fun getDisplayLocation(): Optional<Identifier> {
        return Optional.of(location)
    }

    override fun getSerializer(): DisplaySerializer<out IRMachinePlugin> = SERIALIZER

    companion object {
        private val IDENTIFIER_STREAM_CODEC: StreamCodec<io.netty.buffer.ByteBuf, Identifier> =
            ByteBufCodecs.STRING_UTF8.map({ Identifier.parse(it) }, { obj: Identifier -> obj.toString() })

        val SERIALIZER: DisplaySerializer<IRMachinePlugin> = DisplaySerializer.of(
            RecordCodecBuilder.mapCodec { i ->
                i.group(
                    EntryIngredient.codec().listOf().fieldOf("inputs").forGetter { it.inputs },
                    EntryIngredient.codec().listOf().fieldOf("outputs").forGetter { it.outputs },
                    Identifier.CODEC.fieldOf("category").forGetter { it.categoryId },
                    Identifier.CODEC.fieldOf("location").forGetter { it.location }
                ).apply(i) { inputs, outputs, category, location ->
                    IRMachinePlugin(inputs, outputs, category, location)
                }
            },
            StreamCodec.composite(
                IDENTIFIER_STREAM_CODEC, { it.categoryId },
                IDENTIFIER_STREAM_CODEC, { it.location },
                { category: Identifier, location: Identifier -> IRMachinePlugin(emptyList(), emptyList(), category, location) }
            )
        )

        fun getInputs(recipe: IRRecipe): List<EntryIngredient> {
            val list = mutableListOf<EntryIngredient>()
            if (recipe is IRFluidRecipe) {
                val fluidInput = recipe.fluidInput
                //TODO properly support multiple inputs
                if (fluidInput.isNotEmpty())
                    list.addAll(mutableListOf(EntryIngredients.of(fluidInput[0].resource.fluid, 81000)))
            }
            list.addAll(recipe.input.map { (ingredient, count) ->
                val builder = EntryIngredient.builder()
                ingredient.items().forEach { holder -> builder.add(EntryStacks.of(ItemStack(holder.value(), count))) }
                builder.build()
            })
            return list
        }

        fun getOutputs(recipe: IRRecipe): List<EntryIngredient> {
            val list = mutableListOf<EntryIngredient>()
            list.addAll(recipe.outputs.map { (stack, _) -> EntryIngredients.of(stack) }.toMutableList())
            if (recipe is IRFluidRecipe) {
                val fluidOutput = recipe.fluidOutput

                //TODO properly support multiple outputs
                if (fluidOutput.isNotEmpty())
                    list.add(EntryIngredients.of(fluidOutput[0].resource.fluid, 81000))
            }

            return list
        }
    }
}
