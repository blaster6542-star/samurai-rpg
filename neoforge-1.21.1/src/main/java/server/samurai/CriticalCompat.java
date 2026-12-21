package server.samurai;

import net.neoforged.fml.ModList;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Missing optional critical attributes are never replaced with unrelated stats. */
public final class CriticalCompat {
 public static boolean available(){return ModList.get().isLoaded("critical_strike");}
 public static Codec<ItemAttributeModifiers> setAttributes(Codec<ItemAttributeModifiers> original){
  return new Codec<>(){
   public <T> DataResult<Pair<ItemAttributeModifiers,T>> decode(DynamicOps<T> ops,T input){
    if(!available()){
     var data=new Dynamic<>(ops,input);
     // Filter only Samurai's optional set entry, before registry holder resolution.
     // This also handles the client's local-known-pack decode and user datapack values.
     if(data.get("modifiers").result().isPresent())input=data.update("modifiers",list->list.createList(list.asStream().filter(entry->
      !(entry.get("id").asString("").equals("samurai_rpg:crimson_moon_critical_points")
       &&entry.get("type").asString("").startsWith("critical_strike:"))))).getValue();
    }
    return original.decode(ops,input);
   }
   public <T> DataResult<T> encode(ItemAttributeModifiers value,DynamicOps<T> ops,T prefix){return original.encode(value,ops,prefix);}
  };
 }
}
