package me.steven.indrev.recipes.machines

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import me.steven.indrev.components.CraftingComponent
import me.steven.indrev.recipes.machines.entries.InputEntry
import me.steven.indrev.recipes.machines.entries.OutputEntry
import me.steven.indrev.utils.IRFluidAmount
import me.steven.indrev.utils.IRFluidTank
import me.steven.indrev.utils.fromPacket
import me.steven.indrev.utils.toPacket
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemStackTemplate
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeSerializer

abstract class IRFluidRecipe : IRRecipe {
    abstract val fluidInput: Array<IRFluidAmount>
    abstract val fluidOutput: Array<IRFluidAmount>

    override fun matches(inv: List<ItemStack>, fluidVolume: List<IRFluidTank>): Boolean {
        return when {
            fluidInput.isNotEmpty() -> fluidVolume.isNotEmpty() && fluidInput.indices.all { index ->
                val vol = fluidVolume[index]
                vol.resource == fluidInput[index].resource && vol.amount >= fluidInput[index].amount() } && super.matches(inv, fluidVolume)
            else -> super.matches(inv, fluidVolume)
        }
    }

    override fun canStart(component: CraftingComponent<*>): Boolean {
        val fluidComponent = component.fluidComponent!!
        val outputTankVolume = fluidComponent.outputTanks
        if (fluidOutput.isNotEmpty() && fluidOutput.indices.any { index ->
                val vol = fluidComponent[outputTankVolume[index]]
                !vol.isEmpty && (vol.resource != fluidOutput[index].resource || vol.amount + fluidOutput[index].amount() > fluidComponent.limit)
            }
        )
            return false
        return super.canStart(component)
    }

    companion object {
        fun <T : IRFluidRecipe> irFluidRecipeSerializer(factory: (Array<InputEntry>, Array<OutputEntry>, Array<IRFluidAmount>, Array<IRFluidAmount>, Int) -> T): RecipeSerializer<T> =
            RecipeSerializer(
                RecordCodecBuilder.mapCodec { builder ->
                    builder.group(
                        IRRecipe.INPUT_ENTRY_CODEC.irArrayCodec().optionalFieldOf("ingredients", emptyArray()).forGetter { it.input },
                        Codec.INT.fieldOf("processTime").forGetter { it.ticks },
                        // optional: fluid-only recipes (e.g. electrolysis) have no item output
                        IRRecipe.OUTPUT_ENTRY_CODEC.irArrayCodec().optionalFieldOf("output", emptyArray()).forGetter { it.outputs },
                        FLUID_AMOUNT_CODEC.irArrayCodec().optionalFieldOf("fluidInput", emptyArray()).forGetter { it.fluidInput },
                        FLUID_AMOUNT_CODEC.irArrayCodec().optionalFieldOf("fluidOutput", emptyArray()).forGetter { it.fluidOutput }
                    ).apply(builder) { input, ticks, output, fluidInput, fluidOutput -> factory(input, output, fluidInput, fluidOutput, ticks) }
                },
                StreamCodec.of(
                    { buf, recipe ->
                        buf.writeVarInt(recipe.ticks)
                        buf.writeVarInt(recipe.fluidInput.size)
                        recipe.fluidInput.forEach { it.toPacket(buf) }
                        buf.writeVarInt(recipe.fluidOutput.size)
                        recipe.fluidOutput.forEach { it.toPacket(buf) }
                        buf.writeVarInt(recipe.input.size)
                        recipe.input.forEach { (ingredient, count) ->
                            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ingredient)
                            buf.writeVarInt(count)
                        }
                        buf.writeVarInt(recipe.outputs.size)
                        recipe.outputs.forEach { entry ->
                            ItemStackTemplate.STREAM_CODEC.encode(buf, entry.template)
                            buf.writeDouble(entry.chance)
                        }
                    },
                    { buf ->
                        val ticks = buf.readVarInt()
                        val inputFluidsSize = buf.readVarInt()
                        val inputFluids = Array(inputFluidsSize) { fromPacket(buf) }
                        val outputFluidsSize = buf.readVarInt()
                        val outputFluids = Array(outputFluidsSize) { fromPacket(buf) }
                        val size = buf.readVarInt()
                        val ingredients = Array(size) {
                            InputEntry(Ingredient.CONTENTS_STREAM_CODEC.decode(buf), buf.readVarInt())
                        }
                        val outputSize = buf.readVarInt()
                        val output = Array(outputSize) {
                            OutputEntry(ItemStackTemplate.STREAM_CODEC.decode(buf), buf.readDouble())
                        }
                        factory(ingredients, output, inputFluids, outputFluids, ticks)
                    }
                )
            )

        // 26.x: FluidVariant.CODEC now expects a nested holder object; keep the simple
        // {"fluid": "<id>", "amount": N} JSON shape by decoding the fluid name directly.
        val FLUID_AMOUNT_CODEC: Codec<ResourceAmount<FluidVariant>> = RecordCodecBuilder.create { i ->
            i.group(
                BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter { it.resource().getFluid() },
                Codec.LONG.fieldOf("amount").forGetter { it.amount() }
            ).apply(i) { fluid, amount -> ResourceAmount(FluidVariant.of(fluid), amount) }
        }
    }
}
