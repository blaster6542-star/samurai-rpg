package server.samurai.client;

import server.samurai.*;
import java.util.*;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.*;
import net.spell_engine.internals.casting.SpellCaster;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;

/** Original geometry on the existing atlas. Bounded, depth-tested and actor-owned. */
public final class CrimsonFx {
 static final Map<Integer,Follow> followers=new HashMap<>();static ClientLevel world;
 public static final long[] drawn=new long[12];
 public static void cancel(int actor){var p=followers.remove(actor);if(p!=null)p.remove();}
 public static void cue(SkillPresentation.Cue c){
  var mc=Minecraft.getInstance();if(mc.level==null||BladeVfx.sprites==null)return;
  if(c.kind()==0){cancel(c.actor());return;}
  mc.particleEngine.add(new Burst(mc.level,c.kind(),c.actor(),c.origin(),c.direction(),c.length(),c.angle()));
 }
 public static void dash(Visuals.Burst c){var mc=Minecraft.getInstance();if(mc.level!=null&&BladeVfx.sprites!=null)mc.particleEngine.add(new Burst(mc.level,10,-1,c.origin(),c.direction(),c.length(),0));}
 public static void tick(){
  var mc=Minecraft.getInstance();if(mc.level!=world){for(var p:List.copyOf(followers.values()))p.remove();followers.clear();world=mc.level;}
  if(world==null||mc.player==null||mc.isPaused()||BladeVfx.sprites==null)return;
  for(var p:world.players())if(!followers.containsKey(p.getId())&&p.isAlive()&&p.distanceToSqr(mc.player)<48*48&&CombatCompat.melee(p.getMainHandItem())){
   var f=new Follow(world,p.getId());followers.put(p.getId(),f);mc.particleEngine.add(f);
  }
 }
 static abstract class Ink extends ParryFx.Sheet {
  static final double[] ARC_EDGE=edges(32),HELIX_EDGE=edges(36);
  static double[] edges(int count){var out=new double[count];for(int i=0;i<count;i++)out[i]=Math.sin(Math.PI*(i+.5)/count);return out;}
  Ink(ClientLevel l,Vec3 p){super(l,p);}
  @Override void point(VertexConsumer v,Vec3 cam,Vec3 p,float u,float w,int layer,float opacity){
   float r=layer==0?.43f:layer==1?.86f:1f,g=layer==0?.018f:layer==1?.08f:.76f,b=layer==0?.07f:layer==1?.23f:.70f;
   v.vertex((float)(p.x-cam.x),(float)(p.y-cam.y),(float)(p.z-cam.z)).uv(sprite.getU(u*16),sprite.getV(w*16)).color(r,g,b,net.minecraft.util.Mth.clamp(opacity,0,1)).uv2(0xF000F0).endVertex();
  }
  void line(VertexConsumer v,Vec3 cam,Vec3 a,Vec3 b,Vec3 normal,double width,int layer,float alpha){
   Vec3 w=normal.scale(width);quad(v,cam,a.subtract(w),b.subtract(w.scale(.25)),b.add(w.scale(.25)),a.add(w),layer,alpha);
  }
  void arc(VertexConsumer v,Vec3 cam,Vec3 at,Vec3 x,Vec3 y,double radius,double start,double sweep,double width,int layer,float alpha){
   int n=32;for(int i=0;i<n;i++){
    double a=start+sweep*i/n,b=start+sweep*(i+1)/n,edge=ARC_EDGE[i],w=width*edge;
    Vec3 da=x.scale(Math.cos(a)).add(y.scale(Math.sin(a))),db=x.scale(Math.cos(b)).add(y.scale(Math.sin(b)));
    quad(v,cam,at.add(da.scale(radius-w)),at.add(db.scale(radius-w)),at.add(db.scale(radius+w)),at.add(da.scale(radius+w)),layer,alpha*(float)edge);
   }
  }
  void sparks(VertexConsumer v,Vec3 cam,Vec3 at,Vec3 x,Vec3 y,double t,double radius,int count,float alpha){
   for(int i=0;i<count;i++){double a=i*2.39996;Vec3 axis=x.scale(Math.cos(a)).add(y.scale(Math.sin(a))),side=x.scale(-Math.sin(a)).add(y.scale(Math.cos(a)));
    double d=radius*(.2+t)*(.6+(i%3)*.18);line(v,cam,at.add(axis.scale(d)),at.add(axis.scale(d+.08+.2*t)),side,.013*(1-t),i%3==0?2:1,alpha);
   }
  }
  void helix(VertexConsumer v,Vec3 cam,Vec3 at,double radius,double phase,double height,int layer,float alpha){
   for(int i=0;i<36;i++){
    double a=phase+i*.18,b=phase+(i+1)*.18,ya=height*i/36,yb=height*(i+1)/36;
    double w=(layer==0?.10:.025)*HELIX_EDGE[i];
    Vec3 p=at.add(Math.cos(a)*radius,ya,Math.sin(a)*radius),q=at.add(Math.cos(b)*radius,yb,Math.sin(b)*radius);
    quad(v,cam,p.add(0,-w,0),q.add(0,-w,0),q.add(0,w,0),p.add(0,w,0),layer,alpha);
   }
  }
 }
 static final class Follow extends Ink {
  final int actor;
  AABB lastActorBox;
  Follow(ClientLevel l,int id){super(l,l.getEntity(id).position());actor=id;lifetime=Integer.MAX_VALUE;}
  @Override public void remove(){super.remove();if(followers.get(actor)==this)followers.remove(actor);}
  @Override public void tick(){
   var mc=Minecraft.getInstance();var e=level.getEntity(actor);
   if(!(e instanceof AbstractClientPlayer p)||!p.isAlive()||mc.player==null||p.distanceToSqr(mc.player)>48*48||!(CombatCompat.melee(p.getMainHandItem()))){remove();return;}
   var box=p.getBoundingBox();if(box!=lastActorBox){setBoundingBox(box.inflate(4));lastActorBox=box;}age++;
  }
  @Override public void render(VertexConsumer v,Camera camera,float partial){
   if(!(level.getEntity(actor) instanceof AbstractClientPlayer p))return;
   var process=((SpellCaster.Player)p).getSpellCastProcess();
   var anim=PlayerAnimationAccess.getPlayerAnimLayer(p);
   if(!SamuraiAimPreview.owns(process)&&!p.hasEffect(Samurai.NOTO.get())&&!p.hasEffect(Samurai.SHINTO.get())&&!p.hasEffect(Samurai.BUSHIDO.get())
     &&anim.get3DTransform("skillActive",TransformType.POSITION,partial,Vec3f.ZERO).getX()<=.5f)return;
   Vec3 at=p.getPosition(partial),cam=camera.getPosition(),up=new Vec3(0,1,0),f=p.getLookAngle(),r=f.cross(up).normalize();if(r.lengthSqr()<.01)r=new Vec3(1,0,0);
   double time=(p.tickCount+partial)/20.;
   if(process!=null&&SamuraiAimPreview.owns(process)){
    int kind=process.id().getPath().equals("issen")?6:process.id().getPath().equals("tenko")?1:2;
    double progress=net.minecraft.util.Mth.clamp((process.spellCastTicksSoFar(level.getGameTime())+partial)/Math.max(1,process.length()),0,1);
    drawn[11]++;Vec3 center=at.add(0,1,0).add(f.scale(.5));
    for(int i=0;i<3;i++){
     double rad=(kind==2?1.2:.75)*(1-progress*.45),start=time*(i%2==0?2:-2)+i*2.1;
     arc(v,cam,center,kind==1?r:new Vec3(1,0,0),kind==1?up:new Vec3(0,0,1),rad,start,1.7,.025+progress*.018,1,(float)(.22+progress*.4));
    }
    for(int i=0;i<6;i++){double q=(time*.8+i/6.)%1,a=i*2.39996;Vec3 d=r.scale(Math.cos(a)).add(up.scale(Math.sin(a)));Vec3 end=center.add(d.scale((1-q)*1.1));line(v,cam,end.add(d.scale(.15)),end,up,.012,2,(float)(q*.55));}
   }
   int kind=Math.round(anim.get3DTransform("skillKind",TransformType.POSITION,partial,Vec3f.ZERO).getX());
   double clock=anim.get3DTransform("skillClock",TransformType.POSITION,partial,Vec3f.ZERO).getX();
   if((kind==1||kind==2||kind==6)&&anim.get3DTransform("skillActive",TransformType.POSITION,partial,Vec3f.ZERO).getX()>.5&&anim.get3DTransform("skillPhase",TransformType.POSITION,partial,Vec3f.ZERO).getX()>.5&&clock>0&&clock<.27){
    Vec3[] b=kind==1?SkillPaths.TENKO_RELEASE_BASE:kind==2?SkillPaths.FULL_MOON_RELEASE_BASE:SkillPaths.ISSEN_RELEASE_BASE,t=kind==1?SkillPaths.TENKO_RELEASE_TIP:kind==2?SkillPaths.FULL_MOON_RELEASE_TIP:SkillPaths.ISSEN_RELEASE_TIP;
    double tail=Math.max(0,clock-.10);float yaw=net.minecraft.util.Mth.rotLerp(partial,p.yRotO,p.getYRot());
    for(int layer=0;layer<3;layer++)for(int i=0;i<16;i++){
     double a=tail+(clock-tail)*i/16,z=tail+(clock-tail)*(i+1)/16,inner=layer==0?.15:layer==1?.55:.94;
     Vec3 ba=SkillPaths.at(b,a),ta=SkillPaths.at(t,a),bb=SkillPaths.at(b,z),tb=SkillPaths.at(t,z);
     quad(v,cam,ParryPath.world(ba.lerp(ta,inner),at,yaw),ParryPath.world(bb.lerp(tb,inner),at,yaw),ParryPath.world(tb,at,yaw),ParryPath.world(ta,at,yaw),layer,(float)((i+1)/16.*(layer==2?.9:.42)));
    }drawn[kind]++;
   }
   if(p.hasEffect(Samurai.NOTO.get())){
    Vec3 h=at.add(r.scale(.27)).add(0,.95,0);double wave=.5+.5*Math.sin(time*5);
    line(v,cam,h.subtract(f.scale(.27)),h.add(f.scale(.27)),up,.018,1,(float)(.25+.3*wave));
    arc(v,cam,h,r,up,.1+wave*.03,0,Math.PI*2,.008,2,.65f);drawn[3]++;
   }
   if(p.hasEffect(Samurai.SHINTO.get())){
    for(int i=0;i<2;i++)arc(v,cam,at.add(0,.06+i*.7,0),new Vec3(1,0,0),new Vec3(0,0,1),.72,time*(i==0?1:-1)+i*2.5,4.2,.065,1,.7f);
    arc(v,cam,at.add(0,.85,0),r,up,.85,time*.7,4.4,.055,0,.65f);
    arc(v,cam,at.add(0,.85,0),r,up,.85,time*.7,4.4,.012,2,.65f);
    for(int i=0;i<5;i++){double a=i*2.4-time*.4,h=(time*.6+i*.2)%1;Vec3 q=at.add(Math.cos(a)*.45,.25+h,Math.sin(a)*.45);line(v,cam,q,q.add(0,.13,0),r,.015,2,(float)(Math.sin(h*Math.PI)*.7));}drawn[4]++;
   }
   if(p.hasEffect(Samurai.BUSHIDO.get())){
    for(int layer=0;layer<2;layer++)helix(v,cam,at.add(0,.04,0),.58,time*2,1.7,layer,layer==0?.65f:.8f);
    for(int i=0;i<7;i++){double a=i*2.4,h=(time*1.2+i*.17)%1;Vec3 q=at.add(Math.cos(a)*.55,.05+h*1.5,Math.sin(a)*.55);line(v,cam,q,q.add(-Math.cos(a)*.15,.35,-Math.sin(a)*.15),r,.035*(1-h),i%3==0?2:1,(float)(Math.sin(h*Math.PI)*.7));}
    arc(v,cam,at.add(0,.04,0),new Vec3(1,0,0),new Vec3(0,0,1),.82,time,5.4,.04,0,.6f);drawn[5]++;
   }
  }
 }
 static final class Burst extends Ink {
  final int kind,actor;final Vec3 at,f,r,u;final double length,angle;
  final Vec3[][] moonDirections;
  static Vec3[][] moonDirections(Vec3 f,Vec3 r,Vec3 u,double angle){
   var out=new Vec3[3][33];
   for(int j=0;j<3;j++){Vec3 tilted=r.add(u.scale((j-1)*.12)).normalize();
    for(int i=0;i<=32;i++){double a=-angle/2+angle*i/32;out[j][i]=f.scale(Math.cos(a)).add(tilted.scale(Math.sin(a)));}
   }return out;
  }
  Burst(ClientLevel l,int kind,int actor,Vec3 at,Vec3 direction,float length,float angle){
   super(l,at);this.kind=kind;this.actor=actor;this.at=at;f=direction.lengthSqr()<.001?new Vec3(0,0,1):direction.normalize();Vec3 cross=f.cross(new Vec3(0,1,0));r=cross.lengthSqr()<.001?new Vec3(1,0,0):cross.normalize();u=r.cross(f).normalize();this.length=net.minecraft.util.Mth.clamp(length,0,48);this.angle=Math.toRadians(net.minecraft.util.Mth.clamp(angle,1,180));lifetime=kind==1?12:kind==2?16:kind==7||kind==8?8:kind==10?12:20;setBoundingBox(new AABB(at,at).inflate(this.length+3));moonDirections=kind==2?moonDirections(f,r,u,this.angle):null;
  }
  @Override public void tick(){if(++age>=lifetime)remove();}
  @Override public void render(VertexConsumer v,Camera camera,float partial){
   drawn[net.minecraft.util.Mth.clamp(kind,0,11)]++;double t=net.minecraft.util.Mth.clamp((age+partial)/lifetime,0,1);float fade=(float)Math.pow(1-t,1.5);Vec3 cam=camera.getPosition();
   if(kind==1){
    Vec3 a=at.add(f.scale(.45)),b=at.add(f.scale(length));
    for(int layer=0;layer<3;layer++){double w=(layer==0?.23:layer==1?.09:.018)*(1-t*.7);line(v,cam,a,b,u,w,layer,fade*(layer==0?.4f:.85f));line(v,cam,a,b,r,w*.6,layer,fade*.6f);}
    for(int j=0;j<3;j++){Vec3 q=at.add(f.scale(length*(.2+j*.3)));arc(v,cam,q,r,u,.16+.45*t,j*2-t*2,4.8,.018,1,fade*.6f);}sparks(v,cam,b,r,u,t,.75,10,fade);return;
   }
   if(kind==2){
    for(int j=0;j<3;j++)for(int layer=0;layer<3;layer++){
     double radius=length*(.8+.2*Math.min(1,t*4))-j*.28,width=layer==0?.48:layer==1?.19:.035;
     Vec3 center=at.add(0,(j-1)*.14,0);
     for(int i=0;i<32;i++){
      double edge=ARC_EDGE[i],w=width*edge;Vec3 da=moonDirections[j][i],db=moonDirections[j][i+1];
      quad(v,cam,center.add(da.scale(radius-w)),center.add(db.scale(radius-w)),center.add(db.scale(radius+w)),center.add(da.scale(radius+w)),layer,fade*(j==0?.9f:.5f)*(float)edge);
     }
     for(int i=0;i<32;i++){
      Vec3 da=moonDirections[j][i],db=moonDirections[j][i+1];
      Vec3 pa=center.add(da.scale(radius)),pb=center.add(db.scale(radius)),h=u.scale(width*.7*ARC_EDGE[i]);
      quad(v,cam,pa.subtract(h),pb.subtract(h),pb.add(h),pa.add(h),layer,fade*(j==0?.75f:.3f));
     }
    }
    for(int i=0;i<12;i++){double a=-angle/2+angle*(i+.5)/12;Vec3 d=f.scale(Math.cos(a)).add(r.scale(Math.sin(a))),p=at.add(d.scale(length*(.9+t*.2)));line(v,cam,p,p.add(d.scale(.25)),u,.025,1,fade*.8f);}return;
   }
   if(kind==10){
    Vec3 end=at.add(f.scale(length));for(int layer=0;layer<3;layer++)for(int j=0;j<2;j++){
     Vec3 offset=u.scale(j==0?.12:-.12);line(v,cam,at.add(offset),end.add(offset),u,layer==0?.12:layer==1?.045:.012,layer,fade*(layer==0?.35f:.8f));
     arc(v,cam,end,u.subtract(r).normalize(),u.add(r).normalize(),1.4+t*.15,-1.2,2.4,layer==0?.21:layer==1?.075:.018,layer,fade*.8f);
    }sparks(v,cam,end,r,u,t,1.0,12,fade*.8f);return;
   }
   Vec3 origin=at;var e=level.getEntity(actor);if(e!=null&&kind>=3&&kind<=5)origin=e.getPosition(partial);
   if(kind==7){sparks(v,cam,at,r,u,t,.7,9,fade);return;}
   if(kind==3||kind==8||kind==9){Vec3 q=kind==8?origin:origin.add(r.scale(.27)).add(0,.95,0);line(v,cam,q.subtract(r.scale(.25)),q.add(r.scale(.25)),u,.025,2,fade);line(v,cam,q.subtract(u.scale(.35)),q.add(u.scale(.35)),r,.016,2,fade);arc(v,cam,q,r,u,.1+t*.5,0,6.28,.018,1,fade*.6f);sparks(v,cam,q,r,u,t,.4,5,fade*.7f);return;}
   Vec3 x=new Vec3(1,0,0),z=new Vec3(0,0,1);
   for(int j=0;j<2;j++)arc(v,cam,origin.add(0,kind==6?-.65:.05+j*.3,0),x,z,.25+t*(kind==5?1.4:.9),t*2+j*2.7,5.4,.04*(1-t),1,fade*.7f);
   for(int i=0;i<9;i++){double a=i*2.39996,rad=.25+t*.65;Vec3 p=origin.add(Math.cos(a)*rad,(kind==6?-.3:.15)+t*(kind==5?2:1),Math.sin(a)*rad);line(v,cam,p,p.add(0,kind==5?.4:.15,0),r,.02, i%3==0?2:1,fade);}
  }
 }
}
