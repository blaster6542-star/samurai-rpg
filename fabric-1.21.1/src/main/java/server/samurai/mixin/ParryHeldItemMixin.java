package server.samurai.mixin;
import server.samurai.*;import server.samurai.client.ParryClient;
import com.mojang.blaze3d.vertex.PoseStack;import com.mojang.math.Axis;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;import dev.kosmx.playerAnim.api.TransformType;import dev.kosmx.playerAnim.core.util.Vec3f;
import net.minecraft.client.model.ArmedModel;import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.*;import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Authored helper hierarchy retargeted to the real arm. No inventory or handedness changes. */
@Mixin(value=ItemInHandLayer.class,priority=1200)
public abstract class ParryHeldItemMixin {
 @Shadow @Final private ItemInHandRenderer itemInHandRenderer;
 @Inject(method="renderArmWithItem",at=@At("HEAD"),cancellable=true)
 private void samurai$authored(LivingEntity entity,ItemStack stack,ItemDisplayContext context,HumanoidArm arm,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci){
  if(stack!=entity.getMainHandItem()||!(stack.getItem() instanceof Samurai.Katana))return;
  if(!(entity instanceof net.minecraft.client.player.AbstractClientPlayer player))return;
  var animation=PlayerAnimationAccess.getPlayerAnimLayer(player);
  if(animation==null)return;
  float left=animation.get3DTransform("parryLeft",TransformType.POSITION,0,Vec3f.ZERO).getX();
  float right=animation.get3DTransform("parryRight",TransformType.POSITION,0,Vec3f.ZERO).getX();
  boolean counter=ParryClient.phase(entity)==1&&left>.01f;
  if(!counter&&right<=.01f)return;
  var target=counter?HumanoidArm.LEFT:HumanoidArm.RIGHT;
  var pos=animation.get3DTransform("parryWeapon",TransformType.POSITION,0,Vec3f.ZERO);
  var rot=animation.get3DTransform("parryWeapon",TransformType.ROTATION,0,Vec3f.ZERO);
  pose.pushPose();
  try{
   ((ArmedModel)((ItemInHandLayer<?,?>)(Object)this).getParentModel()).translateToHand(target,pose);
   pose.translate(pos.getX()/16f,pos.getY()/16f,pos.getZ()/16f);
   pose.mulPose(Axis.ZP.rotation(rot.getZ()));pose.mulPose(Axis.YP.rotation(rot.getY()));pose.mulPose(Axis.XP.rotation(rot.getX()));
   // Canonical item basis used by the saved right-hand reference mesh.
   itemInHandRenderer.renderItem(entity,stack,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,false,pose,buffers,light);
   if(counter)ParryClient.leftRenders++;else ParryClient.rightRenders++;
  }finally{pose.popPose();}
  ci.cancel();
 }
}
