package server.samurai.client;
import server.samurai.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.spell_engine.client.gui.SpellTooltip;
import net.spell_engine.api.spell.registry.SpellRegistry;
@EventBusSubscriber(modid=Samurai.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CombatTooltips {
 static String n(double v){return SpellTooltip.formattedNumber((float)v);}
 @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{
  for(String key:Samurai.SKILLS)SpellTooltip.addDescriptionMutator(Samurai.id(key),a->{
   var v=CombatData.values;var s=a.spellEntry().value();String text=a.description();
   if(key.equals("bushido")&&!CriticalCompat.available())
    text=net.minecraft.network.chat.Component.translatable("spell.samurai_rpg.bushido.description.no_critical").getString();
   double duration=0;if(s.impacts!=null)for(var impact:s.impacts)if(impact.action.status_effect!=null)duration=impact.action.status_effect.duration;
   duration+=net.spell_engine.internals.SpellModifiers.of(a.player(),a.spellEntry()).stream().mapToDouble(m->m.effect_duration_add).sum();
   if(key.equals("bushido")&&TreeCombat.has(a.player(),"bushido_reckless"))duration*=TreeData.v("reckless_duration");
   double power=TreeCombat.bushidoPower(a.player());
   double rangeBonus=net.spell_engine.internals.SpellModifiers.of(a.player(),a.spellEntry()).stream().mapToDouble(m->m.range_add).sum();
   text=text.replace("{samurai_duration}",n(duration)).replace("{samurai_cast}",n(s.active.cast.duration/TreeCombat.haste(a.player(),s)))
    .replace("{samurai_dash}",n(v.dashDistance()+(key.equals("issen")?rangeBonus:0))).replace("{samurai_thrust}",n(v.thrustReach()))
    .replace("{samurai_moon_reach}",n(v.moonReach()*TreeCombat.moon(a.player()))).replace("{samurai_angle}",n(v.moonAngle()))
    .replace("{samurai_noto}",n(TreeCombat.noto(a.player()))).replace("{samurai_damage}",n(v.attackDamage()*power*100))
    .replace("{samurai_speed}",n(v.attackSpeed()*power*100)).replace("{samurai_move}",n(v.movementSpeed()*power*100))
    .replace("{samurai_chance}",n(v.critChance()*power)).replace("{samurai_crit}",n(v.critDamage()*power));
   var heal=SpellRegistry.from(a.player().level()).getHolder(net.minecraft.resources.ResourceKey.create(net.spell_engine.api.spell.registry.SpellRegistry.KEY,Samurai.id("shinto_heal"))).orElseThrow().value();
   var counter=SpellRegistry.from(a.player().level()).getHolder(net.minecraft.resources.ResourceKey.create(net.spell_engine.api.spell.registry.SpellRegistry.KEY,Samurai.id("parry_counter"))).orElseThrow().value();
   return text.replace("{samurai_heal}",n(heal.impacts.get(0).action.heal.spell_power_coefficient*100))
    .replace("{samurai_counter}",n(counter.impacts.get(0).action.damage.spell_power_coefficient));
  });
 });}
}
