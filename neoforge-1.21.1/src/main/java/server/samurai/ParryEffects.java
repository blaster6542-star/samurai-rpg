package server.samurai;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;import net.minecraft.sounds.*;import net.minecraft.world.entity.LivingEntity;import net.minecraft.world.phys.Vec3;
import net.minecraft.network.RegistryFriendlyByteBuf;import net.minecraft.network.codec.StreamCodec;import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
public final class ParryEffects {
 public record Cue(int actor,int kind,Vec3 position,long tick) implements CustomPacketPayload {
  public static final Type<Cue> TYPE=new Type<>(Samurai.id("parry_fx"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Cue> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.actor);b.writeByte(p.kind);b.writeDouble(p.position.x);b.writeDouble(p.position.y);b.writeDouble(p.position.z);b.writeLong(p.tick);},b->new Cue(b.readVarInt(),b.readByte(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readLong()));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static Consumer<Cue> receiver=p->{},observer=p->{};
 public static void register(RegisterPayloadHandlersEvent e){e.registrar("1").playToClient(Cue.TYPE,Cue.CODEC,(p,c)->c.enqueueWork(()->receiver.accept(p)));}
 static void emit(ServerPlayer p,int kind,Vec3 position){var cue=new Cue(p.getId(),kind,position,p.serverLevel().getGameTime());observer.accept(cue);PacketDistributor.sendToPlayersNear(p.serverLevel(),null,p.getX(),p.getY(),p.getZ(),64,cue);}
 public static void block(ServerPlayer p){Vec3 pos=p.position().add(Combat.flat(p).scale(.55)).add(0,1.1,0);p.serverLevel().playSound(null,pos.x,pos.y,pos.z,SoundEvents.ANVIL_HIT,SoundSource.PLAYERS,.3f,1.8f);emit(p,0,pos);}
 public static void swing(ServerPlayer p){var id=ResourceLocation.fromNamespaceAndPath("bettercombat","katana_slash");SoundEvent event=BuiltInRegistries.SOUND_EVENT.containsKey(id)?BuiltInRegistries.SOUND_EVENT.get(id):SoundEvents.PLAYER_ATTACK_SWEEP;p.serverLevel().playSound(null,p.getX(),p.getY()+1,p.getZ(),event,SoundSource.PLAYERS,.6f,1.2f);emit(p,1,p.position());}
 public static Vec3 contact(ServerPlayer p,LivingEntity target){Vec3 a=ParryPath.world(ParryPath.at(ParryPath.BASE,.1),p.position(),p.getYRot()),b=ParryPath.world(ParryPath.at(ParryPath.TIP,.1),p.position(),p.getYRot());return target.getBoundingBox().clip(a,b).orElse(target.position().add(0,target.getBbHeight()*.7,0));}
 public static void impact(ServerPlayer p,LivingEntity target,boolean sound){Vec3 pos=contact(p,target);if(sound)p.serverLevel().playSound(null,pos.x,pos.y,pos.z,SoundEvents.PLAYER_ATTACK_STRONG,SoundSource.PLAYERS,.48f,1.2f);emit(p,2,pos);}
}
