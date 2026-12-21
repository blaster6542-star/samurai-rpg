package server.samurai;
import net.minecraft.world.effect.*;import net.minecraft.world.entity.*;import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.server.level.ServerPlayer;import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.common.MinecraftForge;import net.minecraftforge.event.entity.living.*;import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.spell_engine.api.spell.registry.SpellRegistry;import net.spell_engine.internals.casting.SpellCaster;
/** Engine PASSIVE/STASH_EFFECT handles attack triggers and stacks. Only custom attributes/cooldown timing live here. */
public final class WeaponPassives {
 public static final RegistryObject<MobEffect> IGNITE=Samurai.EFFECTS.register("ignite",()->new Effect(false));
 public static final RegistryObject<MobEffect> BERSERK=Samurai.EFFECTS.register("berserk",()->new Effect(true));
 static final net.minecraft.resources.ResourceLocation BERSERK_SPELL=Samurai.id("berserk");
 private static final String ACTIVE="server_samurai_berserk_active";
 private static final String BLOOM_REFUND="server_samurai_berserk_bloom_refund";
 public static void init(){}
 static void put(AttributeMap map,Attribute type,String key,double value){Samurai.Bushido.put(map,type,key,value,AttributeModifier.Operation.MULTIPLY_BASE);}
 static void apply(LivingEntity e,boolean rage,int amp){var v=WeaponData.values;var a=e.getAttributes();if(rage){int stacks=amp+1;put(a,Attributes.ATTACK_DAMAGE,"berserk_damage",v.rageDamage()*stacks);put(a,Attributes.ATTACK_SPEED,"berserk_speed",v.rageSpeed()*stacks);put(a,Attributes.MOVEMENT_SPEED,"berserk_movement",v.rageMovement()*stacks);}else Samurai.Bushido.put(a,Attributes.ARMOR,"ignite_armor",-v.armorReduction(),AttributeModifier.Operation.MULTIPLY_TOTAL);}
 public static final class Effect extends MobEffect {
  final boolean rage;Effect(boolean rage){super(rage?MobEffectCategory.BENEFICIAL:MobEffectCategory.HARMFUL,rage?0x8F1535:0xD9773A);this.rage=rage;
   // Jade's Spell Engine bridge reads the synchronized-effect list, even when vanilla particles are hidden.
   if(!rage)net.spell_engine.api.effect.Synchronized.configure(this,true);
  }
  @Override public boolean isDurationEffectTick(int duration,int amplifier){return true;}
  @Override public void applyEffectTick(LivingEntity entity,int amplifier){if(!entity.level().isClientSide)apply(entity,rage,amplifier);}
  @Override public void addAttributeModifiers(net.minecraft.world.entity.LivingEntity entity,AttributeMap attrs,int amplifier){}
  @Override public void removeAttributeModifiers(LivingEntity entity,AttributeMap map,int amplifier){for(var a:java.util.List.of(Attributes.ARMOR,Attributes.ATTACK_DAMAGE,Attributes.ATTACK_SPEED,Attributes.MOVEMENT_SPEED)){var instance=map.getInstance(a);if(instance!=null)for(String key:rage?new String[]{"berserk_damage","berserk_speed","berserk_movement"}:new String[]{"ignite_armor"})instance.removeModifier(server.samurai.forge.AttributesCompat.uuid(Samurai.id(key)));}}
 }
 public static int recoveryTicks(ServerPlayer p){return Math.max(0,Math.round(SpellRegistry.from(p.level()).getHolder(net.minecraft.resources.ResourceKey.create(net.spell_engine.api.spell.registry.SpellRegistry.KEY,BERSERK_SPELL)).orElseThrow().value().cost.cooldown.duration*20));}
 static int retainBloomRefund(ServerPlayer p,int refund){
  if(!p.hasEffect(BERSERK.get()))return refund;
  var data=p.getPersistentData();
  int saved=data.getInt(BLOOM_REFUND);
  int applied=Math.min(refund,Math.max(0,recoveryTicks(p)-saved));
  if(applied>0)data.putInt(BLOOM_REFUND,saved+applied);
  return applied;
 }
 public static void updateCooldown(ServerPlayer p){
  var data=p.getPersistentData();
  boolean active=p.hasEffect(BERSERK.get());
  if(active==data.getBoolean(ACTIVE))return;
  var spell=SpellRegistry.from(p.level()).getHolder(net.minecraft.resources.ResourceKey.create(net.spell_engine.api.spell.registry.SpellRegistry.KEY,BERSERK_SPELL)).orElseThrow();
  int duration=recoveryTicks(p);
  if(active)duration+=p.getEffect(BERSERK.get()).getDuration();
  else duration=Math.max(0,duration-data.getInt(BLOOM_REFUND));
  ((SpellCaster.Player)p).getCooldownManager().set(spell,duration,true);
  data.remove(BLOOM_REFUND);
  data.putBoolean(ACTIVE,active);
 }
 public static void register(){
  MinecraftForge.EVENT_BUS.addListener((MobEffectEvent.Added e)->{if(!e.getEntity().level().isClientSide){if(e.getEffectInstance().getEffect()==IGNITE.get())apply(e.getEntity(),false,e.getEffectInstance().getAmplifier());if(e.getEffectInstance().getEffect()==BERSERK.get())apply(e.getEntity(),true,e.getEffectInstance().getAmplifier());}});
  MinecraftForge.EVENT_BUS.addListener((LivingDamageEvent e)->{if(e.getEntity().hasEffect(IGNITE.get())&&e.getAmount()>0)e.setAmount((float)(e.getAmount()*(1+WeaponData.values.vulnerability())));});
  MinecraftForge.EVENT_BUS.addListener((ServerTickEvent e)->{if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;for(var p:e.getServer().getPlayerList().getPlayers())updateCooldown(p);});
 }
}
