package server.samurai.forge;
import java.util.ArrayDeque;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.common.MinecraftForge;
/** Observes committed health and absorption changes, including fully absorbed hits. */
public final class DamageFinishedEvent extends LivingEvent {
 private static final class Before {
  final LivingEntity entity;final float health,absorption;float committed=Float.NaN;
  Before(LivingEntity entity,float health,float absorption){this.entity=entity;this.health=health;this.absorption=absorption;}
 }
 private static final ThreadLocal<ArrayDeque<Before>> STACK=ThreadLocal.withInitial(ArrayDeque::new);
 private final DamageSource source;
 private final float damage,absorbed;
 private DamageFinishedEvent(LivingEntity entity,DamageSource source,float damage,float absorbed){super(entity);this.source=source;this.damage=damage;this.absorbed=absorbed;}
 public DamageSource getSource(){return source;}
 public float getNewDamage(){return damage;}
 public float getAbsorbedDamage(){return absorbed;}
 public static void begin(LivingEntity entity,DamageSource source){STACK.get().push(new Before(entity,entity.getHealth(),entity.getAbsorptionAmount()));}
 public static void commit(LivingEntity entity,float amount){var before=STACK.get().peek();if(before!=null&&before.entity==entity)before.committed=amount;}
 public static void end(LivingEntity entity,DamageSource source){
  var stack=STACK.get();var before=stack.pop();if(stack.isEmpty())STACK.remove();
  if(before.entity!=entity)throw new IllegalStateException("Samurai damage observation order");
  float finalDamage=Float.isNaN(before.committed)?Math.max(0,before.health-entity.getHealth()):Math.max(0,before.committed);
  if(!entity.level().isClientSide)MinecraftForge.EVENT_BUS.post(new DamageFinishedEvent(entity,source,finalDamage,Math.max(0,before.absorption-entity.getAbsorptionAmount())));
 }
}
