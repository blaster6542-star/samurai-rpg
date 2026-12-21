package server.samurai.client;

import java.util.*;
import server.samurai.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.spell_engine.internals.casting.SpellCast;
import net.spell_engine.utils.TargetHelper;

/** Display-only candidates. Server Combat and Spell Engine target snapshots remain unchanged. */
public final class SamuraiAimPreview {
 public static boolean owns(SpellCast.Process process){
  return process!=null&&TreeCombat.isFocusSpell(process.id());
 }
 static boolean valid(LocalPlayer p,LivingEntity t){
  return t!=p&&t.isAlive()&&!t.isSpectator()&&!(t instanceof ArmorStand)&&net.spell_engine.internals.target.EntityRelations.actionAllowed(net.spell_engine.internals.target.SpellTarget.FocusMode.AREA,net.spell_engine.internals.target.SpellTarget.Intent.HARMFUL,p,t)&&net.spell_engine.internals.target.EntityRelations.allowedToHurt(p,t)&&!t.isInvisibleTo(p)&&!t.isInvulnerable();
 }
 public static List<Entity> targets(LocalPlayer p,SpellCast.Process process){
  if(!p.isAlive()||p.isSpectator()||!(CombatCompat.melee(p.getMainHandItem()))||p.getMainHandItem().getItem()!=process.item()||process.spellCastTicksSoFar(p.level().getGameTime())>=process.length())return List.of();
  double reach=Math.max(.5,Math.min(16,CombatCompat.reach(p)));
  double extra=net.spell_engine.internals.SpellModifiers.of(p,process.spell()).stream().mapToDouble(m->m.range_add).sum();
  Vec3 eye=p.getEyePosition(),look=p.getLookAngle(),flat=look.multiply(1,0,1).normalize();
  Set<LivingEntity> eligible=new HashSet<>();
  switch(process.id().getPath()){
   case "tenko"->{
    Vec3 end=p.level().clip(new ClipContext(eye,eye.add(look.scale((reach*CombatData.values.thrustReach()+extra))),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation();
    for(var t:p.level().getEntitiesOfClass(LivingEntity.class,new AABB(eye,end).inflate(.45),t->valid(p,t)))
     if(t.getBoundingBox().inflate(.3).clip(eye,end).isPresent()&&p.hasLineOfSight(t))eligible.add(t);
   }
   case "full_moon"->{
    double range=(reach*CombatData.values.moonReach()+extra)*TreeCombat.moon(p);
    for(var t:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(range,2,range),t->valid(p,t))){
     Vec3 delta=t.position().subtract(p.position()).multiply(1,0,1);
     boolean cone=delta.lengthSqr()<1e-6||flat.dot(delta.normalize())>=Math.cos(Math.toRadians(CombatData.values.moonAngle()*.5))-1e-7;
     if(p.position().distanceTo(t.position())<=range+t.getBbWidth()*.5&&cone&&p.hasLineOfSight(t))eligible.add(t);
    }
   }
   case "issen"->{
    double distance=(CombatData.values.dashDistance()+extra)*net.minecraft.util.Mth.clamp((double)process.spellCastTicksSoFar(p.level().getGameTime())/Math.max(1,process.length()),0,1);
    var candidates=p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().expandTowards(flat.scale(distance+.001)).inflate(.8,.3,.8),t->valid(p,t));
    Set<LivingEntity> visible=new HashSet<>(),occluded=new HashSet<>();
    for(double step=0;step<=distance+.001;step+=.2){
     AABB box=p.getBoundingBox().move(flat.scale(step));
     if(!p.level().getWorldBorder().isWithinBounds(box)||!p.level().noCollision(p,box))break;
     AABB hitbox=box.inflate(.8,.3,.8);
     for(var t:candidates)if(!eligible.contains(t)&&t.getBoundingBox().intersects(hitbox)&&!occluded.contains(t)){
      if(visible.contains(t)||p.hasLineOfSight(t)){visible.add(t);eligible.add(t);}else occluded.add(t);
     }
    }
   }
  }
  if(eligible.isEmpty())return List.of();
  // Native AIM ray selection and block occlusion. Only its nearest eligible target is shown.
  double rayRange=1;
  for(var t:eligible){AABB b=t.getBoundingBox();rayRange=Math.max(rayRange,eye.distanceTo(b.getCenter())+b.getSize()*3+1);}
  Entity aimed=TargetHelper.targetFromRaycast(p,(float)rayRange,eligible::contains);
  return aimed==null?List.of():List.of(aimed);
 }
}
