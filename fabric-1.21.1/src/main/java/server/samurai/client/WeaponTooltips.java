package server.samurai.client;
import server.samurai.*;

import net.spell_engine.client.gui.SpellTooltip;
public final class WeaponTooltips {
 static String fmt(double v){return java.math.BigDecimal.valueOf(v*100).stripTrailingZeros().toPlainString();}
 public static void setup(){
  SpellTooltip.addDescriptionMutator(Samurai.id("ignite"),a->a.description().replace("{samurai_armor}",fmt(WeaponData.values.armorReduction())).replace("{samurai_vulnerability}",fmt(WeaponData.values.vulnerability())));
  SpellTooltip.addDescriptionMutator(Samurai.id("berserk"),a->a.description().replace("{samurai_rage_damage}",fmt(WeaponData.values.rageDamage())).replace("{samurai_rage_speed}",fmt(WeaponData.values.rageSpeed())).replace("{samurai_rage_movement}",fmt(WeaponData.values.rageMovement())));
 }
}
