package server.samurai.mixin;
import server.samurai.*;import server.samurai.client.FocusPose;import server.samurai.client.SkillClient;
import com.mojang.blaze3d.vertex.PoseStack;import com.mojang.math.Axis;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;import dev.kosmx.playerAnim.api.TransformType;import dev.kosmx.playerAnim.core.util.Vec3f;
import net.minecraft.client.*;import net.minecraft.client.model.ArmedModel;import net.minecraft.client.renderer.*;import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;import net.minecraft.client.renderer.texture.OverlayTexture;import net.minecraft.world.entity.*;import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=ItemInHandLayer.class,priority=1300)
public abstract class SkillHeldItemMixin {
 @Shadow @Final private ItemInHandRenderer itemInHandRenderer;
 @Inject(method="renderArmWithItem",at=@At("HEAD"),cancellable=true)
 private void samurai$skill(LivingEntity entity,ItemStack stack,ItemDisplayContext context,HumanoidArm arm,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci){
  if(stack!=entity.getMainHandItem()||!(stack.getItem() instanceof Samurai.Katana)||!(entity instanceof net.minecraft.client.player.AbstractClientPlayer p))return;
  var layer=PlayerAnimationAccess.getPlayerAnimLayer(p);if(layer.get3DTransform("skillActive",TransformType.POSITION,0,Vec3f.ZERO).getX()<.5)return;
  // The saved/custom item anchor is applied once after the actual animated right arm.
  if(layer.get3DTransform("skillSheath",TransformType.POSITION,0,Vec3f.ZERO).getX()>.5){
   pose.pushPose();((ArmedModel)((ItemInHandLayer<?,?>)(Object)this).getParentModel()).translateToHand(HumanoidArm.RIGHT,pose);attach(pose,layer.get3DTransform("skillSaya",TransformType.POSITION,0,Vec3f.ZERO),layer.get3DTransform("skillSaya",TransformType.ROTATION,0,Vec3f.ZERO));
   var mc=Minecraft.getInstance();var model=mc.getModelManager().getModel(SkillClient.SAYA);mc.getItemRenderer().render(stack,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,false,pose,buffers,light,OverlayTexture.NO_OVERLAY,model);SkillClient.sayaRenders++;pose.popPose();
  }
  pose.pushPose();((ArmedModel)((ItemInHandLayer<?,?>)(Object)this).getParentModel()).translateToHand(HumanoidArm.RIGHT,pose);
  var position=layer.get3DTransform("skillWeapon",TransformType.POSITION,0,Vec3f.ZERO);
  var rotation=layer.get3DTransform("skillWeapon",TransformType.ROTATION,0,Vec3f.ZERO);
  if(!FocusPose.attachEntryWeapon(p,pose,position,rotation))attach(pose,position,rotation);
  itemInHandRenderer.renderItem(entity,stack,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,false,pose,buffers,light);SkillClient.weaponRenders++;pose.popPose();ci.cancel();
 }
 private static void attach(PoseStack pose,Vec3f p,Vec3f r){pose.translate(p.getX()/16,p.getY()/16,p.getZ()/16);pose.mulPose(Axis.ZP.rotation(r.getZ()));pose.mulPose(Axis.YP.rotation(r.getY()));pose.mulPose(Axis.XP.rotation(r.getX()));}
}
