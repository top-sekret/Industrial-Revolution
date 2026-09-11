package me.steven.indrev.mixin.common;

import me.steven.indrev.api.CustomEnchantmentProvider;
import me.steven.indrev.api.IRPlayerEntityExtension;
import me.steven.indrev.tools.modular.ArmorModule;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
    private static void indrev_customEnchantProvider(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof CustomEnchantmentProvider) {
            int level = ((CustomEnchantmentProvider) stack.getItem()).getLevel(enchantment, stack);
            if (level > -1)
                cir.setReturnValue(level);
        }
    }

    @Inject(method = "hasAquaAffinity", at = @At("HEAD"), cancellable = true)
    private static void indrev_waterAffinityChest(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        //specifically checks for water affinity on chestplate
        if (entity instanceof Player player
                && ArmorModule.WATER_AFFINITY.getLevel(player.getInventory().getArmor(EquipmentSlot.CHEST.getIndex())) > 0
                && entity instanceof IRPlayerEntityExtension ext
                && ext.isApplied(ArmorModule.WATER_AFFINITY)
        )
            cir.setReturnValue(true);
    }

    @Inject(method = "getDepthStrider", at = @At("HEAD"), cancellable = true)
    private static void indrev_waterAffinityLegs(LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        //specifically checks for water affinity on leggings
        if (entity instanceof Player player
                && ArmorModule.WATER_AFFINITY.getLevel(player.getInventory().getArmor(EquipmentSlot.LEGS.getIndex())) > 0
                && entity instanceof IRPlayerEntityExtension ext
                && ext.isApplied(ArmorModule.WATER_AFFINITY)
        )
            cir.setReturnValue(3);
    }
}
