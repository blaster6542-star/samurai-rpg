package server.samurai.forge;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.spell_engine.api.item.ItemAttributeModifiers;
import net.spell_engine.utils.AttributeModifierUtil;
import com.google.common.collect.*;
public final class AttributesCompat {
 public static AttributeModifier modifier(ResourceLocation id,double amount,AttributeModifier.Operation operation){return AttributeModifierUtil.modifier(id,amount,operation);}
 public static AttributeModifier modifier(UUID id,double amount,AttributeModifier.Operation operation){return new AttributeModifier(id,"Samurai equipment",amount,operation);}
 public static UUID uuid(UUID id){return id;}
 public static UUID uuid(ResourceLocation id){return modifier(id,0,AttributeModifier.Operation.ADDITION).getId();}
 public static Multimap<Attribute,AttributeModifier> forSlot(ItemAttributeModifiers values,EquipmentSlot slot){
  var out=ImmutableMultimap.<Attribute,AttributeModifier>builder();
  for(var entry:values.modifiers())if(entry.slot().matches(slot)&&entry.attributeValue()!=null)out.put(entry.attributeValue(),entry.modifier());
  return out.build();
 }
}
