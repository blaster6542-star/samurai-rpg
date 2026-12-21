package server.samurai.client;
import server.samurai.*;
import net.minecraftforge.api.distmarker.Dist;import net.minecraftforge.fml.common.Mod.EventBusSubscriber;import net.minecraftforge.eventbus.api.SubscribeEvent;import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.spell_engine.client.gui.SpellTooltip;
@EventBusSubscriber(modid=Samurai.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class WeaponTooltips {
 static String fmt(double v){return java.math.BigDecimal.valueOf(v*100).stripTrailingZeros().toPlainString();}
 @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{
  SpellTooltip.addDescriptionMutator(Samurai.id("ignite"),a->a.description().replace("{samurai_armor}",fmt(WeaponData.values.armorReduction())).replace("{samurai_vulnerability}",fmt(WeaponData.values.vulnerability())));
  SpellTooltip.addDescriptionMutator(Samurai.id("berserk"),a->a.description().replace("{samurai_rage_damage}",fmt(WeaponData.values.rageDamage())).replace("{samurai_rage_speed}",fmt(WeaponData.values.rageSpeed())).replace("{samurai_rage_movement}",fmt(WeaponData.values.rageMovement())));
 });}
}
