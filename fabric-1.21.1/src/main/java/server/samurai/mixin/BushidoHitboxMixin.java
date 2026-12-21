package server.samurai.mixin;

import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.client.collision.OrientedBoundingBox;
import net.bettercombat.client.collision.TargetFinder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import server.samurai.BushidoAttacks;

/** Rotate the native collision box before collision/range filters and debug rendering. */
@Mixin(value=TargetFinder.class,remap=false)
public abstract class BushidoHitboxMixin {
 @Redirect(method="findAttackTargetResult",at=@At(value="INVOKE",
  target="Lnet/bettercombat/client/collision/OrientedBoundingBox;updateVertex()Lnet/bettercombat/client/collision/OrientedBoundingBox;"))
 private static OrientedBoundingBox samurai$diagonalHitbox(OrientedBoundingBox box,
   Player player,Entity cursorTarget,WeaponAttributes.Attack attack,double range){
  int side=BushidoAttacks.side(attack);
  if(side>=0&&attack.hitbox()==WeaponAttributes.HitBoxShape.HORIZONTAL_PLANE
    &&BushidoAttacks.active(player,player.getMainHandItem())){
   double angle=Math.toRadians(side==0?BushidoAttacks.SLASH_TILT:-BushidoAttacks.SLASH_TILT);
   double cos=Math.cos(angle),sin=Math.sin(angle);
   var x=box.axisX;var y=box.axisY;
   // BC's box X axis is opposite to the trail's local X axis.
   box.axisX=x.scale(cos).subtract(y.scale(sin));
   box.axisY=x.scale(sin).add(y.scale(cos));
  }
  return box.updateVertex();
 }
}
