package server.samurai.mixin;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(net.minecraft.world.entity.player.Player.class)
public abstract class PlayerDamageObservationMixin {
 @Inject(method="actuallyHurt",at=@At("HEAD"))
 private void samurai$beforeDamage(DamageSource source,float amount,CallbackInfo ci){server.samurai.forge.DamageFinishedEvent.begin((LivingEntity)(Object)this,source);}
 @Inject(method="actuallyHurt",at=@At("RETURN"))
 private void samurai$afterDamage(DamageSource source,float amount,CallbackInfo ci){server.samurai.forge.DamageFinishedEvent.end((LivingEntity)(Object)this,source);}
}
