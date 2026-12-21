package server.samurai.client;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import server.samurai.*;
/** Rising-slash ribbon for BC 1.9, which does not provide the 2.x trail API. */
public final class BushidoTrailView {
 private static boolean active(AbstractClientPlayer player){
  if(!player.isAlive()||player.isSpectator()||!(player.getMainHandItem().getItem() instanceof Samurai.Katana))return false;
  if(player==Minecraft.getInstance().player)return player.hasEffect(Samurai.BUSHIDO.get());
  // Remote visual effects use Spell Engine's tracked status list, not the local potion map.
  for(var effect:net.spell_engine.api.effect.Synchronized.effectsOf(player))if(effect.effect()==Samurai.BUSHIDO.get())return true;
  return false;
 }
 public static void spawn(AbstractClientPlayer player,String animation,float length,float upswing){
  if(!active(player)||!animation.startsWith(Samurai.ID+":bushido_rising_")||BladeVfx.sprites==null)return;
  var mc=Minecraft.getInstance();if(mc.level!=null)mc.particleEngine.add(new Trail(player,animation.endsWith("left")?0:1,Math.max(0,length*upswing)));
 }
 static final class Trail extends TextureSheetParticle {
  final AbstractClientPlayer actor;final int side;final float delay;final double radius;
  Trail(AbstractClientPlayer actor,int side,float delay){
   super(Minecraft.getInstance().level,actor.getX(),actor.getY()+1,actor.getZ());
   this.actor=actor;this.side=side;this.delay=delay;radius=CombatCompat.reach(actor);
   lifetime=(int)Math.ceil(delay)+8;hasPhysics=false;pickSprite(BladeVfx.sprites);setBoundingBox(getBoundingBox().inflate(radius+1));
  }
  @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
  @Override public void tick(){super.tick();if(actor.isRemoved()||!active(actor))remove();}
  @Override public void render(VertexConsumer out,Camera camera,float partial){
   double t=age+partial-delay;if(t<0)return;
   var mc=Minecraft.getInstance();boolean first=actor==mc.player&&mc.getCameraEntity()==actor&&mc.options.getCameraType().isFirstPerson();
   double yaw=Math.toRadians(actor.getYRot()),pitch=Math.toRadians(actor.getXRot()+(first?-30:0));
   Vec3 forward=new Vec3(-Math.sin(yaw)*Math.cos(pitch),-Math.sin(pitch),Math.cos(yaw)*Math.cos(pitch));
   Vec3 right=new Vec3(Math.cos(yaw),0,Math.sin(yaw)),up=forward.cross(right);
   double tilt=Math.toRadians(side==0?BushidoAttacks.SLASH_TILT:-BushidoAttacks.SLASH_TILT);
   Vec3 across=right.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
   Vec3 center=actor.getPosition(partial).add(0,actor.getBbHeight()*.55-(first?.05:0),0).add(forward.scale(first?.6:0)).subtract(camera.getPosition());
   double progress=net.minecraft.util.Mth.clamp(t/4,0,1),fade=Math.pow(Math.max(0,1-t/8),1.4);
   for(int layer=0;layer<2;layer++)for(int i=0;i<24;i++){
    double f0=i/24.0,f1=(i+1)/24.0,sweep=side==0?Math.PI:Math.PI*.5;
    double a0=-sweep*.5+sweep*f0+(progress-.5)*.3,a1=-sweep*.5+sweep*f1+(progress-.5)*.3;
    if(side==1){a0=-a0;a1=-a1;}
    Vec3 v0=forward.scale(Math.cos(a0)).add(across.scale(Math.sin(a0))),v1=forward.scale(Math.cos(a1)).add(across.scale(Math.sin(a1)));
    double outer=radius*(layer==0?1:.98),inner=outer-(layer==0?.15:.045);
    float alpha=(float)(fade*Math.sin(Math.PI*(f0+f1)*.5)*(layer==0?.3:.9));
    vertex(out,center.add(v0.scale(inner)),0,0,alpha,layer);vertex(out,center.add(v0.scale(outer)),0,1,alpha,layer);
    vertex(out,center.add(v1.scale(outer)),1,1,alpha,layer);vertex(out,center.add(v1.scale(inner)),1,0,alpha,layer);
   }
  }
  void vertex(VertexConsumer out,Vec3 point,float u,float v,float alpha,int layer){out.vertex(point.x,point.y,point.z).uv(sprite.getU(u*16),sprite.getV(v*16)).color(layer==0?.65f:1f,layer==0?.08f:48f/255,layer==0?.08f:48f/255,alpha).uv2(0xF000F0).endVertex();}
 }
}
