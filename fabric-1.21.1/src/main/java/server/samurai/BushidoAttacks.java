package server.samurai;

import java.util.List;
import net.bettercombat.api.AttackHand;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.api.fx.ParticlePlacement;
import net.bettercombat.api.fx.TrailAppearance;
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
  return player!=null&&player.isAlive()&&!player.isSpectator()&&player.hasEffect(Samurai.BUSHIDO)&&stack.getItem() instanceof Samurai.Katana;
 }
 public static AttackHand visualAttack(Player player,AttackHand hand){
  if(hand==null||hand.isOffHand()||!active(player,hand.itemStack()))return hand;
  var a=hand.attack();
  int side=(hand.combo().current()-1)&1;
  String animation=Samurai.ID+":bushido_rising_"+(side==0?"left":"right");
  // Both rising slashes sweep across the body. The client target finder tilts
  // this broad plane to the matching trail; reach, timing and damage stay intact.
  var trails=List.of(new ParticlePlacement(side==0?"slash180":"slash90",0,-.1f,0,0,0,side==0?SLASH_TILT:180-SLASH_TILT));
  var visual=new WeaponAttributes.Attack(a.conditions(),WeaponAttributes.HitBoxShape.HORIZONTAL_PLANE,a.damageMultiplier(),a.movementSpeedMultiplier(),a.rangeMultiplier(),a.angle(),a.upswing(),animation,a.swingSound(),a.impactSound(),trails);
  return new AttackHand(visual,hand.combo(),hand.isOffHand(),hand.attributes(),hand.itemStack());
 }
 public static TrailAppearance tint(Player player,ItemStack stack,TrailAppearance original){
  if(original==null||!active(player,stack))return original;
  return new TrailAppearance(tintPart(original.primary),tintPart(original.secondary));
 }
 private static TrailAppearance.Part tintPart(TrailAppearance.Part part){
  if(part==null)return null;
  long rgba=part.color_rgba();
  int brightness=Math.max((int)((rgba>>24)&255),Math.max((int)((rgba>>16)&255),(int)((rgba>>8)&255)));
  int redAccent=Math.round(brightness*(48f/255f));
  int alpha=Math.min(255,Math.round((rgba&255)*1.25f));
  long tinted=((long)brightness<<24)|((long)redAccent<<16)|((long)redAccent<<8)|alpha;
  // Use Better Combat's native full-bright particle path. Zero alpha stays zero.
  return new TrailAppearance.Part(tinted,true);
 }
}
