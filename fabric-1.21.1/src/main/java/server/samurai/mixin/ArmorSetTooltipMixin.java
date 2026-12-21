package server.samurai.mixin;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.spell_engine.api.item.set.*;
import net.spell_engine.api.spell.SpellDataComponents;
import net.spell_engine.client.gui.SpellTooltip;
import net.spell_engine.mixin.client.ItemStackTooltipAccessor;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import server.samurai.Samurai;

/** Keep native set counts/colors; show the live description instead of a modifier's title. */
@Mixin(EquipmentSetTooltip.class)
public abstract class ArmorSetTooltipMixin {
 @Inject(method="bonusText",at=@At("RETURN"),cancellable=true,remap=false)
 private static void samurai$missingCritical(Player player,ItemStack stack,EquipmentSet.Bonus bonus,boolean active,CallbackInfoReturnable<List<Component>> ci){
  if(!server.samurai.CriticalCompat.available()&&bonus.requiredPieceCount()==2&&Samurai.id("crimson_moon").equals(stack.get(SpellDataComponents.EQUIPMENT_SET))){
   var lines=new ArrayList<>(ci.getReturnValue());
   lines.add(Component.literal(" ").append(Component.translatable("samurai.compat.critical_required")).withStyle(ChatFormatting.DARK_GRAY));
   ci.setReturnValue(lines);
  }
 }
 @Inject(method="bonusText",at=@At("HEAD"),cancellable=true,remap=false)
 private static void samurai$describeBonus(Player player,ItemStack stack,EquipmentSet.Bonus bonus,boolean active,CallbackInfoReturnable<List<Component>> ci){
  if(player==null)return;
  var set=stack.get(SpellDataComponents.EQUIPMENT_SET);
  if(!Samurai.id("crimson_moon").equals(set)&&!Samurai.id("black_oni").equals(set))return;
  if(bonus.attributes()!=null){
   boolean hasCriticalPoints=bonus.attributes().modifiers().stream().anyMatch(e->e.modifier().id().equals(Samurai.id("crimson_moon_critical_points"))&&e.modifier().operation()==AttributeModifier.Operation.ADD_VALUE);
   if(!hasCriticalPoints)return;
   var lines=new ArrayList<Component>();
   lines.add(Component.translatable("equipment_set.logic.bonus.count",bonus.requiredPieceCount()).withStyle(active?ChatFormatting.GRAY:ChatFormatting.DARK_GRAY));
   var nativeTooltip=(ItemStackTooltipAccessor)(Object)ItemStack.EMPTY;
   for(var entry:bonus.attributes().modifiers()){
    var modifier=entry.modifier();var details=new ArrayList<Component>();
    if(modifier.id().equals(Samurai.id("crimson_moon_critical_points"))&&modifier.operation()==AttributeModifier.Operation.ADD_VALUE){
     double value=modifier.amount();
     var number=new java.text.DecimalFormat("0.##",java.text.DecimalFormatSymbols.getInstance(Locale.ROOT)).format(Math.abs(value));
     details.add(Component.translatable(value<0?"attribute.modifier.take.1":"attribute.modifier.plus.1",number,Component.translatable(entry.attribute().value().getDescriptionId())).withStyle(value<0?ChatFormatting.RED:ChatFormatting.BLUE));
    }else nativeTooltip.spellEngine_appendAttributeModifierTooltip(details::add,player,entry.attribute(),modifier);
    for(var line:details)lines.add(Component.literal(" ").append(active?line:Component.literal(line.getString())).withStyle(active?ChatFormatting.GRAY:ChatFormatting.DARK_GRAY));
   }
   ci.setReturnValue(lines);return;
  }
  if(bonus.spells()==null)return;
  var spells=bonus.spells().spell_ids();
  if(spells.size()!=1||!spells.getFirst().equals(set+"_set_bonus"))return;
  var details=SpellTooltip.spellDescriptionWithDetails(ResourceLocation.parse(spells.getFirst()),player,stack,0);
  if(details.isEmpty())return;
  var color=active?ChatFormatting.GRAY:ChatFormatting.DARK_GRAY;var lines=new ArrayList<Component>();
  var first=Component.translatable("equipment_set.logic.bonus.count",bonus.requiredPieceCount()).append(Component.literal(details.getFirst().getString())).withStyle(color);lines.add(first);
  for(int i=1;i<details.size();i++)lines.add(Component.literal(" "+details.get(i).getString()).withStyle(color));
  ci.setReturnValue(lines);
 }
}
