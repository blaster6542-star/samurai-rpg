package server.samurai;
import com.google.gson.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
/** Conditional node values belong to the server datapack, including on remote clients. */
public final class TreeData {
 static final Gson G=new Gson();
 public static volatile Map<String,Double> values=Map.of();
 public static double v(String key){return values.getOrDefault(key,0.0);}
 static Map<String,Double> parse(String text){
  var j=JsonParser.parseString(text).getAsJsonObject();var result=new HashMap<String,Double>();
  for(var e:j.entrySet()){double v=e.getValue().getAsDouble();if(!Double.isFinite(v)||v<0||v>1000)throw new JsonParseException("Invalid Samurai tree value: "+e.getKey());result.put(e.getKey(),v);}
  for(String key:List.of("discipline_reduction","noto_reduction","shinto_debuff_reduction","tenko_armor_ignore","issen_refund","reckless_duration","sunrise_health"))
   if(!result.containsKey(key)||result.get(key)>1)throw new JsonParseException("Invalid fraction: "+key);
  if(result.getOrDefault("third_attack_count",0.0)<1)throw new JsonParseException("third_attack_count must be >= 1");
  result.putIfAbsent("heated_blade_duration",2.0);
  return Map.copyOf(result);
 }
 public record Sync(String json) implements CustomPacketPayload{
  public static final Type<Sync> TYPE=new Type<>(Samurai.id("tree_data"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,v)->b.writeUtf(v.json,16384),b->new Sync(b.readUtf(16384)));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(IEventBus bus){
  bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(Sync.TYPE,Sync.CODEC,(v,c)->c.enqueueWork(()->values=parse(v.json))));
  NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e)->e.addListener(new SimpleJsonResourceReloadListener(G,"samurai_tree"){
   protected void apply(Map<ResourceLocation,JsonElement> data,ResourceManager resources,ProfilerFiller profiler){
    var j=data.get(Samurai.id("nodes"));if(j==null)throw new JsonParseException("Missing Samurai tree nodes.json");
    var parsed=parse(j.toString());
    if(!values.isEmpty()&&!parsed.keySet().containsAll(values.keySet()))throw new JsonParseException("Missing Samurai tree values");
    values=parsed;
   }
  }));
  NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent e)->{
   var packet=new Sync(G.toJson(values));
   if(e.getPlayer()!=null)PacketDistributor.sendToPlayer(e.getPlayer(),packet);
   else for(var p:e.getPlayerList().getPlayers())PacketDistributor.sendToPlayer(p,packet);
  });
 }
}
