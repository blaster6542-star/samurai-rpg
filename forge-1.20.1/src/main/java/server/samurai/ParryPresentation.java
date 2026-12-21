package server.samurai;
import java.util.*;import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.FriendlyByteBuf;import server.samurai.forge.StreamCodec;
import server.samurai.forge.CustomPacketPayload;
import server.samurai.forge.PacketDistributor;
import server.samurai.forge.RegisterPayloadHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.spell_engine.utils.AnimationHelper;import net.spell_engine.api.spell.fx.PlayerAnimation;
import net.spell_engine.internals.casting.SpellCast;

/** Server-authored presentation state; never swaps inventory or changes parry rules. */
public final class ParryPresentation {
 public static final int SAKURA_COUNTER_PHASE=3;
 public record Motion(int actor,int phase) implements CustomPacketPayload {
  public static final Type<Motion> TYPE=new Type<>(Samurai.id("parry_motion"),Motion.class);
  public static final StreamCodec<FriendlyByteBuf,Motion> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.actor);b.writeByte(p.phase);},b->new Motion(b.readVarInt(),b.readByte()));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static Consumer<Motion> receiver=p->{};
 record State(int phase,long until){}
 static final Map<UUID,State> states=new HashMap<>();
 public static void registerPayload(RegisterPayloadHandlersEvent e){e.registrar("1").playToClient(Motion.TYPE,Motion.CODEC,(p,c)->c.enqueueWork(()->receiver.accept(p)));}
 public static void register(){
  MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->states.remove(e.getEntity().getUUID()));
  MinecraftForge.EVENT_BUS.addListener((ServerTickEvent e)->{if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;
   for(var p:e.getServer().getPlayerList().getPlayers()){
    var state=states.get(p.getUUID());if(state==null)continue;
    boolean invalid=!p.isAlive()||p.isSpectator()||!(p.getMainHandItem().getItem() instanceof Samurai.Katana);
    boolean expired=p.serverLevel().getGameTime()>=state.until||(state.phase==0&&!p.hasEffect(Samurai.PARRY.get()));
    if(invalid||expired){states.remove(p.getUUID());send(p,2);if(invalid||state.phase==0)animation(p,"parry_reset");}
   }
  });
 }
 static void animation(ServerPlayer p,String id){
  var watchers=p.serverLevel().players().stream().filter(q->q!=p&&q.distanceToSqr(p)<64*64).toList();
  AnimationHelper.sendAnimation(p,watchers,SpellCast.Animation.RELEASE,new PlayerAnimation("samurai_rpg:"+id),3.25f);
 }
 static void send(ServerPlayer p,int phase){PacketDistributor.sendToPlayersNear(p.serverLevel(),null,p.getX(),p.getY(),p.getZ(),64,new Motion(p.getId(),phase));}
 public static void guard(ServerPlayer p,int ticks){states.put(p.getUUID(),new State(0,p.serverLevel().getGameTime()+ticks));send(p,0);animation(p,"parry_ready");}
 public static void counter(ServerPlayer p){
  states.put(p.getUUID(),new State(1,p.serverLevel().getGameTime()+19));
  send(p,KatanaVariants.isSakura(p.getMainHandItem())?SAKURA_COUNTER_PHASE:1);
  animation(p,"parry_counter_left");
 }
 public static void interrupt(ServerPlayer p){ParryCounter.cancel(p);if(states.remove(p.getUUID())!=null)send(p,2);}
}
