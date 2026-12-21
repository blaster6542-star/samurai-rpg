package server.samurai.client;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import server.samurai.*;

@EventBusSubscriber(modid=Samurai.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class BushidoVisuals {
 @SubscribeEvent public static void setup(FMLClientSetupEvent e){
  if(CombatCompat.installed())e.enqueueWork(BetterCombatVisuals::register);
 }
}
