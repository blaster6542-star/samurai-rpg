package server.samurai;

import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server-authored visual events only; never changes hitboxes or combat state. */
public final class Visuals {
 public static Consumer<Burst> receiver=p->{};
 public record Burst(int kind,Vec3 origin,Vec3 direction,float length,float angle) implements CustomPacketPayload {
  public static final Type<Burst> TYPE=new Type<>(Samurai.id("blade_vfx"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Burst> CODEC=StreamCodec.of((b,p)->{
   b.writeVarInt(p.kind);b.writeDouble(p.origin.x);b.writeDouble(p.origin.y);b.writeDouble(p.origin.z);
   b.writeFloat((float)p.direction.x);b.writeFloat((float)p.direction.y);b.writeFloat((float)p.direction.z);b.writeFloat(p.length);b.writeFloat(p.angle);
  },b->new Burst(b.readVarInt(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),new Vec3(b.readFloat(),b.readFloat(),b.readFloat()),b.readFloat(),b.readFloat()));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(RegisterPayloadHandlersEvent e){ParryPresentation.registerPayload(e);ParryEffects.register(e);SkillPresentation.payload(e);e.registrar("2").playToClient(Burst.TYPE,Burst.CODEC,(p,c)->c.enqueueWork(()->receiver.accept(p)));}
 // 0 parry ready, 1 counter, 2 dash, 3 thrust, 4 moon, 5 noto, 6 healing, 7 bushido.
 public static void emit(ServerPlayer p,int kind,Vec3 origin,Vec3 direction,double length,double angle){
  PacketDistributor.sendToPlayersNear(p.serverLevel(),null,origin.x,origin.y,origin.z,64,new Burst(kind,origin,direction,(float)length,(float)angle));
 }
}
