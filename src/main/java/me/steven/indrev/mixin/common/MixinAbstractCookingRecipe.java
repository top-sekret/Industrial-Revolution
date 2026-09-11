package me.steven.indrev.mixin.common;

import me.steven.indrev.components.CraftingComponent;
import me.steven.indrev.recipes.machines.IRRecipe;
import me.steven.indrev.recipes.machines.entries.InputEntry;
import me.steven.indrev.recipes.machines.entries.OutputEntry;
import me.steven.indrev.utils.IRFluidTank;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.List;

@Mixin(AbstractCookingRecipe.class)
public abstract class MixinAbstractCookingRecipe implements IRRecipe {

    @Shadow @Final protected ResourceLocation id;

    @Shadow @Final protected int cookingTime;

    @Shadow @Final protected ItemStack result;

    @Shadow @Final protected Ingredient ingredient;

    private InputEntry[] indrev_inputEntries;

    private OutputEntry[] indrev_outputEntries;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void a(RecipeType type, ResourceLocation id, String group, CookingBookCategory category, Ingredient input, ItemStack output, float experience, int cookTime, CallbackInfo ci) {
        this.indrev_inputEntries = new InputEntry[] { new InputEntry(input, 1) };
        this.indrev_outputEntries = new OutputEntry[] { new OutputEntry(output, 1d) };
    }

    @NotNull
    @Override
    public ResourceLocation getIdentifier() {
        return id;
    }

    @NotNull
    @Override
    public InputEntry @NotNull [] getInput() {
        return indrev_inputEntries;
    }

    @NotNull
    @Override
    public OutputEntry @NotNull [] getOutputs() {
        return indrev_outputEntries;
    }

    @Override
    public int getTicks() {
        return cookingTime;
    }

    @Override
    public boolean matches(@NotNull List<ItemStack> inv, @NotNull List<IRFluidTank> fluidVolume) {
        return this.ingredient.test(inv.get(0));
    }

    @NotNull
    @Override
    public List<ItemStack> craft(RandomSource random) {
        return Collections.singletonList(result.copy());
    }

    @NotNull
    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean isSpecial() {
        return false;
    }

    @NotNull
    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> defaultedList = NonNullList.create();
        defaultedList.add(this.ingredient);
        return defaultedList;
    }

    @Override
    public boolean isIncomplete() {
        NonNullList<Ingredient> defaultedList = this.getIngredients();
        return defaultedList.isEmpty() || defaultedList.stream().anyMatch((ingredient) -> ingredient.getItems().length == 0);
    }

    @Override
    public boolean canStart(@NotNull CraftingComponent<?> component) {
        return component.fits(result);
    }
}
