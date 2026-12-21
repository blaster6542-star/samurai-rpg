package server.samurai;

import com.google.gson.*;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Converts persisted pre-1.0 IDs before item, spell and skill codecs consume them. */
public final class LegacyIds {
 private LegacyIds() {}
 public static String current(String value) {
  if(value.startsWith("server_samurai:"))return "samurai_rpg:"+value.substring(15);
  if(value.startsWith("#server_samurai:"))return "#samurai_rpg:"+value.substring(16);
  if(value.equals("mod/server_samurai"))return "mod/samurai_rpg";
  return value;
 }
 private static void aliases(DeferredRegister<?> registry) {
  for(var entry:registry.getEntries())registry.addAlias(
   ResourceLocation.fromNamespaceAndPath("server_samurai",entry.getId().getPath()),entry.getId());
 }
 public static void registerAliases() {
  aliases(Samurai.ITEMS);aliases(Samurai.EFFECTS);aliases(Samurai.PARTICLES);
  aliases(Samurai.TABS);aliases(SamuraiArmor.MATERIALS);
  // The removed prototype used diamond material. Keep old saved stacks and their components.
  Samurai.ITEMS.addAlias(Samurai.id("katana"),Samurai.id("diamond_katana"));
  Samurai.ITEMS.addAlias(ResourceLocation.fromNamespaceAndPath("server_samurai","katana"),Samurai.id("diamond_katana"));
 }
 public static Tag migrate(Tag value) {
  if(value instanceof StringTag string) {
   String text=string.getAsString(),renamed=current(text);return text.equals(renamed)?value:StringTag.valueOf(renamed);
  }
  if(value instanceof CompoundTag compound) {
   CompoundTag result=null;
   for(String key:compound.getAllKeys()) {
    String renamed=current(key);
    // A newer canonical entry takes priority over a stale legacy duplicate.
    Tag child=compound.get(key),changed=migrate(child);
    if(!key.equals(renamed)||child!=changed) {
     if(result==null)result=compound.copy();
     result.remove(key);
     if(key.equals(renamed)||!compound.contains(renamed))result.put(renamed,changed);
    }
   }
   return result==null?value:result;
  }
  if(value instanceof ListTag list) {
   ListTag result=null;
   for(int i=0;i<list.size();i++) {Tag child=list.get(i),changed=migrate(child);if(child!=changed){if(result==null)result=list.copy();result.set(i,changed);}}
   return result==null?value:result;
  }
  // Preserve numeric array tag types; converting these to lists corrupts chunks.
  return value;
 }
 public static JsonElement migrate(JsonElement value) {
  if(value.isJsonPrimitive()&&value.getAsJsonPrimitive().isString()) {String text=value.getAsString(),renamed=current(text);return text.equals(renamed)?value:new JsonPrimitive(renamed);}
  if(value.isJsonObject()) {
   JsonObject result=null;var object=value.getAsJsonObject();
   for(var entry:object.entrySet()) {
    String renamed=current(entry.getKey());
    JsonElement changed=migrate(entry.getValue());
    if(!renamed.equals(entry.getKey())||changed!=entry.getValue()) {
     if(result==null)result=object.deepCopy();
     result.remove(entry.getKey());
     if(renamed.equals(entry.getKey())||!object.has(renamed))result.add(renamed,changed);
    }
   }
   return result==null?value:result;
  }
  if(value.isJsonArray()) {
   JsonArray result=null;var array=value.getAsJsonArray();
   for(int i=0;i<array.size();i++){var child=array.get(i);var changed=migrate(child);if(child!=changed){if(result==null)result=array.deepCopy();result.set(i,changed);}}
   return result==null?value:result;
  }
  return value;
 }
 @SuppressWarnings("unchecked")
 public static <T> Dynamic<T> migrate(Dynamic<T> value) {
  Object raw=value.getValue();
  if(raw instanceof Tag tag)return new Dynamic<>(value.getOps(),(T)migrate(tag));
  if(raw instanceof JsonElement json)return new Dynamic<>(value.getOps(),(T)migrate(json));
  return value;
 }
}
