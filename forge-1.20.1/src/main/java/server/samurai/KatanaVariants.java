package server.samurai;
import java.util.List;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.RegistryObject;
/** Material variants retain the Samurai.Katana contract used by combat and rendering. */
public final class KatanaVariants {
 public static final boolean ARSENAL=net.minecraftforge.fml.ModList.get().isLoaded("arsenal");
 static RegistryObject<Samurai.Katana> item(String key,Tier tier,boolean fire){return Samurai.ITEMS.register(key,()->new MaterialKatana(key,tier,fire));}
 public static final RegistryObject<Samurai.Katana> FLINT=item("flint_katana",Tiers.STONE,false),IRON=item("iron_katana",Tiers.IRON,false),GOLD=item("gold_katana",Tiers.GOLD,false),DIAMOND=item("diamond_katana",Tiers.DIAMOND,false),NETHERITE=item("netherite_katana",Tiers.NETHERITE,true);
 public static final RegistryObject<Samurai.Katana> DAWN=ARSENAL?item("dawn_katana",Tiers.NETHERITE,true):null,ONI=ARSENAL?item("oni_katana",Tiers.NETHERITE,true):null;
 public static final RegistryObject<Samurai.Katana> SAKURA=ARSENAL?item("sakura_katana",Tiers.NETHERITE,true):null;
 public static final List<RegistryObject<Samurai.Katana>> ALL=ARSENAL?List.of(FLINT,IRON,GOLD,DIAMOND,NETHERITE,DAWN,ONI,SAKURA):List.of(FLINT,IRON,GOLD,DIAMOND,NETHERITE);
 public static void register(){}
 public static boolean isSakura(ItemStack stack){return SAKURA!=null&&stack.is(SAKURA.get());}
 public static final class MaterialKatana extends Samurai.Katana {
  public final String key;
  MaterialKatana(String key,Tier tier,boolean fireResistant){
   super(false,tier,fireResistant,switch(key){
    case "dawn_katana" -> "ignite";
    case "oni_katana" -> "berserk";
    case "sakura_katana" -> "bloom";
    default -> null;
   });
   this.key=key;
  }
  @Override public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute,net.minecraft.world.entity.ai.attributes.AttributeModifier> getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot slot,ItemStack stack){return server.samurai.forge.AttributesCompat.forSlot(WeaponData.attributes(key),slot);}
  @Override public int getMaxDamage(ItemStack stack){return WeaponData.stats(key).durability();}
  @Override public int getEnchantmentValue(ItemStack stack){return WeaponData.stats(key).enchantability();}
  @Override public boolean isValidRepairItem(ItemStack stack,ItemStack repair){return repair.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(WeaponData.stats(key).repair())));}
 }
}
