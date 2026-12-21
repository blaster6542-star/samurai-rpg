package server.samurai.client;
import server.samurai.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.rpg_foundation.armor_api.client.*;

@EventBusSubscriber(modid=Samurai.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class SamuraiClient {
 @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{
  for(String tier:SamuraiArmor.TIERS){var r=GeoArmorRenderer.of(Samurai.id("geo/"+tier+".geo.json"),Samurai.id("textures/armor/"+tier+".png"));
   if(tier.equals("crimson_moon"))r.glow();
   ArmorRenderers.register(r,SamuraiArmor.SETS.get(tier).stream().map(x->x.get()).toArray(net.minecraft.world.level.ItemLike[]::new));
  }
  Visuals.receiver=BladeVfx::accept;net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SkillFx::tick);
 });}
 @SubscribeEvent public static void particles(RegisterParticleProvidersEvent e){e.registerSpriteSet(Samurai.BLADE.get(),sprites->{BladeVfx.sprites=sprites;return(type,level,x,y,z,dx,dy,dz)->new BladeVfx.Ribbon(level,5,new net.minecraft.world.phys.Vec3(x,y,z),new net.minecraft.world.phys.Vec3(0,0,1),1,360);});
  e.registerSpriteSet(Samurai.SAKURA_PETAL.get(),sprites->(type,level,x,y,z,dx,dy,dz)->new SakuraPetal(level,x,y,z,dx,dy,dz,sprites));
 }
}
