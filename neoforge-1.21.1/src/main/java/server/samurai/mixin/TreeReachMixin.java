package server.samurai.mixin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.bettercombat.logic.PlayerAttackHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(PlayerAttackHelper.class)
public abstract class TreeReachMixin {
 @Inject(method={"getStaticRange","getRangeForItem"},at=@At("RETURN"),cancellable=true,remap=false)
 private static void samurai$range(Player p,ItemStack item,CallbackInfoReturnable<Double> cir){cir.setReturnValue(cir.getReturnValue()+server.samurai.TreeCombat.reach(p,item));}
 @Inject(method="getRangeWithWeapon",at=@At("RETURN"),cancellable=true,remap=false)
 private static void samurai$weapon(Player p,double interactionRange,CallbackInfoReturnable<Double> cir){cir.setReturnValue(cir.getReturnValue()+server.samurai.TreeCombat.reach(p,p.getMainHandItem()));}
}
