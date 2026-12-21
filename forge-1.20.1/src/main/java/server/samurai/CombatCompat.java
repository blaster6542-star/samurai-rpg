package server.samurai;

import net.minecraft.world.entity.player.Player;
import net.spell_engine.api.effect.EntityActionsAllowed;

/** Common signatures remain loadable without Better Combat. */
public final class CombatCompat {
 public static boolean melee(net.minecraft.world.item.ItemStack stack){
  if(stack.isEmpty()||stack.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem)return false;
  return stack.getItem() instanceof net.minecraft.world.item.SwordItem
   ||stack.getItem() instanceof net.minecraft.world.item.DiggerItem
   ||stack.getItem() instanceof net.minecraft.world.item.TridentItem
   ||stack.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,new net.minecraft.resources.ResourceLocation("c:tools/melee_weapon")))
   ||stack.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().anyMatch(m->m.getAmount()>0);
 }
 public static boolean installed(){return OptionalModVersions.betterCombat();}
 public static double reach(Player p){return installed()?BetterCombat.reach(p):p.getEntityReach();}
 public static boolean attackDisabled(Player p){
  return installed()?BetterCombat.attackDisabled(p):EntityActionsAllowed.isImpaired(p,EntityActionsAllowed.Player.ATTACK);
 }
 public static boolean fastAttacks(){return installed()&&BetterCombat.fastAttacks();}
 private static final class BetterCombat {
  static double reach(Player p){var attrs=net.bettercombat.logic.WeaponRegistry.getAttributes(p.getMainHandItem());return (attrs==null?p.getAttributeValue(net.minecraftforge.common.ForgeMod.ENTITY_REACH.get()):attrs.attackRange())+TreeCombat.reach(p,p.getMainHandItem());}
  static boolean attackDisabled(Player p){return EntityActionsAllowed.isImpaired(p,EntityActionsAllowed.Player.ATTACK);}
  static boolean fastAttacks(){return net.bettercombat.BetterCombat.config.allow_fast_attacks;}
 }
}
