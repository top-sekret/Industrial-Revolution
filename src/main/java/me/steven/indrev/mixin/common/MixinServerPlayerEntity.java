package me.steven.indrev.mixin.common;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import me.steven.indrev.api.IRServerPlayerEntityExtension;
import me.steven.indrev.items.armor.IRModularArmorItem;
import me.steven.indrev.items.energy.IRPortableChargerItem;
import me.steven.indrev.packets.client.SyncAppliedModulesPacket;
import me.steven.indrev.tools.modular.ArmorModule;
import me.steven.indrev.utils.AccessorextensionsKt;
import me.steven.indrev.utils.EnergyutilsKt;
import me.steven.indrev.utils.HelperextensionsKt;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayerEntity extends Player implements IRServerPlayerEntityExtension {

    public MixinServerPlayerEntity(Level world, GameProfile gameProfile) {
        super(world, gameProfile);
    }

    @Shadow public abstract boolean isInvulnerableTo(net.minecraft.server.level.ServerLevel world, DamageSource damageSource);

    private int ticks = 0;
    private int lastDamageTick = 0;
    private float lastDmg = 0f;
    private double lastShield = 0.0;
    private final Object2IntMap<ArmorModule> oldAppliedModules = new Object2IntOpenHashMap<>();

    private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> indrev_lastDimension = null;

    @Inject(method = "tick", at = @At("TAIL"))
    private void indrev_applyEffects(CallbackInfo ci) {
        ticks++;

        if (indrev_lastDimension == null) {
            indrev_lastDimension = level().dimension();
        } else if (indrev_lastDimension != level().dimension()) {
            indrev_lastDimension = level().dimension();
            indrev_sync();
        }

        if (ticks % 15 == 0) {
            applyArmorEffects();
        }
        indrev_tickMagnet();
        setShieldDurability(Math.min(getShieldDurability(), getMaxShieldDurability()));
    }

    @ModifyVariable(method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z", at = @At("HEAD"), argsOnly = true)
    private float indrev_absorbDamage(float amount, ServerLevel serverLevel, DamageSource source, float f) {
        final float initial = amount;
        if (isInvulnerableTo((net.minecraft.server.level.ServerLevel) level(), source)) return amount;
        if (lastDamageTick + 10 > ticks) {
            if (amount <= lastDmg)
                return 0f;
            amount = amount - lastDmg;
        }
        lastDamageTick = ticks;
        lastDmg = initial;
        if (shouldApplyToShield(source)) {
            float leftover = (float) applyDamageToShield(amount);
            if (amount > leftover)
                level().playSound(null, this, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1f, 0.0001f);
            return leftover;
        } else
            return amount;
    }

    private boolean shouldApplyToShield(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FALL)) return isApplied(ArmorModule.FEATHER_FALLING);
        else if (source.is(DamageTypeTags.IS_FIRE)) return isApplied(ArmorModule.FIRE_RESISTANCE);
        else return !source.is(DamageTypes.STARVE )&& !source.is(DamageTypeTags.IS_DROWNING);
    }

    private void applyArmorEffects() {
        ServerPlayer player = (ServerPlayer) (Object) this;
        Inventory inventory = player.getInventory();
        getAppliedModules().clear();

        for (int i = 0; i < 4; i++) {
            int cSlot = 36+i;
            ItemStack itemStack = inventory.getItem(cSlot);
            if (itemStack.getItem() instanceof IRModularArmorItem) {
                List<ArmorModule> modules = ((IRModularArmorItem) itemStack.getItem()).getInstalled(itemStack);
                for (ArmorModule module : modules) {
                    int level = module.getLevel(itemStack);
                    if (level <= 0) continue;
                    switch (module) {
                        case SPEED:
                        case BREATHING:
                        case JUMP_BOOST:
                        case NIGHT_VISION:
                        case FIRE_RESISTANCE:
                        case PIGLIN_TRICKER:
                        case FEATHER_FALLING:
                        case WATER_AFFINITY:
                            if (EnergyutilsKt.extract(inventory, cSlot, 20))
                                applyModule(module, level);
                            break;
                        case AUTO_FEEDER:
                            FoodData hunger = player.getFoodData();
                            if (hunger.needsFood()) {
                                for (int slot = 0; slot <= inventory.getContainerSize(); slot++) {
                                    ItemStack stack = inventory.getItem(slot);
                                    FoodProperties food = stack.get(net.minecraft.core.component.DataComponents.FOOD);
                                    if (food != null && !food.canAlwaysEat() && food.nutrition() <= 20 - hunger.getFoodLevel() && EnergyutilsKt.extract(inventory, cSlot, 30)) {
                                        hunger.eat(food);
                                        stack.shrink(1);
                                    }
                                    if (!foodData.needsFood()) break;
                                }
                            }
                            break;
                        case CHARGER:
                                IRPortableChargerItem.Companion.chargeItemsInInv(cSlot, player.getInventory());
                            break;
                        case SOLAR_PANEL:
                            if (level().isBrightOutside() && level().canSeeSky(player.blockPosition().above(2))) {
                                for (int x = 0; x < 4; x++) {
                                    EnergyutilsKt.insert(inventory, cSlot - x, 75L * level);
                                }
                            }
                            break;
                        case PROTECTION:
                            if (ticks - 120 > lastDamageTick && getShieldDurability() < getMaxShieldDurability() && EnergyutilsKt.extract(inventory, cSlot, 30)) {
                                regenerateShield();
                            }
                            break;
                        default:
                            break;
                    }
                }
            }
        }
    }

    private void indrev_tickMagnet() {
        ServerPlayer player = (ServerPlayer) (Object) this;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < 4; i++) {
            ItemStack itemStack = inventory.getItem(36 + i);
            if (itemStack.getItem() instanceof IRModularArmorItem) {
                int level = ArmorModule.MAGNET.getLevel(itemStack);
                if (level > 0) {
                    Vec3 blockCenter = HelperextensionsKt.toVec3d(blockPosition()).add(0.5, 0.5, 0.5);
                    AABB area = new AABB(blockCenter.x - 8, blockCenter.y - 8, blockCenter.z - 8, blockCenter.x + 8, blockCenter.y + 8, blockCenter.z + 8);
                    level().getEntities(this, area, (entity) -> entity instanceof ItemEntity || entity instanceof ExperienceOrb).forEach(entity -> {
                        if ((entity instanceof ItemEntity itemEntity && !itemEntity.hasPickUpDelay())
                                || (entity instanceof ExperienceOrb xpEntity && xpEntity.tickCount > 40)) {
                            Vec3 v = entity.position().vectorTo(blockCenter).normalize().scale(0.2);
                            entity.push(v.x, v.y, v.z);
                            //applyModule(ArmorModule.MAGNET, 1);
                        }
                    });
                    return;
                }
            }
        }
        //getAppliedModules().remove(ArmorModule.MAGNET);
    }

    private void regenerateShield() {
        setShieldDurability(Math.min(getShieldDurability() + 0.5, getMaxShieldDurability()));
    }

    private double applyDamageToShield(double damage) {
        double absorbed = Math.min(damage, getShieldDurability());
        setShieldDurability(getShieldDurability() - absorbed);
        return damage - absorbed;
    }

    @Override
    public boolean indrev_shouldSync() {
        return !oldAppliedModules.equals(getAppliedModules()) || lastShield != getShieldDurability();
    }

    @Override
    public void indrev_sync() {
        lastShield = getShieldDurability();
        oldAppliedModules.clear();
        oldAppliedModules.putAll(getAppliedModules());
        ServerPlayNetworking.send((ServerPlayer) (Object) this,
                new SyncAppliedModulesPacket.Payload(Map.copyOf(getAppliedModules()), getShieldDurability(), ticks - 120 > lastDamageTick));
    }

    @Override
    public boolean isRegenerating() {
        return ticks - 120 > lastDamageTick;
    }
}