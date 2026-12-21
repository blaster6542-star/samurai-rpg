package server.samurai.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import server.samurai.Combat;
import server.samurai.CombatCompat;

/** Applied only without Better Combat; one context covers the primary hit and vanilla sweep. */
@Mixin(Player.class)
public abstract class VanillaAttackMixin {
 // Forge's Mixin processor does not remap @WrapMethod selectors.
 @WrapMethod(method = {
     "attack(Lnet/minecraft/world/entity/Entity;)V",
     "m_5706_(Lnet/minecraft/world/entity/Entity;)V"
 }, remap = false)
 private void samurai$attack(Entity target,Operation<Void> original){
  if((Object)this instanceof ServerPlayer p&&CombatCompat.melee(p.getMainHandItem())
      &&Combat.context()==null&&!CombatCompat.attackDisabled(p)){
   Combat.beginSwing(p);
   Combat.runBasic(Combat.captureBasic(p),()->original.call(target));
  }else original.call(target);
 }
}
