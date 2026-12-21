package server.samurai;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.*;
import net.spell_engine.api.spell.SpellDataComponents;

/** Medium lamellar and optional Armory specializations; existing item IDs remain valid. */
public final class SamuraiArmor {
 public static final boolean ARMORY=net.neoforged.fml.ModList.get().isLoaded("armory_rpgs");
 public static final List<String> TIERS=ARMORY?List.of("samurai","master_samurai","netherite_samurai","crimson_moon","black_oni"):List.of("samurai","master_samurai","netherite_samurai");
 public static final Map<String,List<DeferredItem<ArmorItem>>> SETS=new LinkedHashMap<>();
 public static final DeferredRegister<ArmorMaterial> MATERIALS=DeferredRegister.create(Registries.ARMOR_MATERIAL,Samurai.ID);
 public static final List<ArmorItem.Type> PARTS=List.of(ArmorItem.Type.HELMET,ArmorItem.Type.CHESTPLATE,ArmorItem.Type.LEGGINGS,ArmorItem.Type.BOOTS);
 public static void register(){for(String key:TIERS){
  var s=ArmorData.DEFAULTS.get(key);
  var material=MATERIALS.register(key,()->new ArmorMaterial(Map.of(PARTS.get(0),s.defense().get(0),PARTS.get(1),s.defense().get(1),PARTS.get(2),s.defense().get(2),PARTS.get(3),s.defense().get(3)),s.enchantability(),SoundEvents.ARMOR_EQUIP_CHAIN,()->Ingredient.of(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(s.repair()))),List.of(new ArmorMaterial.Layer(Samurai.id(key))),(float)s.toughness(),0));
  var set=new ArrayList<DeferredItem<ArmorItem>>();
  for(var type:PARTS)set.add(Samurai.ITEMS.register(key+"_"+type.getName(),()->new Piece(key,material,type)));
  SETS.put(key,List.copyOf(set));
 }}
 static Item.Properties properties(String key,ArmorItem.Type type){
  var p=new Item.Properties().stacksTo(1).durability(type.getDurability(ArmorData.DEFAULTS.get(key).durability()));
  if(!key.equals("samurai")&&!key.equals("master_samurai"))p.fireResistant();
  if(key.equals("crimson_moon")||key.equals("black_oni"))p.rarity(Rarity.EPIC).component(SpellDataComponents.EQUIPMENT_SET,Samurai.id(key));
  return p;
 }
 public static final class Piece extends ArmorItem {
  public final String key;
  Piece(String key,Holder<ArmorMaterial> material,Type type){super(material,type,properties(key,type));this.key=key;}
  @Override public ItemAttributeModifiers getDefaultAttributeModifiers(){return ArmorData.attributes(key,getType());}
  @Override public int getMaxDamage(ItemStack stack){return getType().getDurability(ArmorData.stats(key).durability());}
  @Override public int getEnchantmentValue(ItemStack stack){return ArmorData.stats(key).enchantability();}
  @Override public boolean isValidRepairItem(ItemStack stack,ItemStack repair){return repair.is(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(ArmorData.stats(key).repair())));}
 }
}
