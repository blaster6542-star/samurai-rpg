package server.samurai.client;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;import net.minecraft.client.model.geom.*;import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Right-hip review scabbard. Vanilla concrete grain supplies restrained pixel noise. */
public final class ParrySheathLayer extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
 final ModelPart sheath,hilt;
 public ParrySheathLayer(RenderLayerParent<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> parent){super(parent);
  MeshDefinition mesh=new MeshDefinition();var root=mesh.getRoot();
  root.addOrReplaceChild("sheath",CubeListBuilder.create().texOffs(0,0).addBox(-.8f,0,-.8f,1.6f,15,1.6f),PartPose.ZERO);
  root.addOrReplaceChild("hilt",CubeListBuilder.create().texOffs(0,0).addBox(-.65f,-4,-.65f,1.3f,4,1.3f).addBox(-1.6f,-.4f,-1.3f,3.2f,.5f,2.6f),PartPose.ZERO);
  var baked=LayerDefinition.create(mesh,16,16).bakeRoot();sheath=baked.getChild("sheath");hilt=baked.getChild("hilt");
 }
 @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer p,float a,float b,float partial,float age,float yaw,float pitch){
  int phase=ParryClient.phase(p);if(phase<0)return;ParryClient.sheathRenders++;
  pose.pushPose();getParentModel().body.translateAndRotate(pose);pose.translate(-5.2/16,10.0/16,1.8/16);pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-18));
  var dark=buffers.getBuffer(RenderType.entityCutout(ResourceLocation.withDefaultNamespace("textures/block/black_concrete.png")));
  sheath.render(pose,dark,light,OverlayTexture.NO_OVERLAY,0xFFFFFFFF);
  if(phase==0){var grip=buffers.getBuffer(RenderType.entityCutout(ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png")));hilt.render(pose,grip,light,OverlayTexture.NO_OVERLAY,0xFF71343E);}
  pose.popPose();
 }
}
