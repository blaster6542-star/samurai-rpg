package server.samurai.mixin;
import com.mojang.serialization.Codec;
import net.spell_engine.api.item.ItemAttributeModifiers;
import net.spell_engine.api.item.set.EquipmentSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import server.samurai.CriticalCompat;

@Mixin(value=EquipmentSet.Bonus.class,remap=false)
public abstract class OptionalSetAttributesMixin {
 @Redirect(method="*",at=@At(value="FIELD",target="Lnet/spell_engine/api/item/ItemAttributeModifiers;CODEC:Lcom/mojang/serialization/Codec;"))
 private static Codec<ItemAttributeModifiers> samurai$optionalCriticalEntry(){
  return CriticalCompat.setAttributes(ItemAttributeModifiers.CODEC);
 }
}
