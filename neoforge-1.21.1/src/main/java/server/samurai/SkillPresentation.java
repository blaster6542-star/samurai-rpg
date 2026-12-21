package server.samurai;
import java.util.*;import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;import net.minecraft.world.item.ItemStack;import net.minecraft.world.entity.LivingEntity;import net.minecraft.world.phys.Vec3;import net.minecraft.sounds.*;import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;import net.minecraft.network.codec.StreamCodec;import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;import net.neoforged.neoforge.common.NeoForge;import net.neoforged.neoforge.event.tick.ServerTickEvent;import net.neoforged.neoforge.event.entity.player.PlayerEvent;import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.spell_engine.api.spell.event.SpellEvents;import net.spell_engine.internals.casting.SpellCast;import net.spell_engine.api.spell.fx.PlayerAnimation;import net.spell_engine.utils.AnimationHelper;
/** Presentation ownership and confirmed cues only. Spell Engine owns casting and costs. */
public final class SkillPresentation {
 public record Cue(int actor,int kind,Vec3 origin,Vec3 direction,float length,float angle,long tick) implements CustomPacketPayload {
  public static final Type<Cue> TYPE=new Type<>(Samurai.id("skill_presentation"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Cue> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.actor);b.writeByte(p.kind);b.writeDouble(p.origin.x);b.writeDouble(p.origin.y);b.writeDouble(p.origin.z);b.writeFloat((float)p.direction.x);b.writeFloat((float)p.direction.y);b.writeFloat((float)p.direction.z);b.writeFloat(p.length);b.writeFloat(p.angle);b.writeLong(p.tick);},b->new Cue(b.readVarInt(),b.readByte(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),new Vec3(b.readFloat(),b.readFloat(),b.readFloat()),b.readFloat(),b.readFloat(),b.readLong()));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static Consumer<Cue> receiver=c->{},observer=c->{};
 record State(int kind,long start,long until,ItemStack weapon){}
 static final Map<UUID,State> states=new HashMap<>();static final Map<UUID,Long> healingSound=new HashMap<>();
 public static void payload(RegisterPayloadHandlersEvent e){e.registrar("1").playToClient(Cue.TYPE,Cue.CODEC,(p,c)->c.enqueueWork(()->receiver.accept(p)));}
 public static void register(){
  SpellEvents.CASTING_ATTEMPT.POST.register(a->{if(a.caster() instanceof ServerPlayer p&&a.spell().unwrapKey().orElseThrow().location().getNamespace().equals(Samurai.ID))interrupt(p);return null;});
  NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{states.remove(e.getEntity().getUUID());healingSound.remove(e.getEntity().getUUID());});
  NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->{if(e.getEntity() instanceof ServerPlayer p)interrupt(p);});
  NeoForge.EVENT_BUS.addListener((LivingDeathEvent e)->{if(e.getEntity() instanceof ServerPlayer p)interrupt(p);});
  NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->{
   for(var p:e.getServer().getPlayerList().getPlayers()){
    var s=states.get(p.getUUID());if(s==null)continue;long now=p.serverLevel().getGameTime();
    if(!p.isAlive()||p.isSpectator()||p.getMainHandItem()!=s.weapon||!(CombatCompat.melee(p.getMainHandItem()))){interrupt(p);continue;}
    if(s.kind==3&&(!p.hasEffect(Samurai.NOTO)||now>=s.until)){
     states.remove(p.getUUID());emit(p,9,p.position(),p.getLookAngle(),0,0);AnimationHelper.sendAnimation(p,p.serverLevel().players().stream().filter(q->q!=p&&q.distanceToSqr(p)<4096).toList(),SpellCast.Animation.RELEASE,new PlayerAnimation("samurai_rpg:noto_reset",3.25f),1);continue;
    }
    if(s.kind==3&&now==s.start+7){sound(p,SoundEvents.ARMOR_EQUIP_IRON.value(),.26f,1.4f);emit(p,8,p.position().add(0,.92,0),p.getLookAngle(),0,0);}
    if(s.kind!=3&&now>=s.until)states.remove(p.getUUID());
   }
  });
 }
 public static void interrupt(ServerPlayer p){if(states.remove(p.getUUID())!=null)emit(p,0,p.position(),p.getLookAngle(),0,0);}
 static void state(ServerPlayer p,int kind,int ticks){states.put(p.getUUID(),new State(kind,p.serverLevel().getGameTime(),p.serverLevel().getGameTime()+ticks,p.getMainHandItem()));}
 static void emit(ServerPlayer p,int kind,Vec3 at,Vec3 direction,double length,double angle){var c=new Cue(p.getId(),kind,at,direction,(float)length,(float)angle,p.serverLevel().getGameTime());observer.accept(c);PacketDistributor.sendToPlayersNear(p.serverLevel(),null,p.getX(),p.getY(),p.getZ(),64,c);}
 public static void buff(ServerPlayer p,int kind){
  int ticks=kind==3&&p.hasEffect(Samurai.NOTO)?p.getEffect(Samurai.NOTO).getDuration():18;state(p,kind,ticks);
  emit(p,kind,p.position(),p.getLookAngle(),0,0);
  if(kind==3)sound(p,SoundEvents.ARMOR_EQUIP_IRON.value(),.25f,.78f);
  if(kind==4)sound(p,SoundEvents.AMETHYST_BLOCK_CHIME,.35f,.8f);
  if(kind==5)sound(p,SoundEvents.BEACON_POWER_SELECT,.28f,1.1f);
 }
 public static void thrust(ServerPlayer p,Vec3 start,Vec3 end){state(p,1,14);emit(p,1,start,p.getLookAngle(),start.distanceTo(end),0);slash(p,.62f,1.4f);}
 public static void moon(ServerPlayer p,double range,double angle){state(p,2,18);emit(p,2,p.position().add(0,1.05,0),Combat.flat(p),range,angle);slash(p,.72f,.82f);}
 public static void impact(ServerPlayer p,LivingEntity t,boolean sound){Vec3 at=t.position().add(0,t.getBbHeight()*.62,0);emit(p,7,at,p.getLookAngle(),0,0);if(sound)p.serverLevel().playSound(null,at.x,at.y,at.z,SoundEvents.PLAYER_ATTACK_STRONG,SoundSource.PLAYERS,.42f,1.12f);}
 public static void heal(ServerPlayer p){emit(p,6,p.position().add(0,.8,0),p.getLookAngle(),0,0);long now=p.serverLevel().getGameTime(),last=healingSound.getOrDefault(p.getUUID(),-100L);if(now-last>=6){sound(p,SoundEvents.AMETHYST_BLOCK_CHIME,.16f,1.5f);healingSound.put(p.getUUID(),now);}}
 static void slash(ServerPlayer p,float volume,float pitch){var id=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("bettercombat","katana_slash");var s=BuiltInRegistries.SOUND_EVENT.containsKey(id)?BuiltInRegistries.SOUND_EVENT.get(id):SoundEvents.PLAYER_ATTACK_SWEEP;sound(p,s,volume,pitch);}
 static void sound(ServerPlayer p,SoundEvent s,float volume,float pitch){p.serverLevel().playSound(null,p.getX(),p.getY()+1,p.getZ(),s,SoundSource.PLAYERS,volume,pitch);}
}
