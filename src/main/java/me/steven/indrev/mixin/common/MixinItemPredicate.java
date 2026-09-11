package me.steven.indrev.mixin.common;

import me.steven.indrev.api.CustomEnchantmentProvider;
import net.minecraft.advancements.critereon.EnchantmentPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemPredicate.class)
public class MixinItemPredicate {
    @Shadow @Final private EnchantmentPredicate[] enchantments;

    @Inject(
            method = "matches",
            slice = @Slice(
                    from = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/EnchantmentPredicate;containedIn(Ljava/util/Map;)Z")
            ),
            at = @At(value = "RETURN"),
            cancellable = true)
    private void indrev_customEnchantProvider(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof CustomEnchantmentProvider && enchantments.length > 0) {
            for (EnchantmentPredicate predicate : enchantments) {
                if (predicate.level != null && predicate.enchantment != null) {
                    int level = ((CustomEnchantmentProvider) stack.getItem()).getLevel(predicate.enchantment, stack);
                    if (level > -1 && predicate.level.matches(level)) cir.setReturnValue(true);
                }
            }
        }
    }
}
