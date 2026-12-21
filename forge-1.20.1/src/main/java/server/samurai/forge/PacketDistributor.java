package server.samurai.forge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
public final class PacketDistributor {
 public static void sendToPlayer(ServerPlayer p,CustomPacketPayload packet) {
  RegisterPayloadHandlersEvent.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(()->p),packet);
 }
 public static void sendToPlayersNear(ServerLevel level,ServerPlayer excluded,double x,double y,double z,double radius,CustomPacketPayload packet) {
  for(var p:level.players()) if(p!=excluded && p.distanceToSqr(x,y,z)<radius*radius)sendToPlayer(p,packet);
 }
}
