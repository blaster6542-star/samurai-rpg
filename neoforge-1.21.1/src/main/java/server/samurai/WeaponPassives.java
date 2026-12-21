package server.samurai;
import net.minecraft.world.effect.*;import net.minecraft.world.entity.*;import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.server.level.ServerPlayer;import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.common.NeoForge;import net.neoforged.neoforge.event.entity.living.*;import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.spell_engine.api.spell.registry.SpellRegistry;import net.spell_engine.internals.casting.SpellCaster;
/** Engine PASSIVE/STASH_EFFECT handles attack triggers and stacks. Only custom attributes/cooldown timing live here. */
public final class WeaponPassives {
 public static final DeferredHolder<MobEffect,MobEffect> IGNITE=Samurai.EFFECTS.register("ignite",()->new Effect(false));
 public static final DeferredHolder<MobEffect,MobEffect> BERSERK=Samurai.EFFECTS.register("berserk",()->new Effect(true));
 static final net.minecraft.resources.ResourceLocation BERSERK_SPELL=Samurai.id("berserk");
 private static final String ACTIVE="server_samurai_berserk_active";
 private static final String BLOOM_REFUND="server_samurai_berserk_bloom_refund";
 public static void init(){}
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
  var data=p.getPersistentData();
  int saved=data.getInt(BLOOM_REFUND);
  int applied=Math.min(refund,Math.max(0,recoveryTicks(p)-saved));
  if(applied>0)data.putInt(BLOOM_REFUND,saved+applied);
  return applied;
 }
 public static void updateCooldown(ServerPlayer p){
  var data=p.getPersistentData();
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
 public static void register(){
  NeoForge.EVENT_BUS.addListener((MobEffectEvent.Added e)->{if(!e.getEntity().level().isClientSide){if(e.getEffectInstance().is(IGNITE))apply(e.getEntity(),false,e.getEffectInstance().getAmplifier());if(e.getEffectInstance().is(BERSERK))apply(e.getEntity(),true,e.getEffectInstance().getAmplifier());}});
  NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Pre e)->{if(e.getEntity().hasEffect(IGNITE)&&e.getNewDamage()>0)e.setNewDamage((float)(e.getNewDamage()*(1+WeaponData.values.vulnerability())));});
  NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->{for(var p:e.getServer().getPlayerList().getPlayers())updateCooldown(p);});
 }
}
