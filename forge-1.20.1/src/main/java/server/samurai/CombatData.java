package server.samurai;

import com.google.gson.*;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import server.samurai.forge.StreamCodec;
import server.samurai.forge.CustomPacketPayload;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import server.samurai.forge.PacketDistributor;
import server.samurai.forge.RegisterPayloadHandlersEvent;

/** Datapack-owned special melee geometry and buff attributes. Spell Engine owns spells/costs. */
public final class CombatData {
 public record Values(double dashDistance,double thrustReach,double moonReach,double moonAngle,
   double parryAngle,double notoMultiplier,double attackDamage,double attackSpeed,
   double movementSpeed,double critChance,double critDamage) {}
 public static final Values DEFAULT=new Values(8,3.5,2,150,180,1.5,.07,.07,.07,7,7);
 public static volatile Values values=DEFAULT;
 static final Gson G=new Gson();
 static double number(JsonObject j,String key,double min,double max){
  if(!j.has(key))throw new JsonParseException("Missing Samurai combat value: "+key);
  double v=j.get(key).getAsDouble();
  if(!Double.isFinite(v)||v<min||v>max)throw new JsonParseException("Invalid Samurai combat value: "+key);
  return v;
 }
 public static Values parse(JsonObject j){return new Values(number(j,"dash_distance",0,64),number(j,"thrust_reach",0,16),
  number(j,"moon_reach",0,16),number(j,"moon_angle",0,360),number(j,"parry_angle",0,360),
  number(j,"noto_multiplier",0,100),number(j,"attack_damage",0,10),number(j,"attack_speed",0,10),
  number(j,"movement_speed",0,10),number(j,"crit_chance_points",0,1000),number(j,"crit_damage_points",0,1000));}
 public static JsonObject json(Values v){var j=new JsonObject();
  String[] keys={"dash_distance","thrust_reach","moon_reach","moon_angle","parry_angle","noto_multiplier","attack_damage","attack_speed","movement_speed","crit_chance_points","crit_damage_points"};
  double[] vals={v.dashDistance,v.thrustReach,v.moonReach,v.moonAngle,v.parryAngle,v.notoMultiplier,v.attackDamage,v.attackSpeed,v.movementSpeed,v.critChance,v.critDamage};
  for(int i=0;i<keys.length;i++)j.addProperty(keys[i],vals[i]);return j;
 }
 public record Sync(String json) implements CustomPacketPayload {
  public static final Type<Sync> TYPE=new Type<>(Samurai.id("combat_data"),Sync.class);
  public static final StreamCodec<FriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,v)->b.writeUtf(v.json,8192),b->new Sync(b.readUtf(8192)));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(IEventBus bus){
  bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(Sync.TYPE,Sync.CODEC,(v,c)->c.enqueueWork(()->values=parse(JsonParser.parseString(v.json).getAsJsonObject()))));
  MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e)->e.addListener(new SimpleJsonResourceReloadListener(G,"samurai_combat"){
   @Override protected void apply(Map<ResourceLocation,JsonElement> data,ResourceManager resources,ProfilerFiller profiler){
    var entry=data.get(Samurai.id("skills"));
    if(entry==null)throw new JsonParseException("Missing samurai_rpg:samurai_combat/skills.json");
    values=parse(entry.getAsJsonObject());
   }
  }));
  MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent e)->{
   var packet=new Sync(G.toJson(json(values)));
   if(e.getPlayer()!=null)PacketDistributor.sendToPlayer(e.getPlayer(),packet);
   else for(var p:e.getPlayerList().getPlayers()){PacketDistributor.sendToPlayer(p,packet);if(p.hasEffect(Samurai.BUSHIDO.get()))bushido(p);}
  });
  MinecraftForge.EVENT_BUS.addListener((MobEffectEvent.Added e)->{if(e.getEffectInstance().getEffect()==Samurai.BUSHIDO.get()&&!e.getEntity().level().isClientSide)bushido(e.getEntity());});
 }
 private static final java.util.Map<LivingEntity,BushidoCalculation> BUSHIDO_CACHE=new java.util.WeakHashMap<>();
 public static void bushido(LivingEntity entity){var attrs=entity.getAttributes();var v=values;double factor=TreeCombat.bushidoPower(entity);
  boolean sunrise=entity.hasEffect(Samurai.TREE_SUNRISE.get())&&TreeCombat.has(entity,"sunrise");
  double chance=v.critChance*factor+(sunrise?TreeData.v("sunrise_crit_chance"):0),damage=v.critDamage*factor+(sunrise?TreeData.v("sunrise_crit_damage"):0);
  var cache=BUSHIDO_CACHE.computeIfAbsent(entity,k->new BushidoCalculation());
  if(cache.matches(attrs,v,factor,chance,damage))return;
  Samurai.Bushido.put(attrs,Attributes.ATTACK_DAMAGE,"attack_damage",v.attackDamage*factor,AttributeModifier.Operation.MULTIPLY_TOTAL);
  Samurai.Bushido.put(attrs,Attributes.ATTACK_SPEED,"attack_speed",v.attackSpeed*factor,AttributeModifier.Operation.MULTIPLY_TOTAL);
  Samurai.Bushido.put(attrs,Attributes.MOVEMENT_SPEED,"speed",v.movementSpeed*factor,AttributeModifier.Operation.MULTIPLY_TOTAL);
  points(attrs,"chance","crit_chance",chance);
  points(attrs,"damage","crit_damage",damage);
  cache.capture(attrs,v,factor,chance,damage);
 }
 static void points(AttributeMap attrs,String attribute,String name,double points){
  var holder=Samurai.Bushido.crit(attribute);if(holder==null)return;var instance=attrs.getInstance(holder);if(instance==null)return;
  // Vanilla additive values also inherit the innate +50% critical-damage multiplier.
  // Normalize against other modifiers so the final delta is exactly percentage points.
  double base=instance.getBaseValue(),multipliedBase=0,total=1;
  var ownId=Samurai.id(name);
  for(var m:instance.getModifiers())if(!net.spell_engine.utils.AttributeModifierUtil.idOf(m).equals(ownId))switch(m.getOperation()){
   case ADDITION->base+=m.getAmount();case MULTIPLY_BASE->multipliedBase+=m.getAmount();case MULTIPLY_TOTAL->total*=1+m.getAmount();
  }
  double without=base*(1+multipliedBase)*total;
  Samurai.Bushido.put(attrs,holder,name,without>0?points/without:0,AttributeModifier.Operation.MULTIPLY_TOTAL);
 }
}
