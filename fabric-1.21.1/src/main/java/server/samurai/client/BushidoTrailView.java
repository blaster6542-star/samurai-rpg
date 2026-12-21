package server.samurai.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.bettercombat.api.fx.ParticlePlacement;
import server.samurai.BushidoAttacks;

public final class BushidoTrailView {
 public static List<ParticlePlacement> forView(AbstractClientPlayer player,boolean offhand,List<ParticlePlacement> placements){
  var mc=Minecraft.getInstance();
  if(offhand||player!=mc.player||mc.getCameraEntity()!=player||!mc.options.getCameraType().isFirstPerson()
   ||!BushidoAttacks.active(player,player.getMainHandItem())||placements==null||placements.size()!=1)return placements;
  var p=placements.getFirst();
  if(!(p.particle_type().equals("slash180")&&p.roll_set()==20
    ||p.particle_type().equals("slash90")&&p.roll_set()==160))return placements;
  // The native ribbon lies nearly edge-on at eye height. Tilt it toward this
  // camera and move its center forward, retaining direction and native sprites.
  return List.of(new ParticlePlacement(p.particle_type(),p.x_addition(),p.y_addition()-.05f,
   p.z_addition()+.6f,p.local_yaw(),p.pitch_addition()-30,p.roll_set()));
 }
}
