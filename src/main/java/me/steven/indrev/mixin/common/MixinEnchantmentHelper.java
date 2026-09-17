package me.steven.indrev.mixin.common;

import me.steven.indrev.api.CustomEnchantmentProvider;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentHelper.class)
public class MixinEnchantmentHelper {
    @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
    private static void indrev_customEnchantProvider(Holder<Enchantment> enchantment, ItemInstance instance, CallbackInfoReturnable<Integer> cir) {
        if (instance instanceof ItemStack stack && stack.getItem() instanceof CustomEnchantmentProvider) {
            int level = ((CustomEnchantmentProvider) stack.getItem()).getLevel(enchantment.value(), stack);
            if (level > -1)
                cir.setReturnValue(level);
        }
    }
}
