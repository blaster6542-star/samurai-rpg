package server.samurai.mixin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.client.collision.TargetFinder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=TargetFinder.class,remap=false)
public abstract class TreeReachMixin {
 @ModifyVariable(method="findAttackTargetResult",at=@At("HEAD"),argsOnly=true,ordinal=0)
 private static double samurai$range(double range,Player player,Entity target,WeaponAttributes.Attack attack,double original){return range+server.samurai.TreeCombat.reach(player,player.getMainHandItem());}
}
