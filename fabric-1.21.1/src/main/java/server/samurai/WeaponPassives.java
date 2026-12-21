package server.samurai;
import net.minecraft.world.effect.*;import net.minecraft.world.entity.*;import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.server.level.ServerPlayer;

import net.spell_engine.api.spell.registry.SpellRegistry;import net.spell_engine.internals.casting.SpellCaster;
/** Engine PASSIVE/STASH_EFFECT handles attack triggers and stacks. Only custom attributes/cooldown timing live here. */
public final class WeaponPassives {
 public static final net.minecraft.core.Holder<MobEffect> IGNITE=Samurai.effect("ignite",new Effect(false));
 public static final net.minecraft.core.Holder<MobEffect> BERSERK=Samurai.effect("berserk",new Effect(true));
 static final net.minecraft.resources.ResourceLocation BERSERK_SPELL=Samurai.id("berserk");
 private static final String ACTIVE="server_samurai_berserk_active";
 private static final String BLOOM_REFUND="server_samurai_berserk_bloom_refund";
 static void put(AttributeMap map,net.minecraft.core.Holder<Attribute> type,String key,double value){Samurai.Bushido.put(map,type,key,value,AttributeModifier.Operation.ADD_MULTIPLIED_BASE);}
 static void apply(LivingEntity e,boolean rage,int amp){var v=WeaponData.values;var a=e.getAttributes();if(rage){int stacks=amp+1;put(a,Attributes.ATTACK_DAMAGE,"berserk_damage",v.rageDamage()*stacks);put(a,Attributes.ATTACK_SPEED,"berserk_speed",v.rageSpeed()*stacks);put(a,Attributes.MOVEMENT_SPEED,"berserk_movement",v.rageMovement()*stacks);}else Samurai.Bushido.put(a,Attributes.ARMOR,"ignite_armor",-v.armorReduction(),AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);}
 public static final class Effect extends MobEffect {
  final boolean rage;Effect(boolean rage){super(rage?MobEffectCategory.BENEFICIAL:MobEffectCategory.HARMFUL,rage?0x8F1535:0xD9773A);this.rage=rage;
   // Jade's Spell Engine bridge reads the synchronized-effect list, even when vanilla particles are hidden.
   if(!rage)net.spell_engine.api.effect.Synchronized.configure(this,true);
  }
  @Override public boolean shouldApplyEffectTickThisTick(int duration,int amplifier){return true;}
  @Override public boolean applyEffectTick(LivingEntity entity,int amplifier){if(!entity.level().isClientSide)apply(entity,rage,amplifier);return true;}
  @Override public void addAttributeModifiers(AttributeMap attrs,int amplifier){}
  @Override public void removeAttributeModifiers(AttributeMap map){for(var a:java.util.List.of(Attributes.ARMOR,Attributes.ATTACK_DAMAGE,Attributes.ATTACK_SPEED,Attributes.MOVEMENT_SPEED)){var instance=map.getInstance(a);if(instance!=null)for(String key:rage?new String[]{"berserk_damage","berserk_speed","berserk_movement"}:new String[]{"ignite_armor"})instance.removeModifier(Samurai.id(key));}}
 }
 public static int recoveryTicks(ServerPlayer p){return Math.max(0,Math.round(SpellRegistry.from(p.level()).getHolder(BERSERK_SPELL).orElseThrow().value().cost.cooldown.duration*20));}
 static int retainBloomRefund(ServerPlayer p,int refund){
  if(!p.hasEffect(BERSERK))return refund;
  var data=SamuraiPlayerData.of(p);
  int saved=data.getInt(BLOOM_REFUND);
  int applied=Math.min(refund,Math.max(0,recoveryTicks(p)-saved));
  if(applied>0)data.putInt(BLOOM_REFUND,saved+applied);
  return applied;
 }
 public static void updateCooldown(ServerPlayer p){
  var data=SamuraiPlayerData.of(p);
  boolean active=p.hasEffect(BERSERK);
  if(active==data.getBoolean(ACTIVE))return;
  var spell=SpellRegistry.from(p.level()).getHolder(BERSERK_SPELL).orElseThrow();
  int duration=recoveryTicks(p);
  if(active)duration+=p.getEffect(BERSERK).getDuration();
  else duration=Math.max(0,duration-data.getInt(BLOOM_REFUND));
  ((SpellCaster.Player)p).getCooldownManager().set(spell,duration,true);
  data.remove(BLOOM_REFUND);
  data.putBoolean(ACTIVE,active);
 }
 public static float damageTaken(LivingEntity entity,float damage){
  return damage>0&&entity.hasEffect(IGNITE)?(float)(damage*(1+WeaponData.values.vulnerability())):damage;
 }
 public static void effectChanged(LivingEntity entity,MobEffectInstance effect){
  if(effect.is(IGNITE))apply(entity,false,effect.getAmplifier());
  if(effect.is(BERSERK))apply(entity,true,effect.getAmplifier());
 }
 public static void register(){
  net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server->{for(var p:server.getPlayerList().getPlayers())updateCooldown(p);});
 }
}
