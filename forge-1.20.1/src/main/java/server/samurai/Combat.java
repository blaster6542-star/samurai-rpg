package server.samurai;

import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.api.spell.registry.SpellRegistry;
import net.spell_engine.internals.casting.SpellCaster;

public final class Combat {
 public static final class Attack {
  public final ServerPlayer player;public final double boost;public boolean healed;public final boolean skill;public final SpellCall call;
  Attack(ServerPlayer p,double boost,boolean skill){this(p,boost,skill,CALLS.get().peek());}
  Attack(ServerPlayer p,double boost,boolean skill,SpellCall call){this.player=p;this.boost=boost;this.skill=skill;this.call=call;}
 }
 public record SpellCall(Holder<Spell> spell,net.spell_engine.internals.SpellExecution.ImpactContext impact){}
 private static final ThreadLocal<Deque<SpellCall>> CALLS=ThreadLocal.withInitial(ArrayDeque::new);
 record Pending(double boost,long expires){}
 public static void withSpell(ServerPlayer p,Holder<Spell> spell,net.spell_engine.internals.SpellExecution.ImpactContext impact,Runnable action){
  CALLS.get().push(new SpellCall(spell,impact));try{action.run();}finally{CALLS.get().pop();if(CALLS.get().isEmpty())CALLS.remove();}
 }
 public static double modifiedRange(ServerPlayer p,double base){var call=CALLS.get().peek();if(call==null)return base;
  return Math.max(.1,base+net.spell_engine.internals.SpellModifiers.of(p,call.spell()).stream().mapToDouble(m->m.range_add).sum());}
 public static void apply(ServerPlayer p,LivingEntity target,Holder<Spell> spell,net.spell_engine.internals.SpellExecution.ImpactContext impact){
  if(impact.power()==null)impact=impact.power(net.spell_power.api.SpellPower.getSpellPower(spell.value().school,p));
  var casterCenter=p.position().add(0,p.getBbHeight()/2F,0);
  var impactCenter=target==p?casterCenter:target.position().add(0,target.getBbHeight()/2F,0).lerp(casterCenter,.01);
  net.spell_engine.internals.impact.SpellImpacts.performImpacts(p.level(),p,target,target,spell,spell.value().impacts,impact.position(impactCenter));
 }

