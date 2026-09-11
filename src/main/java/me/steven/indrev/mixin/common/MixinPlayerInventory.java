package me.steven.indrev.mixin.common;

import me.steven.indrev.items.armor.JetpackHandler;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
public abstract class MixinPlayerInventory {
    @Shadow public abstract ItemStack getArmor(int slot);

    @Shadow @Final public Player player;

    @Inject(method = "tick", at = @At("TAIL"))
    private void indrev_tickJetpack(CallbackInfo ci) {
        ItemStack armorStack = getArmor(EquipmentSlot.CHEST.getIndex());
        if (armorStack.getItem() instanceof JetpackHandler handler && handler.isUsable(armorStack)) {
            handler.tickJetpack(armorStack, player);
        }
    }
}
