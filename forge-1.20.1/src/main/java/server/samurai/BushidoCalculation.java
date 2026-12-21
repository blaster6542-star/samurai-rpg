package server.samurai;

import net.minecraft.world.entity.ai.attributes.*;

/** Per-entity memo. No entity reference is retained by the weak-map value. */
final class BushidoCalculation {
 private final java.lang.ref.WeakReference<?>[] attributes=new java.lang.ref.WeakReference<?>[5];
 private final long[] revisions=new long[5];
 private CombatData.Values values;
 private double factor,chance,damage;
 private static AttributeInstance attribute(AttributeMap map,int i){
  var key=switch(i){case 0->Attributes.ATTACK_DAMAGE;case 1->Attributes.ATTACK_SPEED;case 2->Attributes.MOVEMENT_SPEED;default->Samurai.Bushido.crit(i==3?"chance":"damage");};
  return key==null?null:map.getInstance(key);
 }
 boolean matches(AttributeMap map,CombatData.Values values,double factor,double chance,double damage){
  if(this.values!=values||this.factor!=factor||this.chance!=chance||this.damage!=damage)return false;
  for(int i=0;i<5;i++){
   var a=attribute(map,i);
   if((attributes[i]==null?null:attributes[i].get())!=a||a!=null&&(!(a instanceof AttributeRevision r)||r.samurai$revision()!=revisions[i]))return false;
  }return true;
 }
 void capture(AttributeMap map,CombatData.Values values,double factor,double chance,double damage){
  this.values=values;this.factor=factor;this.chance=chance;this.damage=damage;
  for(int i=0;i<5;i++){var a=attribute(map,i);if(attributes[i]==null||attributes[i].get()!=a)attributes[i]=new java.lang.ref.WeakReference<>(a);revisions[i]=a instanceof AttributeRevision r?r.samurai$revision():-1;}
 }
}
