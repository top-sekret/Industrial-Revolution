package me.steven.indrev.mixin.common;

import me.steven.indrev.components.CraftingComponent;
import me.steven.indrev.recipes.machines.IRRecipe;
import me.steven.indrev.recipes.machines.entries.InputEntry;
import me.steven.indrev.recipes.machines.entries.OutputEntry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractCookingRecipe.class)
public abstract class MixinAbstractCookingRecipe implements IRRecipe {

    @Shadow protected abstract int cookingTime();

    private InputEntry[] indrev_inputEntries;

    // 26.x: result()/input() moved to SingleItemRecipe and can no longer be shadowed here,
    // so the template is captured from the constructor for later use.
    private ItemStackTemplate indrev_result;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void indrev_init(Recipe.CommonInfo commonInfo, AbstractCookingRecipe.CookingBookInfo bookInfo, Ingredient input, ItemStackTemplate result, float experience, int cookingTime, CallbackInfo ci) {
        this.indrev_inputEntries = new InputEntry[] { new InputEntry(input, 1) };
        this.indrev_result = result;
    }

    @NotNull
    @Override
    public InputEntry[] getInput() {
        return indrev_inputEntries;
    }

    // 26.x: keep the output as a lazy template — recipes are built during registry load,
    // before data components are bound, so no ItemStack may be created here.
    @NotNull
    @Override
    public OutputEntry[] getOutputs() {
        return new OutputEntry[] { new OutputEntry(indrev_result, 1d) };
    }

    @Override
    public int getTicks() {
        return cookingTime();
    }

    @Override
    public boolean canStart(@NotNull CraftingComponent<?> component) {
        ItemStack stack = indrev_result.create();
        return component.fits(stack);
    }
}
