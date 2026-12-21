package server.samurai;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Presentation only. No timers, damage, target filtering, or movement ownership. */
public final class IssenPresentation {
 public static void swing(ServerPlayer p){
  var id=ResourceLocation.fromNamespaceAndPath("bettercombat","katana_slash");
  SoundEvent event=BuiltInRegistries.SOUND_EVENT.containsKey(id)?BuiltInRegistries.SOUND_EVENT.get(id):SoundEvents.PLAYER_ATTACK_SWEEP;
  p.serverLevel().playSound(null,p.getX(),p.getY()+1,p.getZ(),event,SoundSource.PLAYERS,.72f,1.05f);
 }
 public static void impact(ServerPlayer p,LivingEntity target,Vec3 direction){
  Vec3 pos=target.position().add(0,target.getBbHeight()*.55,0);
  p.serverLevel().playSound(null,pos.x,pos.y,pos.z,SoundEvents.PLAYER_ATTACK_STRONG,SoundSource.PLAYERS,.5f,1.15f);
  Visuals.emit(p,8,pos,direction,.28,0);
 }
}
