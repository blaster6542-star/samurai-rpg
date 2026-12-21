package server.samurai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import server.samurai.*;

/** Applied only without Better Combat; one context covers the primary hit and vanilla sweep. */
@Mixin(Player.class)
public abstract class VanillaAttackMixin {
 @WrapMethod(method="attack")
 private void samurai$attack(Entity target,Operation<Void> original){
  if((Object)this instanceof ServerPlayer p&&CombatCompat.melee(p.getMainHandItem())
      &&Combat.context()==null&&!CombatCompat.attackDisabled(p)){
   Combat.beginSwing(p);
   Combat.runBasic(Combat.captureBasic(p),()->original.call(target));
  }else original.call(target);
 }
 @Inject(method="entityInteractionRange",at=@At("RETURN"),cancellable=true)
 private void samurai$reach(CallbackInfoReturnable<Double> result){
  Player p=(Player)(Object)this;
  result.setReturnValue(result.getReturnValue()+TreeCombat.reach(p,p.getMainHandItem()));
 }
}
