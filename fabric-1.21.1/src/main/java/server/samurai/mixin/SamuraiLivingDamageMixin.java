package server.samurai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import server.samurai.Combat;
import server.samurai.TreeCombat;
import server.samurai.WeaponPassives;

@Mixin(LivingEntity.class)
abstract class SamuraiLivingDamageMixin {
    @WrapMethod(method = "hurt")
    private boolean samurai$incoming(DamageSource source, float damage, Operation<Boolean> original) {
        var entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide || entity.isDeadOrDying() || entity.isInvulnerableTo(source)
                || (source.is(DamageTypeTags.IS_FIRE) && entity.hasEffect(MobEffects.FIRE_RESISTANCE))) {
            return original.call(source, damage);
        }
        float afterParry = Combat.incoming(entity, source, damage);
        if (afterParry < 0) return false;
        float afterTree = TreeCombat.incoming(entity, source, afterParry);
        return afterTree >= 0 && original.call(source, afterTree);
    }

    @ModifyVariable(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getCombatTracker()Lnet/minecraft/world/damagesource/CombatTracker;"),
            argsOnly = true, ordinal = 0)
    private float samurai$damageTaken(float damage) {
        return WeaponPassives.damageTaken((LivingEntity) (Object) this, damage);
    }

    @WrapMethod(method = "actuallyHurt")
    private void samurai$afterDamage(DamageSource source, float amount, Operation<Void> original) {
        var entity = (LivingEntity) (Object) this;
        float before = entity.getHealth();
        original.call(source, amount);
        if (!entity.level().isClientSide) Combat.damaged(entity, source, before - entity.getHealth());
    }
}
