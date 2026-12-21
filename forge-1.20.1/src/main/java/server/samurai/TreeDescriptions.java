package server.samurai;
import java.math.*;import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.ai.attributes.*;
import net.puffish.skillsmod.config.skill.SkillDefinitionConfig;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.api.spell.registry.SpellRegistry;
import server.samurai.mixin.*;
/** Presentation only. Never modifies a reward, spell, player, or combat value. */
public final class TreeDescriptions {
 public static String number(double v){return BigDecimal.valueOf(v).setScale(4,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();}
 static String value(String key){return number(TreeData.v(key));}
 static String percent(String key){return number(TreeData.v(key)*100);}
 static String seconds(String key){return number(Math.max(1,Math.round(TreeData.v(key)*20))/20.0);}
 static String signed(double v){return (v>=0?"+":"")+number(v);}
 static Component attributes(SkillDefinitionConfig definition){
  var result=Component.empty();int count=0;String previousCondition=null;
  for(var reward:definition.rewards()){
   Attribute attribute;double value;AttributeModifier.Operation operation;String condition=null;
   if(reward.instance() instanceof TreeAttributeAccessor a){attribute=a.samurai$attribute();value=a.samurai$value();operation=a.samurai$operation();}
   else if(reward.instance() instanceof TreeConditionalAccessor a){
    var m=a.samurai$modifier();attribute=m.attribute();value=m.modifier().getAmount();operation=m.modifier().getOperation();condition=m.condition().translationKey();
   }else continue;
   if(count++>0)result.append("\n");
   if(condition!=null&&!condition.isBlank()&&!condition.equals(previousCondition))
    result.append(Component.translatable(condition).withStyle(ChatFormatting.GOLD)).append("\n");
   previousCondition=condition;
   int kind=operation==AttributeModifier.Operation.ADDITION?0:operation==AttributeModifier.Operation.MULTIPLY_BASE?1:2;
   result.append(Component.translatable("attribute.modifier."+ (value<0?"take":"plus")+"."+kind,number(Math.abs(value)*(kind==0?1:100)),Component.translatable(attribute.getDescriptionId())).withStyle(value<0?ChatFormatting.RED:ChatFormatting.BLUE));
  }
  return count==0?definition.description():result;
 }
 static List<Spell.Modifier> modifiers(RegistryAccess access,String node,String target){
  var spell=access.registryOrThrow(SpellRegistry.KEY).get(Samurai.id("tree_"+node));
  if(spell==null||spell.modifiers==null)return List.of();
  var targetSpell=access.registryOrThrow(SpellRegistry.KEY).getHolder(net.minecraft.resources.ResourceKey.create(net.spell_engine.api.spell.registry.SpellRegistry.KEY,Samurai.id(target)));
  if(targetSpell.isEmpty())return List.of();
  return spell.modifiers.stream().filter(m->net.spell_engine.utils.PatternMatching.matches(targetSpell.get(),SpellRegistry.KEY,m.spell_pattern)).toList();
 }
 // Keep structured components through the server packet, so wrapping preserves each line's style.
 static Component details(String key,Object[] args,int[] body,int[] trigger,Integer cooldown){
  var result=Component.empty().append(Component.translatable(key+".body",select(args,body)).withStyle(ChatFormatting.GRAY));
  result.append("\n").append(Component.translatable("samurai.tree.trigger",
   Component.translatable(key+".trigger",select(args,trigger))).withStyle(ChatFormatting.GOLD));
  if(cooldown!=null)result.append("\n").append(Component.translatable("samurai.tree.cooldown",args[cooldown]).withStyle(ChatFormatting.GOLD));
  return result;
 }
 static Object[] select(Object[] args,int[] indices){return Arrays.stream(indices).mapToObj(i->args[i]).toArray();}
 static Component formatted(String node,String key,Object[] args){
  return switch(node){
   case "heated_blade" -> details(key,args,new int[]{1,2},new int[]{0},null);
   case "discipline" -> details(key,args,new int[]{0,1,2},new int[]{},3);
   case "issen_chain" -> details(key,args,new int[]{0},new int[]{},null);
   case "issen_light" -> details(key,args,new int[]{0},new int[]{},null);
   case "noto_focus","noto_still","shinto_wind","shinto_peace","retreat","bushido_presence" -> details(key,args,new int[]{0},new int[]{},null);
   case "flow" -> details(key,args,new int[]{0,1,2},new int[]{},3);
   case "bushido_reckless" -> details(key,args,new int[]{0,1,2},new int[]{},null);
   case "sunrise" -> details(key,args,new int[]{1,2,3},new int[]{0},4);
   default -> Component.translatable(key+".live",args).withStyle(ChatFormatting.GRAY);
  };
 }
 public static Component render(SkillDefinitionConfig definition,RegistryAccess access){
  if(!definition.id().startsWith("samurai_tree_"))return definition.description();
  String node=definition.id().substring("samurai_tree_".length()),key="skill.samurai_rpg.tree_"+node+".desc";
  Component original=definition.description();
  boolean missingCritical=node.equals("sunrise")&&!CriticalCompat.available();
  if(!(original.getContents() instanceof TranslatableContents t)||!t.getKey().equals(key)||t.getArgs().length!=0)
   return missingCritical?original.copy().append("\n").append(Component.translatable("samurai.compat.critical_required")):original;
  if(missingCritical)return Component.translatable("samurai.compat.critical_required").withStyle(net.minecraft.ChatFormatting.GRAY);
  Component content;
  if(node.equals("root")||node.startsWith("strength_")||node.equals("sunset")||node.equals("katana"))content=attributes(definition);
  else {
   Object[] args=switch(node){
    case "heated_blade" -> new Object[]{number(Math.max(0,(int)TreeData.v("third_attack_count")-1)),seconds("heated_blade_duration"),percent("third_attack_bonus")};
    case "discipline" -> new Object[]{seconds("discipline_duration"),percent("discipline_speed"),percent("discipline_reduction"),seconds("discipline_cooldown")};
    case "issen_chain" -> new Object[]{percent("issen_refund")};
    case "issen_light" -> new Object[]{seconds("issen_invulnerability")};
    case "noto_mastery" -> new Object[]{value("noto_bonus")};
    case "noto_focus" -> new Object[]{percent("noto_haste")};
    case "noto_still" -> new Object[]{percent("noto_reduction")};
    case "tenko_pierce" -> new Object[]{percent("tenko_armor_ignore")};
    case "shinto_wind" -> new Object[]{percent("shinto_absorption")};
    case "shinto_peace" -> new Object[]{percent("shinto_debuff_reduction")};
    case "retreat" -> new Object[]{seconds("roll_cooldown_reduction")};
    case "flow" -> new Object[]{seconds("roll_buff_duration"),percent("roll_damage"),percent("roll_speed"),seconds("roll_buff_cooldown")};
    case "bushido_mastery" -> new Object[]{percent("bushido_bonus")};
    case "bushido_reckless" -> new Object[]{percent("reckless_duration"),percent("reckless_damage_taken"),percent("reckless_speed")};
    case "bushido_presence" -> new Object[]{value("bushido_reach")};
    case "moon_great" -> new Object[]{percent("moon_range")};
    case "sunrise" -> new Object[]{percent("sunrise_health"),seconds("sunrise_duration"),value("sunrise_crit_chance"),value("sunrise_crit_damage"),seconds("sunrise_cooldown")};
    case "issen_mastery" -> new Object[]{signed(modifiers(access,node,"issen").stream().mapToDouble(m->m.range_add).sum())};
    case "tenko_mastery","moon_mastery","moon_cut" -> new Object[]{signed(modifiers(access,node,node.startsWith("moon")?"full_moon":"tenko").stream().mapToDouble(m->m.power_modifier==null?0:m.power_modifier.power_multiplier).sum()*100)};
    case "tenko_agility","parry_break" -> new Object[]{number(modifiers(access,node,node.startsWith("parry")?"parry":"tenko").stream().mapToDouble(m->m.cooldown_duration_deduct).sum())};
    case "shinto_mastery","parry_calm" -> new Object[]{signed(modifiers(access,node,node.startsWith("parry")?"parry":"shinto_mekkyaku").stream().mapToDouble(m->m.effect_duration_add).sum())};
    default -> null;
   };
   if(args==null)return original;
   content=formatted(node,key,args);
  }
  var result=Component.empty().setStyle(original.getStyle()).append(content);
  for(var sibling:original.getSiblings())result.append(sibling.copy());
  return result;
 }
}
