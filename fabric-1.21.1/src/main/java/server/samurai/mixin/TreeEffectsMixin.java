package server.samurai.mixin;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(LivingEntity.class)
public abstract class TreeEffectsMixin {
 @ModifyVariable(method="addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",at=@At("HEAD"),argsOnly=true,ordinal=0)
 private MobEffectInstance samurai$effect(MobEffectInstance effect){return server.samurai.TreeCombat.incomingEffect((LivingEntity)(Object)this,effect);}
}
