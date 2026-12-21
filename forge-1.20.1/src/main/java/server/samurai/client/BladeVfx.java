package server.samurai.client;
import server.samurai.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent.ClientTickEvent;

/** Short-lived world-space ribbons on the standard particle atlas, no shader dependency. */
public final class BladeVfx {
 public static SpriteSet sprites;
 public static long received,spawned,rendered;
 public static void accept(Visuals.Burst p){
  var mc=Minecraft.getInstance();if(mc.level==null||sprites==null||p.kind()<0||p.kind()>8)return;
  if(!Double.isFinite(p.origin().lengthSqr())||!Double.isFinite(p.direction().lengthSqr())||!Float.isFinite(p.length())||!Float.isFinite(p.angle()))return;
  if(p.kind()==2){received++;spawned++;CrimsonFx.dash(p);return;}
  received++;mc.particleEngine.add(new Ribbon(mc.level,p.kind(),p.origin(),p.direction(),net.minecraft.util.Mth.clamp(p.length(),.1f,48),net.minecraft.util.Mth.clamp(p.angle(),1,360)));spawned++;
 }
 public static void tick(ClientTickEvent e){if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;}
 public static final class Ribbon extends TextureSheetParticle {
  final int kind;final Vec3 origin,forward,right,up;final float length,angle;
  public Ribbon(ClientLevel l,int kind,Vec3 origin,Vec3 direction,float length,float angle){
   super(l,origin.x,origin.y,origin.z);this.kind=kind;this.origin=origin;this.length=length;this.angle=angle;
   forward=direction.lengthSqr()<.001?new Vec3(0,0,1):direction.normalize();
   Vec3 cross=forward.cross(new Vec3(0,1,0));right=cross.lengthSqr()<.001?new Vec3(1,0,0):cross.normalize();up=right.cross(forward).normalize();
   hasPhysics=false;gravity=0;lifetime=kind==2?7:kind==8?4:kind==0?6:kind>=5?18:kind==4?14:10;pickSprite(sprites);
   setBoundingBox(new AABB(origin,origin).inflate(length+2));
  }
  @Override public void tick(){xo=x;yo=y;zo=z;if(++age>=lifetime)remove();}
  @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
  @Override public int getLightColor(float t){return 0xF000F0;}
  @Override public void render(VertexConsumer v,Camera camera,float partial){
   rendered++;float t=net.minecraft.util.Mth.clamp((age+partial)/lifetime,0,1),fade=(float)Math.pow(1-t,1.5);
   Vec3 cam=camera.getPosition();
   if(kind==2){issen(v,cam,age+partial);return;}
   if(kind==8){impact(v,cam,t,fade);return;}
   if(kind==3){
    // One continuous piercing streak, with a wider red afterimage and a white core.
    Vec3 a=origin.add(forward.scale(kind==3?.35:0)),b=origin.add(forward.scale(length));
    for(int layer=0;layer<2;layer++){
     Vec3 wing=((kind==2||kind==8)?right:up).scale((layer==0?.19:.065)*(1-t*.45));
     quad(v,cam,a.subtract(wing),b.subtract(wing.scale(.1)),b.add(wing.scale(.1)),a.add(wing),layer,fade);
    }
    return;
   }
   if(kind==0){
    for(int n=0;n<2;n++){Vec3 a=right.scale(n==0?.45:-.45).add(up.scale(.6));Vec3 b=a.scale(-1);Vec3 w=right.scale(.035);
     quad(v,cam,origin.add(a).subtract(w),origin.add(b).subtract(w),origin.add(b).add(w),origin.add(a).add(w),1,fade);}
    return;
   }
   int segments=kind>=5?36:40;double yaw=Math.atan2(forward.z,forward.x);
   double sweep=Math.toRadians(kind==5?240:kind>=6?360:angle),base=yaw-sweep/2+(kind==5?t*2:0);
   double radius=kind>=5?length*(.8+t*.35):length*(.86+t*.14);
   double height=kind>=5?t*(kind==7?1.8:.8):0;
   for(int layer=0;layer<2;layer++){
    double width=(kind>=5?.06:kind==4?.36:.23)*(layer==0?1:.34)*(1-t*.4);
    for(int i=0;i<segments;i++){
     double a=base+sweep*i/segments,b=base+sweep*(i+1)/segments;
     float edge=kind>=5?1:(float)Math.sin(Math.PI*(i+.5)/segments);
     double yy=height+(kind==7?Math.sin(a*3+t*5)*.12:0)+layer*.003;
     Vec3 p1=origin.add(Math.cos(a)*(radius-width),yy,Math.sin(a)*(radius-width));
     Vec3 p2=origin.add(Math.cos(b)*(radius-width),yy,Math.sin(b)*(radius-width));
     Vec3 p3=origin.add(Math.cos(b)*(radius+width),yy,Math.sin(b)*(radius+width));
     Vec3 p4=origin.add(Math.cos(a)*(radius+width),yy,Math.sin(a)*(radius+width));
     quad(v,cam,p1,p2,p3,p4,layer,fade*edge*(kind>=5?.65f:1));
     if(kind==1||kind==4){
      // Cross-section gives the slash a visible edge from low third-person cameras.
      double r=radius+layer*.004,thickness=width*.65;
      Vec3 c1=origin.add(Math.cos(a)*r,yy-thickness,Math.sin(a)*r),c2=origin.add(Math.cos(b)*r,yy-thickness,Math.sin(b)*r);
      Vec3 c3=origin.add(Math.cos(b)*r,yy+thickness,Math.sin(b)*r),c4=origin.add(Math.cos(a)*r,yy+thickness,Math.sin(a)*r);
      quad(v,cam,c1,c2,c3,c4,layer,fade*edge);
     }
    }
   }
  }
  void issen(VertexConsumer v,Vec3 cam,float ticks){
   // Frontal crescent plane: lower-right -> upper-left, not a horizontal disk.
   Vec3 diagonal=up.scale(.65).subtract(right.scale(1.15)).normalize(),across=up.scale(1.15).add(right.scale(.65)).normalize();
   Vec3 center=origin.add(forward.scale(length+1.05)).subtract(right.scale(.25));
   for(int layer=0;layer<2;layer++){
    double delay=layer==0?.55:0,progress=net.minecraft.util.Mth.clamp((ticks-delay)/3.0,0,1);
    if(ticks<delay)continue;
    double head=.3+.7*progress,tail=Math.max(0,head-.62);
    float fade=(float)Math.pow(net.minecraft.util.Mth.clamp((7-ticks)/5,0,1),1.45)*(layer==0?.42f:.9f);
    for(int i=0;i<24;i++){
     double u=tail+(head-tail)*i/24,w=tail+(head-tail)*(i+1)/24;
     double a=Math.toRadians(-64+128*u),b=Math.toRadians(-64+128*w);
     double radius=1.70,thickness=(layer==0?.072:.027)*Math.sin(Math.PI*(i+.5)/24);
     Vec3 c=center.add(across.scale(-radius*.58));
     Vec3 da=diagonal.scale(Math.sin(a)).add(across.scale(Math.cos(a)));
     Vec3 db=diagonal.scale(Math.sin(b)).add(across.scale(Math.cos(b)));
     Vec3 offset=layer==0?diagonal.scale(-.045):Vec3.ZERO;
     quad(v,cam,c.add(da.scale(radius-thickness)).add(offset),c.add(db.scale(radius-thickness)).add(offset),c.add(db.scale(radius+thickness)).add(offset),c.add(da.scale(radius+thickness)).add(offset),layer,fade);
    }
   }
   // The dash itself leaves a subdued, quickly disappearing thread.
   if(ticks<4&&length>.3){
    Vec3 a=origin,b=origin.add(forward.scale(length));Vec3 w=up.scale(.009);
    quad(v,cam,a.subtract(w),b.subtract(w),b.add(w),a.add(w),0,.22f*(1-ticks/4));
   }
  }
  void impact(VertexConsumer v,Vec3 cam,float t,float fade){
   Vec3 diagonal=up.subtract(right).normalize(),cross=up.add(right).normalize();
   for(int n=0;n<3;n++){
    Vec3 axis=n==0?diagonal:n==1?cross:right;
    Vec3 side=n==0?cross:diagonal;
    double extent=(n==0?.28:.14)*(1+t*.4),width=.018*(1-t);
    quad(v,cam,origin.subtract(axis.scale(extent)).subtract(side.scale(width)),origin.add(axis.scale(extent)).subtract(side.scale(width*.15)),origin.add(axis.scale(extent)).add(side.scale(width*.15)),origin.subtract(axis.scale(extent)).add(side.scale(width)),1,fade*.85f);
   }
  }

  void quad(VertexConsumer v,Vec3 cam,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int layer,float opacity){
   // Both windings keep a slash visible above and below without disabling depth testing.
   point(v,a.subtract(cam),0,0,layer,opacity);point(v,b.subtract(cam),1,0,layer,opacity);point(v,c.subtract(cam),1,1,layer,opacity);point(v,d.subtract(cam),0,1,layer,opacity);
   point(v,d.subtract(cam),0,1,layer,opacity);point(v,c.subtract(cam),1,1,layer,opacity);point(v,b.subtract(cam),1,0,layer,opacity);point(v,a.subtract(cam),0,0,layer,opacity);
  }
  void point(VertexConsumer v,Vec3 p,float u,float w,int layer,float opacity){
   float r=layer==0?.49f:1f,g=layer==0?.055f:.62f,b=layer==0?.13f:.67f;
   if(kind==6){g=layer==0?.42f:.96f;b=layer==0?.44f:.95f;}
   v.vertex((float)p.x,(float)p.y,(float)p.z).uv(sprite.getU(u*16),sprite.getV(w*16)).color(r,g,b,opacity).uv2(0xF000F0).endVertex();
  }
 }
}
