package server.samurai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import server.samurai.Combat;
import server.samurai.TreeCombat;
import server.samurai.WeaponPassives;

@Mixin(Player.class)
abstract class SamuraiPlayerDamageMixin {
    @ModifyVariable(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getCombatTracker()Lnet/minecraft/world/damagesource/CombatTracker;"),
            argsOnly = true, ordinal = 0)
    private float samurai$damageTaken(float damage) {
        return WeaponPassives.damageTaken((Player) (Object) this, damage);
    }

    @WrapMethod(method = "actuallyHurt")
    private void samurai$afterDamage(DamageSource source, float amount, Operation<Void> original) {
        var player = (Player) (Object) this;
        float health = player.getHealth();
        float absorption = player.getAbsorptionAmount();
        original.call(source, amount);
        if (player instanceof ServerPlayer serverPlayer) {
            TreeCombat.damaged(serverPlayer, Math.max(0, absorption - player.getAbsorptionAmount()));
            Combat.damaged(player, source, health - player.getHealth());
        }
    }
}
