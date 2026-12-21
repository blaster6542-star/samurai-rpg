package server.samurai;
import com.google.gson.*;import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;import net.minecraft.server.packs.resources.*;import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.*;import net.minecraft.world.item.component.ItemAttributeModifiers;import net.minecraft.world.entity.EquipmentSlotGroup;import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.network.RegistryFriendlyByteBuf;import net.minecraft.network.codec.StreamCodec;import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;


/** Server datapack authority, synchronized tooltips and equipped attributes. */
public final class ArmorData {
 private static final List<Holder<Attribute>> DEFENSE_ATTRIBUTES = List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS);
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
  for(String key:DEFAULTS.keySet()){var j=sets.getAsJsonObject(key);if(j==null)throw new JsonParseException("Missing armor "+key);String repair=j.get("repair").getAsString();if(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(repair)))throw new JsonParseException("Unknown repair item "+repair);
   var defense=new ArrayList<Integer>();for(String part:List.of("helmet","chestplate","leggings","boots"))defense.add(integer(j.getAsJsonObject("defense"),part,0,1000));
   map.put(key,new Stats(List.copyOf(defense),n(j,"toughness_per_piece",0,1000),n(j,"attack_damage_per_piece",0,10),n(j,"attack_speed_per_piece",0,10),n(j,"movement_speed_per_piece",0,10),integer(j,"durability_multiplier",1,10000),integer(j,"enchantability",0,1000),repair));
  }return Map.copyOf(map);
 }
 public static JsonObject json(Map<String,Stats> values){var root=new JsonObject();var all=new JsonObject();for(var e:values.entrySet()){var s=e.getValue();var j=new JsonObject();var defense=new JsonObject();var parts=List.of("helmet","chestplate","leggings","boots");for(int i=0;i<4;i++)defense.addProperty(parts.get(i),s.defense.get(i));j.add("defense",defense);j.addProperty("toughness_per_piece",s.toughness);j.addProperty("attack_damage_per_piece",s.damage);j.addProperty("attack_speed_per_piece",s.speed);j.addProperty("movement_speed_per_piece",s.movement);j.addProperty("durability_multiplier",s.durability);j.addProperty("enchantability",s.enchantability);j.addProperty("repair",s.repair);all.add(e.getKey(),j);}root.add("sets",all);return root;}
 private static ResourceLocation defenseId(ArmorItem.Type type) {
  return ResourceLocation.withDefaultNamespace("armor." + type.getName());
 }

 private static ResourceLocation pieceId(String key, ArmorItem.Type type) {
  return Samurai.id(key + "_" + type.getName());
 }

 public static ItemAttributeModifiers attributes(String key, ArmorItem.Type type) {
  var stats = stats(key);
  var modifiers = ItemAttributeModifiers.builder();
  var defenseId = defenseId(type);
  var bonusId = pieceId(key, type);
  var slot = EquipmentSlotGroup.bySlot(type.getSlot());
  modifiers.add(Attributes.ARMOR, new AttributeModifier(defenseId, stats.defense.get(SamuraiArmor.PARTS.indexOf(type)), AttributeModifier.Operation.ADD_VALUE), slot);
  modifiers.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(defenseId, stats.toughness, AttributeModifier.Operation.ADD_VALUE), slot);
  modifiers.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(bonusId, stats.damage, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
  modifiers.add(Attributes.ATTACK_SPEED, new AttributeModifier(bonusId, stats.speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
  modifiers.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(bonusId, stats.movement, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
  return modifiers.build();
 }
 public record Sync(String json) implements CustomPacketPayload {
  public static final Type<Sync> TYPE=new Type<>(Samurai.id("armor_data"));public Type<? extends CustomPacketPayload> type(){return TYPE;}
  public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,v)->b.writeUtf(v.json,32767),b->new Sync(b.readUtf(32767)));
 }
 public static void refresh(ServerPlayer player) {
  for (var type : SamuraiArmor.PARTS) {
   var slot = type.getSlot();
   var stack = player.getItemBySlot(slot);
   if (!(stack.getItem() instanceof SamuraiArmor.Piece piece)) continue;

   var pieceId = pieceId(piece.key, type);
   var owned = new HashMap<Holder<Attribute>, ResourceLocation>();
   for (var entry : piece.samuraiAttributes().modifiers()) {
    owned.put(entry.attribute(), entry.modifier().id());
    var instance = player.getAttribute(entry.attribute());
    if (instance == null) continue;
    instance.removeModifier(entry.modifier().id());
    // Older Armor Balance versions can still apply defense under the original Samurai ID.
    if (DEFENSE_ATTRIBUTES.contains(entry.attribute())) instance.removeModifier(pieceId);
   }
   stack.forEachModifier(slot, (attribute, modifier) -> {
    var id = modifier.id();
    if (!id.equals(owned.get(attribute)) && !(id.equals(pieceId) && DEFENSE_ATTRIBUTES.contains(attribute))) return;
    var instance = player.getAttribute(attribute);
    if (instance != null) instance.addTransientModifier(modifier);
   });
  }
 }

 public static ItemAttributeModifiers attributesForStack(SamuraiArmor.Piece piece, ItemAttributeModifiers original) {
  var type = piece.getType();
  var legacyId = pieceId(piece.key, type);
  var builder = ItemAttributeModifiers.builder();
  for (var entry : original.modifiers()) {
   if (DEFENSE_ATTRIBUTES.contains(entry.attribute()) && entry.modifier().id().equals(legacyId)) continue;
   if (entry.attribute().equals(Attributes.KNOCKBACK_RESISTANCE) && entry.modifier().id().equals(defenseId(type))) continue;
   builder.add(entry.attribute(), entry.modifier(), entry.slot());
  }
  var result = builder.build().withTooltip(original.showInTooltip());
  for (var entry : piece.samuraiAttributes().modifiers()) {
   result = result.withModifierAdded(entry.attribute(), entry.modifier(), entry.slot());
  }
  return result;
 }

 public static void register(){
  net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(Sync.TYPE,Sync.CODEC);
  net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.SERVER_DATA).registerReloadListener(new SamuraiDataReloadListener(G,"samurai_armor"){
   @Override protected void apply(Map<ResourceLocation,JsonElement> data,ResourceManager resources,ProfilerFiller profiler){var j=data.get(Samurai.id("equipment"));if(j==null)throw new JsonParseException("Missing Samurai armor equipment data");values=parse(j.getAsJsonObject());}
  });
  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player,joined)->{
   net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player,new Sync(G.toJson(json(values))));
   refresh(player);
  });
  net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server->
   server.getPlayerList().getPlayers().forEach(ArmorData::normalizeCriticalPoints));
 }
 /** The native set owns activation/value. Correct its additive points for Critical Strike's innate multipliers. */
 public static void normalizeCriticalPoints(net.minecraft.world.entity.player.Player p){
  var holder=Samurai.Bushido.crit("damage");if(holder==null)return;var a=p.getAttribute(holder);if(a==null)return;
  var id=Samurai.id("crimson_moon_critical_points");var correction=Samurai.id("armor_critical_normalization");var set=a.getModifier(id);
  if(set==null||set.operation()!=AttributeModifier.Operation.ADD_VALUE){a.removeModifier(correction);}
  else{double baseFactor=1,total=1;for(var m:a.getModifiers())if(!m.id().equals(correction)&&!m.id().equals(Samurai.id("crit_damage"))){switch(m.operation()){case ADD_MULTIPLIED_BASE->baseFactor+=m.amount();case ADD_MULTIPLIED_TOTAL->total*=1+m.amount();default->{}}}
   double scale=baseFactor*total;double value=scale>0?set.amount()/scale-set.amount():0;
   var old=a.getModifier(correction);if(old==null||old.amount()!=value){a.removeModifier(correction);a.addTransientModifier(new AttributeModifier(correction,value,AttributeModifier.Operation.ADD_VALUE));}
  }
  if(p.hasEffect(Samurai.BUSHIDO))CombatData.bushido(p);
 }
 public static void receive(Sync packet){values=parse(JsonParser.parseString(packet.json).getAsJsonObject());}

}
