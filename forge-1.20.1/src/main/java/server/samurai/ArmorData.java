package server.samurai;
import com.google.gson.*;import java.util.*;
import net.minecraft.resources.ResourceLocation;import net.minecraft.server.packs.resources.*;import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.*;import net.spell_engine.api.item.ItemAttributeModifiers;import net.spell_engine.api.item.ItemAttributeModifiers.Slot;import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.network.FriendlyByteBuf;import server.samurai.forge.StreamCodec;import server.samurai.forge.CustomPacketPayload;
import net.minecraftforge.eventbus.api.IEventBus;import net.minecraftforge.common.MinecraftForge;import net.minecraftforge.event.*;import server.samurai.forge.PacketDistributor;import server.samurai.forge.RegisterPayloadHandlersEvent;

/** Server datapack authority, synchronized tooltips and real equipped NeoForge attributes. */
public final class ArmorData {
 public record Stats(List<Integer> defense,double toughness,double damage,double speed,double movement,int durability,int enchantability,String repair){}
 public static final Map<String,Stats> DEFAULTS=Map.of(
  "samurai",new Stats(List.of(2,4,4,1),0,.02,.02,0,15,9,"minecraft:iron_ingot"),
  "master_samurai",new Stats(List.of(2,6,5,2),0,.035,.025,0,25,12,"minecraft:gold_ingot"),
  "netherite_samurai",new Stats(List.of(2,6,5,2),1,.04,.03,0,37,15,"minecraft:netherite_ingot"),
  "crimson_moon",new Stats(List.of(4,9,7,4),2.5,.06,.02,0,40,18,"minecraft:netherite_ingot"),
  "black_oni",new Stats(List.of(3,7,6,2),1,.04,.04,0,40,18,"minecraft:netherite_ingot"));
 public static volatile Map<String,Stats> values=DEFAULTS;static final Gson G=new Gson();
 public static Stats stats(String key){return values.get(key);}
 static double n(JsonObject j,String key,double min,double max){return CombatData.number(j,key,min,max);}
 static int integer(JsonObject j,String key,int min,int max){double v=n(j,key,min,max);if(v!=Math.rint(v))throw new JsonParseException("Integer required: "+key);return(int)v;}
 public static Map<String,Stats> parse(JsonObject root){var map=new HashMap<String,Stats>();var sets=root.getAsJsonObject("sets");
  for(String key:DEFAULTS.keySet()){var j=sets.getAsJsonObject(key);if(j==null)throw new JsonParseException("Missing armor "+key);String repair=j.get("repair").getAsString();if(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(new ResourceLocation(repair)))throw new JsonParseException("Unknown repair item "+repair);
   var defense=new ArrayList<Integer>();for(String part:List.of("helmet","chestplate","leggings","boots"))defense.add(integer(j.getAsJsonObject("defense"),part,0,1000));
   map.put(key,new Stats(List.copyOf(defense),n(j,"toughness_per_piece",0,1000),n(j,"attack_damage_per_piece",0,10),n(j,"attack_speed_per_piece",0,10),n(j,"movement_speed_per_piece",0,10),integer(j,"durability_multiplier",1,10000),integer(j,"enchantability",0,1000),repair));
  }return Map.copyOf(map);
 }
 public static JsonObject json(Map<String,Stats> values){var root=new JsonObject();var all=new JsonObject();for(var e:values.entrySet()){var s=e.getValue();var j=new JsonObject();var defense=new JsonObject();var parts=List.of("helmet","chestplate","leggings","boots");for(int i=0;i<4;i++)defense.addProperty(parts.get(i),s.defense.get(i));j.add("defense",defense);j.addProperty("toughness_per_piece",s.toughness);j.addProperty("attack_damage_per_piece",s.damage);j.addProperty("attack_speed_per_piece",s.speed);j.addProperty("movement_speed_per_piece",s.movement);j.addProperty("durability_multiplier",s.durability);j.addProperty("enchantability",s.enchantability);j.addProperty("repair",s.repair);all.add(e.getKey(),j);}root.add("sets",all);return root;}
 public static ItemAttributeModifiers attributes(String key,ArmorItem.Type type){var s=stats(key);var b=ItemAttributeModifiers.builder();var id=Samurai.id(key+"_"+type.getName());var slot=Slot.forEquipmentSlot(type.getSlot());
  b.add(Attributes.ARMOR,server.samurai.forge.AttributesCompat.modifier(id,s.defense.get(SamuraiArmor.PARTS.indexOf(type)),AttributeModifier.Operation.ADDITION),slot);
  b.add(Attributes.ARMOR_TOUGHNESS,server.samurai.forge.AttributesCompat.modifier(id,s.toughness,AttributeModifier.Operation.ADDITION),slot);
  b.add(Attributes.ATTACK_DAMAGE,server.samurai.forge.AttributesCompat.modifier(id,s.damage,AttributeModifier.Operation.MULTIPLY_BASE),slot);
  b.add(Attributes.ATTACK_SPEED,server.samurai.forge.AttributesCompat.modifier(id,s.speed,AttributeModifier.Operation.MULTIPLY_BASE),slot);
  b.add(Attributes.MOVEMENT_SPEED,server.samurai.forge.AttributesCompat.modifier(id,s.movement,AttributeModifier.Operation.MULTIPLY_BASE),slot);return b.build();
 }
 public record Sync(String json) implements CustomPacketPayload {
  public static final Type<Sync> TYPE=new Type<>(Samurai.id("armor_data"),Sync.class);public Type<? extends CustomPacketPayload> type(){return TYPE;}
  public static final StreamCodec<FriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,v)->b.writeUtf(v.json,32767),b->new Sync(b.readUtf(32767)));
 }
 public static void refresh(net.minecraft.server.level.ServerPlayer p){for(var type:SamuraiArmor.PARTS)if(p.getItemBySlot(type.getSlot()).getItem() instanceof SamuraiArmor.Piece item)for(var entry:attributes(item.key,type).modifiers()){var a=p.getAttribute(entry.attributeValue());if(a!=null){a.removeModifier(entry.modifier().getId());a.addTransientModifier(entry.modifier());}}}
 public static void register(IEventBus bus){
  bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(Sync.TYPE,Sync.CODEC,(v,c)->c.enqueueWork(()->values=parse(JsonParser.parseString(v.json).getAsJsonObject()))));
  MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e)->e.addListener(new SimpleJsonResourceReloadListener(G,"samurai_armor"){
   @Override protected void apply(Map<ResourceLocation,JsonElement> data,ResourceManager resources,ProfilerFiller profiler){var j=data.get(Samurai.id("equipment"));if(j==null)throw new JsonParseException("Missing Samurai armor equipment data");values=parse(j.getAsJsonObject());}
  }));
  MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent e)->{var packet=new Sync(G.toJson(json(values)));if(e.getPlayer()!=null){PacketDistributor.sendToPlayer(e.getPlayer(),packet);refresh(e.getPlayer());}else for(var p:e.getPlayerList().getPlayers()){PacketDistributor.sendToPlayer(p,packet);refresh(p);}});
  MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.PlayerTickEvent e)->{if(e.phase==net.minecraftforge.event.TickEvent.Phase.END&&!e.player.level().isClientSide)normalizeCriticalPoints(e.player);});
 }
 /** The native set owns activation/value. Correct its additive points for Critical Strike's innate multipliers. */
 public static void normalizeCriticalPoints(net.minecraft.world.entity.player.Player p){
  var holder=Samurai.Bushido.crit("damage");if(holder==null)return;var a=p.getAttribute(holder);if(a==null)return;
  var id=Samurai.id("crimson_moon_critical_points");var correction=Samurai.id("armor_critical_normalization");var set=a.getModifier(server.samurai.forge.AttributesCompat.uuid(id));
  if(set==null||set.getOperation()!=AttributeModifier.Operation.ADDITION){a.removeModifier(server.samurai.forge.AttributesCompat.uuid(correction));}
  else{double baseFactor=1,total=1;for(var m:a.getModifiers())if(!net.spell_engine.utils.AttributeModifierUtil.idOf(m).equals(correction)&&!net.spell_engine.utils.AttributeModifierUtil.idOf(m).equals(Samurai.id("crit_damage"))){switch(m.getOperation()){case MULTIPLY_BASE->baseFactor+=m.getAmount();case MULTIPLY_TOTAL->total*=1+m.getAmount();default->{}}}
   double scale=baseFactor*total;double value=scale>0?set.getAmount()/scale-set.getAmount():0;
   var old=a.getModifier(server.samurai.forge.AttributesCompat.uuid(correction));if(old==null||old.getAmount()!=value){a.removeModifier(server.samurai.forge.AttributesCompat.uuid(correction));a.addTransientModifier(server.samurai.forge.AttributesCompat.modifier(correction,value,AttributeModifier.Operation.ADDITION));}
  }
  if(p.hasEffect(Samurai.BUSHIDO.get()))CombatData.bushido(p);
 }
}
