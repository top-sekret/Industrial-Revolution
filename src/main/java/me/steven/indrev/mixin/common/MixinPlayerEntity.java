package me.steven.indrev.mixin.common;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import me.steven.indrev.api.IRPlayerEntityExtension;
import me.steven.indrev.items.energy.IREnergyItem;
import me.steven.indrev.items.energy.IRGamerAxeItem;
import me.steven.indrev.tools.modular.ArmorModule;
import me.steven.indrev.utils.EnergyutilsKt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import team.reborn.energy.api.EnergyStorage;

import java.util.Iterator;
import java.util.Map;

@Mixin(Player.class)
public abstract class MixinPlayerEntity extends LivingEntity implements IRPlayerEntityExtension {

    private boolean indrev_regenerating = false;
    private double indrev_shield = 0.0;
    private final Object2IntMap<ArmorModule> appliedEffects = new Object2IntOpenHashMap<>();

    protected MixinPlayerEntity(EntityType<? extends LivingEntity> entityType, Level world) {
        super(entityType, world);
    }

    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void indrev_checkEnergyTool(BlockState block, CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        Inventory inventory = player.getInventory();
        ItemStack itemStack = inventory.getSelectedItem();
        Item item = itemStack.getItem();
        EnergyStorage itemIo = EnergyutilsKt.energyOf(itemStack);
        if (itemIo != null && item instanceof IREnergyItem) {
            long amount = itemIo.getAmount();
            if (item instanceof IRGamerAxeItem) {
                Boolean active = itemStack.get(me.steven.indrev.components.IRDataComponents.INSTANCE.getGAMER_AXE_ACTIVE());
                if (active != null && !active) {
                    cir.setReturnValue(0.2F);
                    return;
                }
            }
            if (amount < 1) cir.setReturnValue(0.2F);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void indrev_writeShieldToPlayerTag(net.minecraft.world.level.storage.ValueOutput out, CallbackInfo ci) {
        out.putDouble("indrev:shield", indrev_shield);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void indrev_readShieldToPlayerTag(net.minecraft.world.level.storage.ValueInput in, CallbackInfo ci) {
        indrev_shield = in.getDoubleOr("indrev:shield", 0.0);
    }

    @Override
    public double getShieldDurability() {
        return indrev_shield;
    }

    @Override
    public void setShieldDurability(double shieldDurability) {
        this.indrev_shield = shieldDurability;
    }

    @Override
    public double getMaxShieldDurability() {
        double shield = 0.0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                shield += ArmorModule.PROTECTION.getLevel(getItemBySlot(slot)) * 25;
            }
        }
        return shield;
    }


    @Override
    public @NotNull Map<ArmorModule, Integer> getAppliedModules() {
        return appliedEffects;
    }

    @Override
    public boolean isApplied(@NotNull ArmorModule module) {
        return appliedEffects.containsKey(module);
    }

    @Override
    public void applyModule(@NotNull ArmorModule module, int level) {
        appliedEffects.put(module, level);
    }

    @Override
    public int getAppliedLevel(@NotNull ArmorModule module) {
        return appliedEffects.getOrDefault(module, 0);
    }

    @Override
    public void setRegenerating(boolean isRegenerating) {
        this.indrev_regenerating = isRegenerating;
    }

    @Override
    public boolean isRegenerating() {
        return indrev_regenerating;
    }
}
