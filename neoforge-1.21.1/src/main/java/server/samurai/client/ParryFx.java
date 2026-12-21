package server.samurai.client;
import server.samurai.*;import java.util.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.*;import net.minecraft.client.multiplayer.ClientLevel;import net.minecraft.client.particle.*;
import net.minecraft.world.phys.*;import net.minecraft.client.player.AbstractClientPlayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;import dev.kosmx.playerAnim.api.TransformType;import dev.kosmx.playerAnim.core.util.Vec3f;

/** Blade endpoints follow the user's inclined cut; no generic horizontal ring. */
public final class ParryFx {
 static final Map<Integer,Trail> active=new HashMap<>();static Object world;
 public static long trails,trailRendered,blockCues,impactCues,sparksRendered;public static double lastClock;
 public static void counter(int actor,boolean sakura){var mc=Minecraft.getInstance();if(mc.level==null||BladeVfx.sprites==null)return;if(world!=mc.level){active.clear();world=mc.level;}var old=active.remove(actor);if(old!=null)old.remove();var t=new Trail(mc.level,actor,sakura);active.put(actor,t);mc.particleEngine.add(t);trails++;}
 public static void cue(ParryEffects.Cue cue){
  var mc=Minecraft.getInstance();if(mc.level==null||BladeVfx.sprites==null||cue.kind()<0||cue.kind()>2||!Double.isFinite(cue.position().lengthSqr()))return;
  if(cue.kind()==1)return;if(cue.kind()==0)blockCues++;else impactCues++;
  var actor=mc.level.getEntity(cue.actor());var dir=actor==null?new Vec3(0,0,1):actor.getLookAngle();mc.particleEngine.add(new Sparks(mc.level,cue.position(),dir,cue.kind()==2));
 }
 public static abstract class Sheet extends TextureSheetParticle {
  Sheet(ClientLevel level,Vec3 p){super(level,p.x,p.y,p.z);hasPhysics=false;gravity=0;pickSprite(BladeVfx.sprites);setBoundingBox(new AABB(p,p).inflate(4));}
  @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
  @Override public int getLightColor(float partial){return 0xF000F0;}
  @Override public AABB getRenderBoundingBox(float partial){return getBoundingBox();}
  void point(VertexConsumer v,Vec3 cam,Vec3 p,float u,float w,int layer,float opacity){
   float r=layer==0?.49f:1f,g=layer==0?.055f:.62f,b=layer==0?.13f:.67f;
   point(v,cam,p,u,w,r,g,b,opacity);
  }
  void point(VertexConsumer v,Vec3 cam,Vec3 p,float u,float w,float r,float g,float b,float opacity){
   v.addVertex((float)(p.x-cam.x),(float)(p.y-cam.y),(float)(p.z-cam.z)).setUv(sprite.getU(u),sprite.getV(w)).setColor(r,g,b,opacity).setLight(0xF000F0);
  }
  void quad(VertexConsumer v,Vec3 cam,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int layer,float alpha){
   point(v,cam,a,0,0,layer,alpha);point(v,cam,b,1,0,layer,alpha);point(v,cam,c,1,1,layer,alpha);point(v,cam,d,0,1,layer,alpha);
   point(v,cam,d,0,1,layer,alpha);point(v,cam,c,1,1,layer,alpha);point(v,cam,b,1,0,layer,alpha);point(v,cam,a,0,0,layer,alpha);
  }
 }
 public static final class Trail extends Sheet {
  private static final int PETAL_COUNT=12;
  final int actor;
  final boolean sakura;
  private int petalsEmitted;
  Trail(ClientLevel level,int actor,boolean sakura){
   super(level,level.getEntity(actor)==null?Vec3.ZERO:level.getEntity(actor).position());
   this.actor=actor;this.sakura=sakura;lifetime=8;
  }
  @Override public void remove(){super.remove();if(active.get(actor)==this)active.remove(actor);}
  @Override public void tick(){xo=x;yo=y;zo=z;var e=level.getEntity(actor);if(++age>=lifetime||!(e instanceof net.minecraft.world.entity.LivingEntity p)||ParryClient.phase(p)!=1)remove();}
  @Override void point(VertexConsumer v,Vec3 cam,Vec3 p,float u,float w,int layer,float opacity){
   if(sakura)point(v,cam,p,u,w,1f,layer==0?.55f:.92f,layer==0?.73f:.96f,opacity);
   else super.point(v,cam,p,u,w,layer,opacity);
  }
  private void emitPetals(double head,double cut,Vec3 origin,float yaw){
   while(petalsEmitted<PETAL_COUNT){
    double sample=cut*(petalsEmitted+.5)/PETAL_COUNT;
    if(sample>head)return;
    petalsEmitted++;
    Vec3 base=ParryPath.at(ParryPath.BASE,sample),tip=ParryPath.at(ParryPath.TIP,sample);
    Vec3 tangent=ParryPath.at(ParryPath.TIP,sample+.007).subtract(ParryPath.at(ParryPath.TIP,sample-.007)).normalize();
    Vec3 position=ParryPath.world(base.lerp(tip,.79+random.nextDouble()*.21),origin,yaw);
    Vec3 velocity=ParryPath.world(tangent,Vec3.ZERO,yaw).scale(.035+random.nextDouble()*.045)
     .add((random.nextDouble()-.5)*.052,.022+random.nextDouble()*.055,(random.nextDouble()-.5)*.052);
    level.addParticle(Samurai.SAKURA_PETAL.get(),position.x,position.y,position.z,velocity.x,velocity.y,velocity.z);
   }
  }
  @Override public void render(VertexConsumer v,Camera camera,float partial){
   var e=level.getEntity(actor);if(!(e instanceof AbstractClientPlayer player)||ParryClient.phase(player)!=1)return;
   double time=PlayerAnimationAccess.getPlayerAnimLayer(player).get3DTransform("parryClock",TransformType.POSITION,partial,Vec3f.ZERO).getX();lastClock=time;
   double cut=(ParryPath.BASE.length-1)/ParryPath.FPS,head=Math.min(cut,time),tail=Math.max(0,time-.06);
   if(head<=tail||time<=0||time>cut+.08)return;
   trailRendered++;Vec3 origin=player.getPosition(partial),cam=camera.getPosition();float yaw=net.minecraft.util.Mth.rotLerp(partial,player.yRotO,player.getYRot());
   if(sakura)emitPetals(head,cut,origin,yaw);
   int segments=18;
   for(int layer=0;layer<2;layer++)for(int i=0;i<segments;i++){
    double a=tail+(head-tail)*i/segments,b=tail+(head-tail)*(i+1)/segments;
    Vec3 ba=ParryPath.at(ParryPath.BASE,a),ta=ParryPath.at(ParryPath.TIP,a),bb=ParryPath.at(ParryPath.BASE,b),tb=ParryPath.at(ParryPath.TIP,b);
    double inner=sakura?(layer==0?.79:.95):(layer==0?.34:.89);
    Vec3 p1=ba.lerp(ta,inner),p2=bb.lerp(tb,inner);
    float fade=(float)(Math.pow((i+.5)/segments,.8)*Math.clamp((cut+.08-time)/.08,0,1)*(layer==0?.27:.86));
    quad(v,cam,ParryPath.world(p1,origin,yaw),ParryPath.world(p2,origin,yaw),ParryPath.world(tb,origin,yaw),ParryPath.world(ta,origin,yaw),layer,fade);
   }
  }
 }
 public static final class Sparks extends Sheet {
  final Vec3 pos,right,up;final boolean impact;
  Sparks(ClientLevel level,Vec3 p,Vec3 direction,boolean impact){super(level,p);this.pos=p;this.impact=impact;Vec3 forward=direction.multiply(1,0,1).normalize();right=forward.lengthSqr()<.001?new Vec3(1,0,0):forward.cross(new Vec3(0,1,0));up=new Vec3(0,1,0);lifetime=impact?3:2;}
  @Override public void tick(){xo=x;yo=y;zo=z;if(++age>=lifetime)remove();}
  @Override public void render(VertexConsumer v,Camera camera,float partial){sparksRendered++;double t=Math.clamp((age+partial)/lifetime,0,1);Vec3 cam=camera.getPosition();float alpha=(float)((1-t)*.9);
   for(int i=0;i<4;i++){double a=Math.PI*(i+.25)/2;Vec3 ray=right.scale(Math.cos(a)).add(up.scale(Math.sin(a))),wing=right.scale(-Math.sin(a)).add(up.scale(Math.cos(a))).scale(.014*(1-t));Vec3 start=pos.add(ray.scale(.025+t*.05)),end=pos.add(ray.scale((impact?.17:.12)+t*.08));quad(v,cam,start.subtract(wing),end.subtract(wing.scale(.25)),end.add(wing.scale(.25)),start.add(wing),1,alpha);}
  }
 }
}
