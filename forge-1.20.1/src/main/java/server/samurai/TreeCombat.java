package server.samurai;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.effect.*;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.api.spell.registry.SpellRegistry;
import net.spell_engine.api.spell.event.SpellEvents;
import net.spell_engine.internals.container.SpellContainerSource;
import net.spell_engine.internals.casting.SpellCaster;
import static server.samurai.TreeData.v;

/** Native tree spell rewards provide synchronized ownership; events implement conditional melee rules. */
public final class TreeCombat {
 private static final ThreadLocal<Lookup> LOOKUP=new ThreadLocal<>();
 private static final Map<String,ResourceLocation> TREE_IDS=new java.util.concurrent.ConcurrentHashMap<>();
 private static final class Lookup {
  final Player player;Object source;Set<ResourceLocation> ids=Set.of();
  Lookup(Player player){this.player=player;}
 }
 public static boolean has(LivingEntity e,String key){
  if(!(e instanceof Player p))return false;
  var id=TREE_IDS.computeIfAbsent(key,k->Samurai.id("tree_"+k));
  var spells=SpellContainerSource.passiveSpellsOf(p);var lookup=LOOKUP.get();
  if(lookup!=null&&lookup.player==p){
   if(lookup.source!=spells){
    var ids=new HashSet<ResourceLocation>();
    for(var spell:spells)spell.unwrapKey().ifPresent(k->ids.add(k.location()));
    lookup.ids=ids;lookup.source=spells;
   }
   return lookup.ids.contains(id);
  }
  for(var spell:spells)if(spell.is(id))return true;
  return false;
 }
 public static double noto(LivingEntity p){return CombatData.values.notoMultiplier()+(has(p,"noto_mastery")?v("noto_bonus"):0);}
 public static boolean isFocusSpell(ResourceLocation id){
  return id.getNamespace().equals(Samurai.ID)&&switch(id.getPath()){case "issen","tenko","full_moon"->true;default->false;};
 }
 public static double haste(LivingEntity p,Spell spell){
  if(!p.hasEffect(Samurai.NOTO.get())||!has(p,"noto_focus"))return 1;
  return SpellRegistry.from(p.level()).getResourceKey(spell).filter(key->isFocusSpell(key.location())).isPresent()?1+v("noto_haste"):1;
 }
 public static double bushidoPower(LivingEntity p){return has(p,"bushido_mastery")?1+v("bushido_bonus"):1;}
 public static double reach(Player p,net.minecraft.world.item.ItemStack item){return CombatCompat.melee(item)&&p.hasEffect(Samurai.BUSHIDO.get())&&has(p,"bushido_presence")?v("bushido_reach"):0;}
 public static double moon(LivingEntity p){return has(p,"moon_great")?1+v("moon_range"):1;}
 public static boolean piercing(){var a=Combat.context();return a!=null&&a.call!=null&&a.call.spell().is(Samurai.id("tenko"))&&has(a.player,"tenko_pierce");}
 static int ticks(String key){return Math.max(1,(int)Math.round(v(key)*20));}
 static final Map<UUID,Integer> swings=new HashMap<>(),kills=new HashMap<>();
 static final Map<UUID,Boolean> below=new HashMap<>();
 static final Map<UUID,Float> shields=new HashMap<>();
 public static boolean cooldown(ServerPlayer p,String key,String duration){
  long time=p.serverLevel().getGameTime();var persisted=p.getPersistentData().getCompound("PlayerPersisted");var timers=persisted.getCompound("samurai_tree_cooldowns");
  if(time<timers.getLong(key))return false;timers.putLong(key,time+ticks(duration));persisted.put("samurai_tree_cooldowns",timers);p.getPersistentData().put("PlayerPersisted",persisted);return true;
 }
 public static double basic(ServerPlayer p){
  if(!has(p,"heated_blade")){swings.remove(p.getUUID());p.removeEffect(Samurai.TREE_HEATED_BLADE.get());return 1;}
  if(p.hasEffect(Samurai.TREE_HEATED_BLADE.get())){
   p.removeEffect(Samurai.TREE_HEATED_BLADE.get());swings.remove(p.getUUID());return 1+v("third_attack_bonus");
  }
  int n=swings.merge(p.getUUID(),1,Integer::sum),count=Math.max(1,(int)v("third_attack_count"));
  if(count==1){swings.remove(p.getUUID());return 1+v("third_attack_bonus");}
  if(n>=count-1){
   swings.remove(p.getUUID());
   p.addEffect(new MobEffectInstance(Samurai.TREE_HEATED_BLADE.get(),ticks("heated_blade_duration"),0,false,false,true));
   p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,p.getX(),p.getY()+1,p.getZ(),8,.25,.2,.25,.01);
   p.serverLevel().playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvents.FIRECHARGE_USE,net.minecraft.sounds.SoundSource.PLAYERS,.3f,1.5f);
  }return 1;
 }
 public static void beforeCast(ServerPlayer p,String skill){
  if(skill.equals("issen")){kills.remove(p.getUUID());if(has(p,"issen_light"))p.addEffect(new MobEffectInstance(Samurai.TREE_LIGHT.get(),ticks("issen_invulnerability"),0,false,false,true));}
  if(List.of("issen","tenko","full_moon","parry_counter").contains(skill)&&has(p,"discipline")&&cooldown(p,"discipline","discipline_cooldown"))
   p.addEffect(new MobEffectInstance(Samurai.TREE_DISCIPLINE.get(),ticks("discipline_duration"),0,false,false,true));
 }
 public static void afterCast(ServerPlayer p,String skill){
  if(skill.equals("shinto_mekkyaku")&&p.hasEffect(Samurai.SHINTO.get())){
   if(has(p,"shinto_wind")){
    clearShield(p);float amount=(float)(p.getMaxHealth()*v("shinto_absorption"));
    // 1.20.1 absorption is uncapped; ownership accounting remains below.
    p.setAbsorptionAmount(p.getAbsorptionAmount()+amount);shields.put(p.getUUID(),amount);
    p.addEffect(new MobEffectInstance(Samurai.TREE_WIND.get(),p.getEffect(Samurai.SHINTO.get()).getDuration(),0,false,false,true));
   }
   if(has(p,"shinto_peace"))for(var effect:List.copyOf(p.getActiveEffects()))if(effect.getEffect().getCategory()==MobEffectCategory.HARMFUL)shorten(p,effect);
  }
 }
 public static void shorten(LivingEntity entity,MobEffectInstance effect){
  if(!entity.level().isClientSide&&entity.hasEffect(Samurai.SHINTO.get())&&has(entity,"shinto_peace")&&effect.getEffect().getCategory()==MobEffectCategory.HARMFUL&&!effect.isInfiniteDuration()){
   ((server.samurai.mixin.TreeEffectAccessor)(Object)effect).samurai$duration(Math.max(1,(int)Math.ceil(effect.getDuration()*(1-v("shinto_debuff_reduction")))));
  }
 }
 public static MobEffectInstance incomingEffect(LivingEntity entity,MobEffectInstance original){
  if(entity.level().isClientSide)return original;
  if(original.getEffect()==Samurai.BUSHIDO.get()&&has(entity,"bushido_reckless")&&!original.isInfiniteDuration()){
   var copy=new MobEffectInstance(original);((server.samurai.mixin.TreeEffectAccessor)(Object)copy).samurai$duration(Math.max(1,(int)Math.round(copy.getDuration()*v("reckless_duration"))));return copy;
  }
  if(original.getEffect().getCategory()==MobEffectCategory.HARMFUL&&entity.hasEffect(Samurai.SHINTO.get())&&has(entity,"shinto_peace")){
   var copy=new MobEffectInstance(original);shorten(entity,copy);return copy;
  }
  return original;
 }
 static void clearShield(ServerPlayer p){
  Float remaining=shields.remove(p.getUUID());
  if(remaining!=null)p.setAbsorptionAmount(Math.max(0,p.getAbsorptionAmount()-remaining));
  p.removeEffect(Samurai.TREE_WIND.get());
 }
 public static void roll(ServerPlayer p){
  if(has(p,"retreat"))for(String key:List.of("noto","issen"))reduce(p,key,ticks("roll_cooldown_reduction"),0);
  if(has(p,"flow")&&cooldown(p,"flow","roll_buff_cooldown"))p.addEffect(new MobEffectInstance(Samurai.TREE_FLOW.get(),ticks("roll_buff_duration"),0,false,false,true));
 }
 public static void reduce(ServerPlayer p,String key,int ticks,double fraction){
  var spell=SpellRegistry.from(p.level()).getHolder(net.minecraft.resources.ResourceKey.create(net.spell_engine.api.spell.registry.SpellRegistry.KEY,Samurai.id(key))).orElseThrow();var cd=((SpellCaster.Player)p).getCooldownManager();
  int left=cd.getCooldownDuration(spell);if(left>0)cd.set(spell,Math.max(0,(int)Math.round(left*(1-fraction))-ticks));
 }
 public static void finishIssen(ServerPlayer p){if(kills.remove(p.getUUID())!=null)reduce(p,"issen",0,v("issen_refund"));}
 static void put(LivingEntity p,Attribute attribute,String id,double amount){Samurai.Bushido.put(p.getAttributes(),attribute,id,amount,AttributeModifier.Operation.MULTIPLY_TOTAL);}
 public static void tick(ServerPlayer p){
  var previous=LOOKUP.get();LOOKUP.set(new Lookup(p));
  try{tickOwned(p);}finally{if(previous==null)LOOKUP.remove();else LOOKUP.set(previous);}
 }
 private static void tickOwned(ServerPlayer p){
  if(!has(p,"discipline"))p.removeEffect(Samurai.TREE_DISCIPLINE.get());
  if(!has(p,"flow"))p.removeEffect(Samurai.TREE_FLOW.get());
  if(!CriticalCompat.available()||!has(p,"sunrise"))p.removeEffect(Samurai.TREE_SUNRISE.get());
  if(!has(p,"issen_light"))p.removeEffect(Samurai.TREE_LIGHT.get());
  boolean discipline=p.hasEffect(Samurai.TREE_DISCIPLINE.get())&&has(p,"discipline"),flow=p.hasEffect(Samurai.TREE_FLOW.get())&&has(p,"flow"),sunrise=p.hasEffect(Samurai.TREE_SUNRISE.get())&&has(p,"sunrise");
  put(p,Attributes.MOVEMENT_SPEED,"tree_discipline",discipline?v("discipline_speed"):0);
  put(p,Attributes.ATTACK_DAMAGE,"tree_flow_damage",flow?v("roll_damage"):0);put(p,Attributes.ATTACK_SPEED,"tree_flow_speed",flow?v("roll_speed"):0);
  put(p,Attributes.ATTACK_SPEED,"tree_reckless",p.hasEffect(Samurai.BUSHIDO.get())&&has(p,"bushido_reckless")?v("reckless_speed"):0);
  if(p.hasEffect(Samurai.BUSHIDO.get()))CombatData.bushido(p);
  else {
   CombatData.points(p.getAttributes(),"chance","crit_chance",sunrise?v("sunrise_crit_chance"):0);
   CombatData.points(p.getAttributes(),"damage","crit_damage",sunrise?v("sunrise_crit_damage"):0);
  }
  if(shields.containsKey(p.getUUID())&&(!p.hasEffect(Samurai.SHINTO.get())||!has(p,"shinto_wind")))clearShield(p);
  if(!has(p,"heated_blade")){swings.remove(p.getUUID());p.removeEffect(Samurai.TREE_HEATED_BLADE.get());}
  boolean low=p.getHealth()<p.getMaxHealth()*v("sunrise_health"),was=below.getOrDefault(p.getUUID(),low);
  if(low&&!was&&p.isAlive()&&CriticalCompat.available()&&has(p,"sunrise")&&cooldown(p,"sunrise","sunrise_cooldown"))p.addEffect(new MobEffectInstance(Samurai.TREE_SUNRISE.get(),ticks("sunrise_duration"),0,false,false,true));
  below.put(p.getUUID(),low);
 }
 static void incoming(LivingHurtEvent e){
  if(!(e.getEntity() instanceof ServerPlayer p)||e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))return;
  if(p.hasEffect(Samurai.TREE_LIGHT.get())&&has(p,"issen_light")){e.setCanceled(true);return;}
  double factor=1;
  if(p.hasEffect(Samurai.TREE_DISCIPLINE.get())&&has(p,"discipline"))factor*=1-v("discipline_reduction");
  if(p.hasEffect(Samurai.NOTO.get())&&has(p,"noto_still"))factor*=1-v("noto_reduction");
  if(p.hasEffect(Samurai.BUSHIDO.get())&&has(p,"bushido_reckless"))factor*=1+v("reckless_damage_taken");
  e.setAmount((float)(e.getAmount()*factor));
 }
 static void clear(ServerPlayer p){swings.remove(p.getUUID());kills.remove(p.getUUID());below.remove(p.getUUID());p.removeEffect(Samurai.TREE_HEATED_BLADE.get());clearShield(p);}
 public static void register(){
  MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH,TreeCombat::incoming);
  MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent e)->{
   var a=Combat.context();if(a!=null&&a.call!=null&&e.getSource().getEntity()==a.player&&a.call.spell().is(Samurai.id("issen"))&&has(a.player,"issen_chain")&&e.getEntity()!=a.player)kills.put(a.player.getUUID(),1);
   if(e.getEntity() instanceof ServerPlayer p)clear(p);
  });
  MinecraftForge.EVENT_BUS.addListener((server.samurai.forge.DamageFinishedEvent e)->{
   if(e.getEntity() instanceof ServerPlayer p){
    var id=p.getUUID();if(shields.containsKey(id))shields.computeIfPresent(id,(k,amount)->Math.max(0,Math.min(p.getAbsorptionAmount(),amount-e.getAbsorbedDamage())));
    tick(p);
   }
  });
  MinecraftForge.EVENT_BUS.addListener((ServerTickEvent e)->{if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;for(var p:e.getServer().getPlayerList().getPlayers())tick(p);});
  MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{if(e.getEntity() instanceof ServerPlayer p)clear(p);});
  SpellEvents.SPELL_CAST.register(e->{if(e.caster() instanceof ServerPlayer p&&e.spell().is(Samurai.id("issen")))finishIssen(p);});
  if(net.minecraftforge.fml.ModList.get().isLoaded("combat_roll"))TreeRoll.register();
 }
}
