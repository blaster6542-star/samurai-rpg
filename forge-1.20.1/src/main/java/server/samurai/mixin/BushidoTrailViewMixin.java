package server.samurai.mixin;
import net.bettercombat.logic.AnimatedHand;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=AbstractClientPlayer.class,priority=800)
public abstract class BushidoTrailViewMixin {
 @org.spongepowered.asm.mixin.Dynamic("Method supplied by Better Combat's AbstractClientPlayer mixin")
 @Inject(method="playAttackAnimation",at=@At("TAIL"),remap=false)
 private void samurai$trail(String animation,AnimatedHand hand,float length,float upswing,CallbackInfo ci){if(!hand.isOffHand())server.samurai.client.BushidoTrailView.spawn((AbstractClientPlayer)(Object)this,animation,length,upswing);}
}