 private static final Map<UUID,Pending>PENDING=new HashMap<>();
 private static final ThreadLocal<Deque<Attack>> CONTEXT=ThreadLocal.withInitial(ArrayDeque::new);
 public static void register(){
  ParryPresentation.register();ParryCounter.register();SkillPresentation.register();
  MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST,Combat::incoming);
  MinecraftForge.EVENT_BUS.addListener(Combat::damaged);
  MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->PENDING.remove(e.getEntity().getUUID()));
  MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->{PENDING.remove(e.getEntity().getUUID());e.getEntity().removeEffect(Samurai.PARRY.get());});
  MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent e)->{PENDING.remove(e.getEntity().getUUID());});
  MinecraftForge.EVENT_BUS.addListener((ServerTickEvent e)->{if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;
   for(var p:e.getServer().getPlayerList().getPlayers()){
    if(!(p.getMainHandItem().getItem() instanceof Samurai.Katana))p.removeEffect(Samurai.PARRY.get());
    if(!CombatCompat.melee(p.getMainHandItem()))PENDING.remove(p.getUUID());

   }
   PENDING.entrySet().removeIf(x->e.getServer().getPlayerList().getPlayer(x.getKey())==null);
  });
 }
 public static double takeNoto(ServerPlayer p){if(!p.hasEffect(Samurai.NOTO.get()))return 1;p.removeEffect(Samurai.NOTO.get());return TreeCombat.noto(p);}
 public static void beginSwing(ServerPlayer p){if(CombatCompat.melee(p.getMainHandItem())&&!CombatCompat.attackDisabled(p)){SkillPresentation.interrupt(p);ParryPresentation.interrupt(p);PENDING.put(p.getUUID(),new Pending(takeNoto(p),p.serverLevel().getGameTime()+40));p.removeEffect(Samurai.PARRY.get());}}
 public static Attack captureBasic(ServerPlayer p){if(!CombatCompat.melee(p.getMainHandItem())||!p.isAlive()||p.isSpectator()||CombatCompat.attackDisabled(p))return null;var pending=PENDING.remove(p.getUUID());double boost=pending!=null&&pending.expires>=p.serverLevel().getGameTime()?pending.boost:takeNoto(p);return new Attack(p,boost*TreeCombat.basic(p),false);}
 public static void runBasic(Attack attack,Runnable action){if(attack==null){action.run();return;}CONTEXT.get().push(attack);try{action.run();}finally{endAttack();}}
 public static void endAttack(){var q=CONTEXT.get();if(!q.isEmpty())q.pop();if(q.isEmpty())CONTEXT.remove();}
 public static Attack context(){return CONTEXT.get().peek();}
 private static boolean startParry(ServerPlayer p,Holder<Spell> spell){
  if(!net.spell_engine.internals.container.SpellContainerSource.activeSpellsOf(p).stream().anyMatch(h->h.is(Samurai.id("parry"))))return false;
  int ticks=6;
  if(spell.value().impacts!=null)for(var impact:spell.value().impacts)if(impact.action.status_effect!=null&&"samurai_rpg:parry".equals(impact.action.status_effect.effect_id))ticks=Math.max(1,(int)Math.round(impact.action.status_effect.duration*20));
  var call=CALLS.get().peek();apply(p,p,spell,call.impact());
  var guard=p.getEffect(Samurai.PARRY.get());if(guard==null)return false;ticks=guard.getDuration();
  sound(p,SoundEvents.ARMOR_EQUIP_IRON,.65f,1.5f);ParryPresentation.guard(p,ticks);return true;
 }
 static void incoming(LivingHurtEvent e){
  if(e.getEntity() instanceof ServerPlayer p&&p.hasEffect(Samurai.PARRY.get())&&p.getMainHandItem().getItem() instanceof Samurai.Katana){
   var s=e.getSource();var attacker=s.getEntity();
   // A damaging attack is blocked from any direction, including projectiles.
   // Environmental damage and administrative bypass damage are not attacks.
   if(e.getAmount()>0&&attacker instanceof LivingEntity&&!s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)){
    p.removeEffect(Samurai.PARRY.get());e.setCanceled(true);
    if(KatanaVariants.isSakura(p.getMainHandItem()))Bloom.refundCooldowns(p);
    ParryCounter.begin(p);return;
   }
  }
  var a=context();if(a!=null&&!a.skill&&e.getSource().getEntity()==a.player&&e.getSource().is(DamageTypes.PLAYER_ATTACK))e.setAmount((float)(e.getAmount()*a.boost));
 }
 static void damaged(server.samurai.forge.DamageFinishedEvent e){
  var a=context();if(a==null||a.healed||!a.player.hasEffect(Samurai.SHINTO.get())||e.getNewDamage()<=0||e.getSource().getEntity()!=a.player||!e.getSource().is(DamageTypes.PLAYER_ATTACK))return;
  var t=e.getEntity();if(!valid(a.player,t))return;
  a.healed=true;var heal=SpellRegistry.from(a.player.level()).getHolder(net.minecraft.resources.ResourceKey.create(net.spell_engine.api.spell.registry.SpellRegistry.KEY,Samurai.id("shinto_heal"))).orElseThrow();
  apply(a.player,a.player,heal,new net.spell_engine.internals.SpellExecution.ImpactContext());SkillPresentation.heal(a.player);
 }
 public static boolean cast(ServerPlayer p,String skill,Holder<Spell> spell){return cast(p,skill,spell,new net.spell_engine.internals.SpellExecution.ImpactContext());}
 public static boolean cast(ServerPlayer p,String skill,Holder<Spell> spell,net.spell_engine.internals.SpellExecution.ImpactContext context){
  final boolean[] result={false};withSpell(p,spell,context,()->result[0]=deliver(p,skill,spell));return result[0];
 }
 private static boolean deliver(ServerPlayer p,String skill,Holder<Spell> spell){
  if(!CombatCompat.melee(p.getMainHandItem())||!p.isAlive()||p.isSpectator()||CombatCompat.attackDisabled(p))return false;
  if(skill.equals("parry")&&!(p.getMainHandItem().getItem() instanceof Samurai.Katana))return false;
  ParryPresentation.interrupt(p);
  TreeCombat.beforeCast(p,skill);
  switch(skill){
   case "parry"-> {return startParry(p,spell);}
   case "noto"-> {apply(p,p,spell,CALLS.get().peek().impact());SkillPresentation.buff(p,3);}
   case "shinto_mekkyaku"-> {takeNoto(p);apply(p,p,spell,CALLS.get().peek().impact());SkillPresentation.buff(p,4);}
   case "bushido"-> {takeNoto(p);apply(p,p,spell,CALLS.get().peek().impact());SkillPresentation.buff(p,5);}
   case "issen"-> dash(p,coefficient(spell,1.5));
   case "tenko"-> thrust(p,coefficient(spell,2));
   case "full_moon"-> arc(p,reach(p)*CombatData.values.moonReach(),CombatData.values.moonAngle(),coefficient(spell,3.5));
   default->{return false;}
  }
  TreeCombat.afterCast(p,skill);TreeCombat.tick(p);return true;
 }
 static int duration(Holder<Spell>s,double fallback){var list=s.value().impacts;if(list!=null&&!list.isEmpty()&&list.get(0).action.status_effect!=null)return Math.max(1,(int)Math.round(list.get(0).action.status_effect.duration*20));return(int)(fallback*20);}
 static double coefficient(Holder<Spell>s,double fallback){var list=s.value().impacts;return list!=null&&!list.isEmpty()&&list.get(0).action.damage!=null?list.get(0).action.damage.spell_power_coefficient:fallback;}
 public static double reach(ServerPlayer p){return Math.max(.5,Math.min(16,CombatCompat.reach(p)));}
 static Vec3 flat(ServerPlayer p){Vec3 v=p.getLookAngle();return new Vec3(v.x,0,v.z).normalize();}
 public static boolean inCone(ServerPlayer p,Vec3 point,double angle){Vec3 d=point.subtract(p.position()).multiply(1,0,1);return d.lengthSqr()<1e-6||flat(p).dot(d.normalize())>=Math.cos(Math.toRadians(angle*.5))-1e-7;}
 static boolean visible(ServerPlayer p,LivingEntity t){return p.hasLineOfSight(t);}
 static boolean valid(ServerPlayer p,LivingEntity t){return t!=p&&t.isAlive()&&!t.isSpectator()&&!(t instanceof net.minecraft.world.entity.decoration.ArmorStand)
  &&net.spell_engine.internals.target.EntityRelations.actionAllowed(net.spell_engine.internals.target.SpellTarget.FocusMode.AREA,net.spell_engine.internals.target.SpellTarget.Intent.HARMFUL,p,t)
  &&net.spell_engine.internals.target.EntityRelations.allowedToHurt(p,t);}
 static void hit(ServerPlayer p,LivingEntity t,double damage){
  var attack=context();if(attack!=null&&attack.call!=null){var c=attack.call;apply(p,t,c.spell(),c.impact().target(net.spell_engine.internals.target.SpellTarget.FocusMode.AREA).distance((float)(c.impact().distance()*attack.boost)));return;}
  // Custom katana skills are melee attacks too. Honor Better Combat's existing
  // fast-attack setting so a preceding basic hit does not subtract from skill damage.
  if(CombatCompat.fastAttacks())t.invulnerableTime=0;
  t.hurt(p.damageSources().playerAttack(p),(float)damage);
 }
 static void attack(ServerPlayer p,java.util.function.DoubleConsumer action,double coefficient){
  double boost=takeNoto(p);p.removeEffect(Samurai.PARRY.get());CONTEXT.get().push(new Attack(p,boost,true));
  double power=p.getAttributeValue(Attributes.ATTACK_DAMAGE);
  try{action.accept(power*coefficient*boost);}finally{endAttack();}
 }
 public static void arc(ServerPlayer p,double originalRange,double angle,double coefficient){
  final double range=modifiedRange(p,originalRange)*(CALLS.get().peek()!=null&&CALLS.get().peek().spell().is(Samurai.id("full_moon"))?TreeCombat.moon(p):1);
  attack(p,damage->{
   boolean sounded=false;for(var t:p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(range,2,range),t->valid(p,t)))
    if(p.position().distanceTo(t.position())<=range+t.getBbWidth()*.5&&inCone(p,t.position(),angle)&&visible(p,t)){float before=t.getHealth()+t.getAbsorptionAmount();hit(p,t,damage);if(t.getHealth()+t.getAbsorptionAmount()<before){SkillPresentation.impact(p,t,!sounded);sounded=true;}}
   SkillPresentation.moon(p,range,angle);
  },coefficient);
 }
 public static void thrust(ServerPlayer p,double coefficient){
  attack(p,damage->{Vec3 start=p.getEyePosition();Vec3 end=start.add(p.getLookAngle().scale(modifiedRange(p,reach(p)*CombatData.values.thrustReach())));var clip=p.serverLevel().clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));end=clip.getLocation();
   boolean sounded=false;for(var t:p.serverLevel().getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(.45),t->valid(p,t)))if(t.getBoundingBox().inflate(.3).clip(start,end).isPresent()&&visible(p,t)){float before=t.getHealth()+t.getAbsorptionAmount();hit(p,t,damage);if(t.getHealth()+t.getAbsorptionAmount()<before){SkillPresentation.impact(p,t,!sounded);sounded=true;}}
   SkillPresentation.thrust(p,start,end);
  },coefficient);
 }
 public static void dash(ServerPlayer p,double coefficient){
  attack(p,damage->{Vec3 start=p.position(),dir=flat(p),destination=start;double distance=modifiedRange(p,CombatData.values.dashDistance())*net.minecraft.util.Mth.clamp(CALLS.get().peek()==null?1:CALLS.get().peek().impact().charge(),0,1);Set<Integer>hit=new HashSet<>();LivingEntity firstImpact=null;
   for(double x=0;x<=distance+.001;x+=.2){Vec3 at=start.add(dir.scale(x));var box=p.getBoundingBox().move(at.subtract(start));if(!p.serverLevel().getWorldBorder().isWithinBounds(box)||!p.serverLevel().noCollision(p,box))break;destination=at;
    for(var t:p.serverLevel().getEntitiesOfClass(LivingEntity.class,box.inflate(.8,.3,.8),t->valid(p,t)))if(!hit.contains(t.getId())&&visible(p,t)&&hit.add(t.getId())){
     float before=t.getHealth()+t.getAbsorptionAmount();hit(p,t,damage);
     if(firstImpact==null&&t.getHealth()+t.getAbsorptionAmount()<before)firstImpact=t;
    }

   }
   Visuals.emit(p,2,start.add(0,1,0),dir,start.distanceTo(destination),0);
   p.teleportTo(destination.x,destination.y,destination.z);IssenPresentation.swing(p);if(firstImpact!=null)IssenPresentation.impact(p,firstImpact,dir);
  },coefficient);
 }
 static void particles(ServerPlayer p,Vec3 v,net.minecraft.core.particles.SimpleParticleType type,int n,double spread){p.serverLevel().sendParticles(type,v.x,v.y,v.z,n,spread,spread,spread,0);}
 static void sound(ServerPlayer p,SoundEvent s,float volume,float pitch){p.serverLevel().playSound(null,p.blockPosition(),s,SoundSource.PLAYERS,volume,pitch);}
}
