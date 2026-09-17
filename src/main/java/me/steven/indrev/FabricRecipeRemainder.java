package me.steven.indrev;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public interface FabricRecipeRemainder {
    @Nullable
    ItemStack getRemainder(ItemStack stack, @Nullable Player playerEntity);
}
