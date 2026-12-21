package server.samurai.mixin;
import net.bettercombat.network.Packets;
import net.bettercombat.network.ServerNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import server.samurai.Combat;
@Mixin(value=ServerNetwork.class,remap=false)
public abstract class BasicAttackMixin {
 @Inject(method="handleAttackAnimation",at=@At("HEAD"))
 private static void swing(Packets.AttackAnimation packet,MinecraftServer server,ServerPlayer player,CallbackInfo ci){if(!packet.animationName().isEmpty()&&!packet.animationName().equals(Packets.AttackAnimation.StopSymbol))Combat.beginSwing(player);}
 // Better Combat schedules the damage loop again even when its packet handler is
 // already on the server thread. Scope the snapshot around that loop, not the receiver.
 @Redirect(method="handleAttackRequest",at=@At(value="INVOKE",target="Lnet/minecraft/server/MinecraftServer;executeIfPossible(Ljava/lang/Runnable;)V"))
 private static void scheduleAttack(MinecraftServer executor,Runnable action,Packets.C2S_AttackRequest packet,MinecraftServer server,ServerPlayer player,ServerGamePacketListenerImpl handler){
  var attack=Combat.captureBasic(player);
  executor.executeIfPossible(()->Combat.runBasic(attack,action));
 }
}
