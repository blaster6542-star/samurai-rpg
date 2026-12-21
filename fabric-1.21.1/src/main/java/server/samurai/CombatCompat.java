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
   ||stack.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,net.minecraft.resources.ResourceLocation.parse("c:tools/melee_weapon")))
   ||hasAttackDamage(stack);
 }
 private static boolean hasAttackDamage(net.minecraft.world.item.ItemStack stack){
  var found=new boolean[1];
  stack.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND,(attribute,modifier)->
   found[0]|=attribute.equals(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)&&modifier.amount()>0);
  return found[0];
 }
 public static boolean installed(){return OptionalModVersions.betterCombat();}
 public static double reach(Player p){return installed()?BetterCombat.reach(p):p.entityInteractionRange();}
 public static boolean attackDisabled(Player p){
  // Older Better Combat obtains attack restrictions directly from Spell Engine.
  return OptionalModVersions.betterCombatModern()?BetterCombat.attackDisabled(p):EntityActionsAllowed.isImpaired(p,EntityActionsAllowed.Player.ATTACK);
 }
 public static boolean fastAttacks(){return installed()&&BetterCombat.fastAttacks();}
 private static final class BetterCombat {
  static double reach(Player p){return net.bettercombat.logic.PlayerAttackHelper.getRangeForItem(p,p.getMainHandItem());}
  static boolean attackDisabled(Player p){return net.bettercombat.api.CombatFlags.isAttackDisabled(p);}
  static boolean fastAttacks(){return net.bettercombat.BetterCombatMod.config.allow_fast_attacks;}
 }
}
