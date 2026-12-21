package server.samurai.mixin;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=ForgeHooks.class,remap=false)
public abstract class DamageCommitMixin {
 @Inject(method="onLivingDamage",at=@At("RETURN"))
 private static void samurai$committed(LivingEntity entity,DamageSource source,float amount,CallbackInfoReturnable<Float> result){server.samurai.forge.DamageFinishedEvent.commit(entity,result.getReturnValue());}
}
