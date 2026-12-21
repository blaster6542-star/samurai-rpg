package server.samurai.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import server.samurai.CombatData;
import server.samurai.Samurai;
import server.samurai.WeaponPassives;

@Mixin(LivingEntity.class)
abstract class SamuraiEffectMixin {
    @Inject(method = "onEffectAdded", at = @At("RETURN"))
    private void samurai$effectAdded(MobEffectInstance effect, Entity source, CallbackInfo ci) {
        samurai$effectChanged(effect);
    }

    @Inject(method = "onEffectUpdated", at = @At("RETURN"))
    private void samurai$effectUpdated(MobEffectInstance effect, boolean refresh, Entity source, CallbackInfo ci) {
        samurai$effectChanged(effect);
    }

    private void samurai$effectChanged(MobEffectInstance effect) {
        var entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide) return;
        if (effect.is(Samurai.BUSHIDO)) CombatData.bushido(entity);
        WeaponPassives.effectChanged(entity, effect);
    }
}
