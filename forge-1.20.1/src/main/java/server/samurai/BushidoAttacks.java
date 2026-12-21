package server.samurai;

import java.util.List;
import net.bettercombat.api.AttackHand;
import net.bettercombat.api.WeaponAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BushidoAttacks {
 public static final float SLASH_TILT=20;
 public static int side(WeaponAttributes.Attack attack){
  if(attack==null)return -1;
  if((Samurai.ID+":bushido_rising_left").equals(attack.animation()))return 0;
  if((Samurai.ID+":bushido_rising_right").equals(attack.animation()))return 1;
  return -1;
 }
 public static boolean active(Player player,ItemStack stack){
  return player!=null&&player.isAlive()&&!player.isSpectator()&&player.hasEffect(Samurai.BUSHIDO.get())&&stack.getItem() instanceof Samurai.Katana;
 }
 public static AttackHand visualAttack(Player player,AttackHand hand){
  if(hand==null||hand.isOffHand()||!active(player,hand.itemStack()))return hand;
  var a=hand.attack();
  int side=(hand.combo().current()-1)&1;
  String animation=Samurai.ID+":bushido_rising_"+(side==0?"left":"right");
  // Both rising slashes sweep across the body. The client target finder tilts
  // this broad plane to the matching trail; reach, timing and damage stay intact.
  var visual=new WeaponAttributes.Attack(a.conditions(),WeaponAttributes.HitBoxShape.HORIZONTAL_PLANE,a.damageMultiplier(),a.angle(),a.upswing(),animation,a.swingSound(),a.impactSound());
  return new AttackHand(visual,hand.combo(),hand.isOffHand(),hand.attributes(),hand.itemStack());
 }
}
