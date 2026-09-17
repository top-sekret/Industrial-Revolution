package me.steven.indrev.mixin.client;

import me.steven.indrev.api.IRPlayerEntityExtension;
import me.steven.indrev.tools.modular.ArmorModule;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntityClient {
    @Inject(method = "hasEffect", at = @At("INVOKE"), cancellable = true)
    private void indrev_nightVision(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir) {
        if (
                effect.equals(MobEffects.NIGHT_VISION)
                && this instanceof IRPlayerEntityExtension
                && ((IRPlayerEntityExtension) this).isApplied(ArmorModule.NIGHT_VISION)
        ) {
            cir.setReturnValue(true);
        }
    }
}
