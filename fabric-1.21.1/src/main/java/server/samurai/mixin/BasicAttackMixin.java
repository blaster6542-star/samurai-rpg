package server.samurai.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.bettercombat.api.AttackHand;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.network.Packets;
import net.bettercombat.network.ServerNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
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
 // Scope one snapshot over Better Combat's scheduled damage loop and both hands.
 @WrapMethod(method="lambda$handleAttackRequest$4")
 private static void scheduleAttack(ServerPlayer player,Packets.C2S_AttackRequest packet,AttackHand hand,
   WeaponAttributes weapon,WeaponAttributes.Attack attack,ServerLevel level,boolean fast,
   ServerGamePacketListenerImpl handler,Operation<Void> original){
  var snapshot=Combat.captureBasic(player);
  Combat.runBasic(snapshot,()->original.call(player,packet,hand,weapon,attack,level,fast,handler));
 }
}
