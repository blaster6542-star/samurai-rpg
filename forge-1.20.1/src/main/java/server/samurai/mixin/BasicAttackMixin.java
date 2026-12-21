package server.samurai.mixin;
import net.bettercombat.network.Packets;
import net.bettercombat.network.ServerNetwork;
import net.bettercombat.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import server.samurai.Combat;
@Mixin(value=ServerNetwork.class,remap=false)
public abstract class BasicAttackMixin {
 @ModifyExpressionValue(method="lambda$initializeHandlers$3",at=@At(value="INVOKE",target="Lnet/bettercombat/network/Packets$AttackAnimation;read(Lnet/minecraft/network/FriendlyByteBuf;)Lnet/bettercombat/network/Packets$AttackAnimation;"))
 private static Packets.AttackAnimation swing(Packets.AttackAnimation packet,MinecraftServer server,ServerPlayer player,ServerGamePacketListenerImpl handler,FriendlyByteBuf buf,PacketSender sender){
  if(!packet.animationName().isEmpty()&&!packet.animationName().equals(Packets.AttackAnimation.StopSymbol))server.executeIfPossible(()->Combat.beginSwing(player));return packet;
 }
 @Redirect(method="lambda$initializeHandlers$6",at=@At(value="INVOKE",target="Lnet/minecraft/server/MinecraftServer;executeIfPossible(Ljava/lang/Runnable;)V",remap=true))
 private static void scheduleAttack(MinecraftServer executor,Runnable action,MinecraftServer server,ServerPlayer player,ServerGamePacketListenerImpl handler,FriendlyByteBuf buf,PacketSender sender){
  var attack=Combat.captureBasic(player);executor.executeIfPossible(()->Combat.runBasic(attack,action));
 }
 @ModifyExpressionValue(method="lambda$initializeHandlers$5",at=@At(value="INVOKE",target="Lnet/bettercombat/api/WeaponAttributes;attackRange()D"))
 private static double samurai$serverReach(double range,ServerPlayer player,Packets.C2S_AttackRequest request,net.bettercombat.api.WeaponAttributes attributes,net.bettercombat.api.WeaponAttributes.Attack attack,net.bettercombat.api.AttackHand hand,net.minecraft.server.level.ServerLevel level,boolean vanilla,ServerGamePacketListenerImpl handler){return range+server.samurai.TreeCombat.reach(player,hand.itemStack());}
}
