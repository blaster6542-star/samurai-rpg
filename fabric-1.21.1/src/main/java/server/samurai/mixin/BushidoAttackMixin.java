package server.samurai.mixin;
import net.bettercombat.api.AttackHand;
import net.bettercombat.logic.PlayerAttackHelper;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import server.samurai.BushidoAttacks;

@Mixin(value=PlayerAttackHelper.class,remap=false)
public abstract class BushidoAttackMixin {
 @Inject(method="getCurrentAttack",at=@At("RETURN"),cancellable=true)
 private static void samurai$bushidoVisual(Player player,int combo,CallbackInfoReturnable<AttackHand> ci){
  ci.setReturnValue(BushidoAttacks.visualAttack(player,ci.getReturnValue()));
 }
}
