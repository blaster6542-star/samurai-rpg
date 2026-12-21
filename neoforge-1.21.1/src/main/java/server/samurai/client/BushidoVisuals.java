package server.samurai.client;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import server.samurai.*;

@EventBusSubscriber(modid=Samurai.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class BushidoVisuals {
 @SubscribeEvent public static void setup(FMLClientSetupEvent e){
  if(OptionalModVersions.betterCombatModern())e.enqueueWork(BetterCombatVisuals::register);
 }
}
