package server.samurai;
import java.util.*;
import net.minecraft.server.level.*;import net.minecraft.world.entity.*;import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.MinecraftForge;import net.minecraftforge.event.TickEvent.ServerTickEvent;import net.minecraftforge.event.entity.player.PlayerEvent;import net.minecraftforge.event.entity.living.LivingDeathEvent;
/** Defense is immediate. A committed counter resolves once, two server ticks later. */
public final class ParryCounter {
 public static final int HIT_DELAY=2;
 record Pending(ServerPlayer player,ServerLevel level,ItemStack weapon,long started,double range,double angle,double damage,Combat.SpellCall call,List<UUID> targets){}
 private static final Map<UUID,Pending> pending=new HashMap<>();
 public static void cancel(ServerPlayer p){pending.remove(p.getUUID());}
 public static void register(){
  MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{if(e.getEntity() instanceof ServerPlayer p)cancel(p);});
  MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e)->{if(e.getEntity() instanceof ServerPlayer p)cancel(p);});
  MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent e)->{if(e.getEntity() instanceof ServerPlayer p)cancel(p);});
  MinecraftForge.EVENT_BUS.addListener((ServerTickEvent e)->{if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;
   for(var r:List.copyOf(pending.values())){
    var p=r.player;long now=r.level.getGameTime();
    if(e.getServer().getPlayerList().getPlayer(p.getUUID())!=p||!p.isAlive()||p.isSpectator()||p.serverLevel()!=r.level||p.getMainHandItem()!=r.weapon||!(r.weapon.getItem() instanceof Samurai.Katana)||CombatCompat.attackDisabled(p)){cancel(p);continue;}
    if(now==r.started+1)ParryEffects.swing(p);
    if(now<r.started+HIT_DELAY)continue;
    // Remove before hurt events can re-enter combat and queue any other action.
    pending.remove(p.getUUID());
    var noto=p.getEffect(Samurai.NOTO.get());
    double boost=noto==null?1:TreeCombat.noto(p);
    Combat.runBasic(new Combat.Attack(p,boost,true,r.call),()->{
     boolean sounded=false;double range=Math.min(r.range,Combat.reach(p));
     for(var id:r.targets){
      var entity=r.level.getEntity(id);if(!(entity instanceof LivingEntity t)||!Combat.valid(p,t)||!Combat.inCone(p,t.position(),r.angle)||p.position().distanceTo(t.position())>range+t.getBbWidth()*.5||!Combat.visible(p,t))continue;
      float before=t.getHealth()+t.getAbsorptionAmount();Combat.hit(p,t,r.damage*boost);
      if(t.getHealth()+t.getAbsorptionAmount()<before){
       if(!sounded&&noto!=null&&p.getEffect(Samurai.NOTO.get())==noto)p.removeEffect(Samurai.NOTO.get());
       ParryEffects.impact(p,t,!sounded);sounded=true;
      }
     }
    });
   }
  });
 }
 public static void begin(ServerPlayer p){
  cancel(p);ParryPresentation.counter(p);ParryEffects.block(p);
  double range=Combat.reach(p),angle=CombatData.values.parryAngle();
  var targets=p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(range,2,range),t->Combat.valid(p,t)).stream().filter(t->p.position().distanceTo(t.position())<=range+t.getBbWidth()*.5&&Combat.inCone(p,t.position(),angle)&&Combat.visible(p,t)).map(Entity::getUUID).toList();
  var spell=net.spell_engine.api.spell.registry.SpellRegistry.from(p.level()).getHolder(net.minecraft.resources.ResourceKey.create(net.spell_engine.api.spell.registry.SpellRegistry.KEY,Samurai.id("parry_counter"))).orElseThrow();
  var impact=new net.spell_engine.internals.SpellExecution.ImpactContext().power(net.spell_power.api.SpellPower.getSpellPower(spell.value().school,p));
  var call=new Combat.SpellCall(spell,impact);
  double damage=p.getAttributeValue(Attributes.ATTACK_DAMAGE)*1.5;
  pending.put(p.getUUID(),new Pending(p,p.serverLevel(),p.getMainHandItem(),p.serverLevel().getGameTime(),range,angle,damage,call,targets));
 }
}
