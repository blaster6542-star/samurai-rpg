package server.samurai;
import com.google.gson.*;import java.util.*;
import net.minecraft.resources.ResourceLocation;import net.minecraft.server.packs.resources.*;import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.*;import net.minecraft.world.item.component.ItemAttributeModifiers;import net.minecraft.world.entity.EquipmentSlotGroup;import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.network.RegistryFriendlyByteBuf;import net.minecraft.network.codec.StreamCodec;import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;import net.neoforged.neoforge.common.NeoForge;import net.neoforged.neoforge.event.*;import net.neoforged.neoforge.network.PacketDistributor;import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
/** Numeric equipment data is reloaded and synchronized independently of local TOML settings. */
public final class WeaponData {
 public record Stats(double damage,double speed,int durability,int enchantability,String repair){}
 public record Values(Map<String,Stats> weapons,double armorReduction,double vulnerability,double rageDamage,double rageSpeed,double rageMovement){}
 public static final Map<String,Stats> DEFAULTS=Map.of(
 "flint_katana",new Stats(5,1.8,131,5,"minecraft:flint"),"iron_katana",new Stats(6,1.8,250,14,"minecraft:iron_ingot"),
 "gold_katana",new Stats(4,1.8,32,22,"minecraft:gold_ingot"),"diamond_katana",new Stats(7,1.8,1561,10,"minecraft:diamond"),
 "netherite_katana",new Stats(8,1.8,2031,15,"minecraft:netherite_ingot"),"dawn_katana",new Stats(9,1.8,2031,15,"minecraft:gold_block"),"oni_katana",new Stats(9,1.8,2031,15,"minecraft:crying_obsidian"),
 "sakura_katana",new Stats(9,1.8,2031,15,"minecraft:netherite_ingot"));
 public static volatile Values values=new Values(DEFAULTS,.15,.1,.05,.05,.05);static final Gson G=new Gson();
 public static Stats stats(String key){return values.weapons.get(key);}
 static double number(JsonObject j,String key,double min,double max){return CombatData.number(j,key,min,max);}
 public static Values parse(JsonObject root){
  var map=new HashMap<String,Stats>();var weapons=root.getAsJsonObject("weapons");
  for(String key:DEFAULTS.keySet()){var j=weapons.getAsJsonObject(key);
   if(j==null&&key.equals("sakura_katana")){map.put(key,DEFAULTS.get(key));continue;}
   if(j==null)throw new JsonParseException("Missing weapon "+key);String repair=j.get("repair").getAsString();if(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(repair)))throw new JsonParseException("Unknown repair item "+repair);
   double durability=number(j,"durability",1,1000000),enchant=number(j,"enchantability",0,1000);if(durability!=Math.rint(durability)||enchant!=Math.rint(enchant))throw new JsonParseException("Integer item values required");
   map.put(key,new Stats(number(j,"attack_damage",1,1000),number(j,"attack_speed",.1,20),(int)durability,(int)enchant,repair));
  }
  var p=root.getAsJsonObject("passives");return new Values(Map.copyOf(map),number(p,"ignite_armor_reduction",0,1),number(p,"ignite_damage_taken",0,10),number(p,"berserk_attack_damage_per_stack",0,10),number(p,"berserk_attack_speed_per_stack",0,10),number(p,"berserk_movement_per_stack",0,10));
 }
 public static JsonObject json(Values v){var root=new JsonObject();var all=new JsonObject();for(var e:v.weapons.entrySet()){var s=e.getValue();var j=new JsonObject();j.addProperty("attack_damage",s.damage);j.addProperty("attack_speed",s.speed);j.addProperty("durability",s.durability);j.addProperty("enchantability",s.enchantability);j.addProperty("repair",s.repair);all.add(e.getKey(),j);}root.add("weapons",all);var p=new JsonObject();p.addProperty("ignite_armor_reduction",v.armorReduction);p.addProperty("ignite_damage_taken",v.vulnerability);p.addProperty("berserk_attack_damage_per_stack",v.rageDamage);p.addProperty("berserk_attack_speed_per_stack",v.rageSpeed);p.addProperty("berserk_movement_per_stack",v.rageMovement);root.add("passives",p);return root;}
 public static ItemAttributeModifiers attributes(String key){var s=stats(key);return ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE,new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,s.damage-1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND).add(Attributes.ATTACK_SPEED,new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,s.speed-4,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND).build();}
 public record Sync(String json) implements CustomPacketPayload {
  public static final Type<Sync> TYPE=new Type<>(Samurai.id("weapon_data"));public Type<? extends CustomPacketPayload> type(){return TYPE;}
  public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,v)->b.writeUtf(v.json,32767),b->new Sync(b.readUtf(32767)));
 }
 public static void refresh(net.minecraft.server.level.ServerPlayer p){if(p.getMainHandItem().getItem() instanceof KatanaVariants.MaterialKatana item){var mods=attributes(item.key);for(var entry:mods.modifiers()){var a=p.getAttribute(entry.attribute());if(a!=null){a.removeModifier(entry.modifier().id());a.addTransientModifier(entry.modifier());}}}}
 public static void register(IEventBus bus){
  NeoForge.EVENT_BUS.addListener((ItemAttributeModifierEvent e)->{if(e.getItemStack().getItem() instanceof KatanaVariants.MaterialKatana item)for(var entry:attributes(item.key).modifiers())e.replaceModifier(entry.attribute(),entry.modifier(),entry.slot());});
  bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(Sync.TYPE,Sync.CODEC,(v,c)->c.enqueueWork(()->values=parse(JsonParser.parseString(v.json).getAsJsonObject()))));
  NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e)->e.addListener(new SimpleJsonResourceReloadListener(G,"samurai_weapons"){
   @Override protected void apply(Map<ResourceLocation,JsonElement> data,ResourceManager resources,ProfilerFiller profiler){var j=data.get(Samurai.id("equipment"));if(j==null)throw new JsonParseException("Missing Samurai weapon equipment data");values=parse(j.getAsJsonObject());}
  }));
  NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent e)->{var packet=new Sync(G.toJson(json(values)));if(e.getPlayer()!=null){PacketDistributor.sendToPlayer(e.getPlayer(),packet);refresh(e.getPlayer());}else for(var p:e.getPlayerList().getPlayers()){PacketDistributor.sendToPlayer(p,packet);refresh(p);}});
 }
}
