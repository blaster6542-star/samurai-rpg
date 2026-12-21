package server.samurai.client;
import server.samurai.*;import java.util.*;
import net.minecraft.client.Minecraft;import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=Samurai.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ParryClient {
 record State(int phase,long until){}
 static final Map<Integer,State> states=new HashMap<>();static Object level;
 public static long packets,leftRenders,rightRenders,hiddenRenders,sheathRenders;
 @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{ParryPresentation.receiver=ParryClient::accept;ParryEffects.receiver=ParryFx::cue;});}
 public static void accept(ParryPresentation.Motion p){
  boolean sakura=p.phase()==ParryPresentation.SAKURA_COUNTER_PHASE;
  int phase=sakura?1:p.phase();
  var mc=Minecraft.getInstance();if(mc.level==null||phase<0||phase>2)return;
  if(level!=mc.level){states.clear();level=mc.level;}
  if(phase==1)ParryFx.counter(p.actor(),sakura);
  packets++;if(phase==2)states.remove(p.actor());else states.put(p.actor(),new State(phase,mc.level.getGameTime()+(phase==0?8:20)));
 }
 public static int phase(LivingEntity p){
  var mc=Minecraft.getInstance();if(mc.level==null||level!=mc.level||!p.isAlive()||!(p.getMainHandItem().getItem() instanceof Samurai.Katana))return -1;
  var s=states.get(p.getId());if(s==null)return -1;
  if(mc.level.getGameTime()>=s.until){states.remove(p.getId());return -1;}return s.phase;
 }
}
