package server.samurai.mixin;

import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.bettercombat.api.fx.ParticlePlacement;
import net.bettercombat.api.fx.TrailAppearance;
import net.bettercombat.client.particle.SlashParticleUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import server.samurai.client.BushidoTrailView;

@Mixin(value=SlashParticleUtil.class,remap=false)
public abstract class BushidoTrailViewMixin {
 @ModifyVariable(target=@Desc(value="spawnParticles",args={AbstractClientPlayer.class,boolean.class,float.class,List.class,TrailAppearance.class}),
  at=@At("HEAD"),argsOnly=true,ordinal=0,require=1)
 private static List<ParticlePlacement> samurai$firstPerson(List<ParticlePlacement> original,AbstractClientPlayer player,
  boolean offhand,float range,List<ParticlePlacement> placements,TrailAppearance appearance){
  return BushidoTrailView.forView(player,offhand,original);
 }
}
