package server.samurai;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.*;
import net.minecraftforge.resource.PathPackResources;
import net.spell_engine.api.item.SpellItemData;

/** Medium lamellar and optional Armory specializations; existing item IDs remain valid. */
public final class SamuraiArmor {
 public static final boolean ARMORY=ModList.get().isLoaded("armory_rpgs");
 public static final List<String> TIERS=ARMORY?List.of("samurai","master_samurai","netherite_samurai","crimson_moon","black_oni"):List.of("samurai","master_samurai","netherite_samurai");
 public static final Map<String,List<RegistryObject<ArmorItem>>> SETS=new LinkedHashMap<>();
 public static final List<ArmorItem.Type> PARTS=List.of(ArmorItem.Type.HELMET,ArmorItem.Type.CHESTPLATE,ArmorItem.Type.LEGGINGS,ArmorItem.Type.BOOTS);

 static void addArmoryDataPack(AddPackFindersEvent event) {
  if (!ARMORY || event.getPackType() != PackType.SERVER_DATA) return;

  // Equipment-set codecs resolve item IDs while the world registries are loading.
  var root = ModList.get().getModFileById(Samurai.ID).getFile().findResource("armory_equipment_sets");
  event.addRepositorySource(consumer -> {
   var pack = Pack.readMetaAndCreate(Samurai.ID + ":armory_equipment_sets",
       Component.literal("Samurai — Armory Equipment Sets"), true,
       name -> new PathPackResources(name, true, root),
       PackType.SERVER_DATA, Pack.Position.BOTTOM, PackSource.BUILT_IN);
   if (pack == null) throw new IllegalStateException("Missing Samurai Armory equipment-set pack");
   consumer.accept(pack);
  });
 }

 public static void register(){for(String key:TIERS){
  var s=ArmorData.DEFAULTS.get(key);
  ArmorMaterial material=new ArmorMaterial(){
   public int getDurabilityForType(ArmorItem.Type type){return durability(type,s.durability());}
   public int getDefenseForType(ArmorItem.Type type){return s.defense().get(PARTS.indexOf(type));}
   public int getEnchantmentValue(){return s.enchantability();}
   public net.minecraft.sounds.SoundEvent getEquipSound(){return SoundEvents.ARMOR_EQUIP_CHAIN;}
   public Ingredient getRepairIngredient(){return Ingredient.of(BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(s.repair())));}
   public String getName(){return Samurai.ID+":"+key;}
   public float getToughness(){return (float)s.toughness();}
   public float getKnockbackResistance(){return 0;}
  };
  var set=new ArrayList<RegistryObject<ArmorItem>>();
  for(var type:PARTS)set.add(Samurai.ITEMS.register(key+"_"+type.getName(),()->new Piece(key,material,type)));
  SETS.put(key,List.copyOf(set));
 }}
 static Item.Properties properties(String key,ArmorItem.Type type){
  var p=new Item.Properties().stacksTo(1).durability(durability(type,ArmorData.DEFAULTS.get(key).durability()));
  if(!key.equals("samurai")&&!key.equals("master_samurai"))p.fireResistant();
  if(key.equals("crimson_moon")||key.equals("black_oni"))SpellItemData.defaults(p.rarity(Rarity.EPIC)).equipmentSet(Samurai.id(key));
  return p;
 }
 public static int durability(ArmorItem.Type type,int multiplier){return multiplier*switch(type){case HELMET->11;case CHESTPLATE->16;case LEGGINGS->15;case BOOTS->13;};}
 public static final class Piece extends ArmorItem {
  public final String key;
  Piece(String key,ArmorMaterial material,Type type){super(material,type,properties(key,type));this.key=key;}
  @Override public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute,net.minecraft.world.entity.ai.attributes.AttributeModifier> getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot slot,ItemStack stack){return server.samurai.forge.AttributesCompat.forSlot(ArmorData.attributes(key,getType()),slot);}
  @Override public int getMaxDamage(ItemStack stack){return durability(getType(),ArmorData.stats(key).durability());}
  @Override public int getEnchantmentValue(ItemStack stack){return ArmorData.stats(key).enchantability();}
  @Override public boolean isValidRepairItem(ItemStack stack,ItemStack repair){return repair.is(BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(ArmorData.stats(key).repair())));}
 }
}
