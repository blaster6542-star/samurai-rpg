package server.samurai;
import java.util.List;
import net.minecraft.world.item.*;
import net.fabricmc.loader.api.FabricLoader;
/** Material variants retain the Samurai.Katana contract used by combat and rendering. */
public final class KatanaVariants {
 public static final boolean ARSENAL=FabricLoader.getInstance().isModLoaded("arsenal");
 static Samurai.Katana item(String key,Tier tier,boolean fire){return Samurai.item(key,new MaterialKatana(key,tier,fire));}
 public static final Samurai.Katana FLINT=item("flint_katana",Tiers.STONE,false),IRON=item("iron_katana",Tiers.IRON,false),GOLD=item("gold_katana",Tiers.GOLD,false),DIAMOND=item("diamond_katana",Tiers.DIAMOND,false),NETHERITE=item("netherite_katana",Tiers.NETHERITE,true);
 public static final Samurai.Katana DAWN=ARSENAL?item("dawn_katana",Tiers.NETHERITE,true):null,ONI=ARSENAL?item("oni_katana",Tiers.NETHERITE,true):null;
 public static final Samurai.Katana SAKURA=ARSENAL?item("sakura_katana",Tiers.NETHERITE,true):null;
 public static final List<Samurai.Katana> ALL=ARSENAL?List.of(FLINT,IRON,GOLD,DIAMOND,NETHERITE,DAWN,ONI,SAKURA):List.of(FLINT,IRON,GOLD,DIAMOND,NETHERITE);
 public static boolean isSakura(ItemStack stack){return SAKURA!=null&&stack.is(SAKURA);}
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
  @Override public int getEnchantmentValue(){return WeaponData.stats(key).enchantability();}
  @Override public boolean isValidRepairItem(ItemStack stack,ItemStack repair){return repair.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(WeaponData.stats(key).repair())));}
 }
}
