package server.samurai.mixin;
import net.minecraft.world.entity.LivingEntity;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.internals.SpellParameters;
import net.spell_engine.internals.casting.SpellCast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(SpellParameters.class)
public abstract class TreeCastMixin {
 @Inject(method="getCastTimeDetails",at=@At("RETURN"),cancellable=true,remap=false)
 private static void samurai$focus(LivingEntity p,Spell spell,CallbackInfoReturnable<SpellCast.Duration> cir){
  double factor=server.samurai.TreeCombat.haste(p,spell);if(factor!=1){var d=cir.getReturnValue();cir.setReturnValue(new SpellCast.Duration((float)(d.speed()*factor),(int)Math.round(d.length()/factor)));}
 }
}
