package server.samurai;

import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.puffish.skillsmod.api.SkillsAPI;
import net.spell_engine.api.spell.Spell;
import net.spell_engine.api.spell.registry.SpellRegistry;
import net.spell_engine.item.*;

/** Use the same component-based books, scrolls and binding table as other RPG Series classes. */
public final class SamuraiBookIntegration {
 public static final List<String> CLASS_SKILLS=List.of("issen","noto","tenko","shinto_mekkyaku","bushido","full_moon");
 public static final TagKey<Spell> BOOK_POOL=TagKey.create(SpellRegistry.KEY,Samurai.id("spell_book/samurai"));
 public static ItemStack book(){
  ItemStack stack=new ItemStack(SpellEngineItems.SPELL_BOOK.get());UniversalSpellBookItem.applyFromTag(stack,BOOK_POOL);return stack;
 }
 public static ItemStack scroll(HolderLookup.Provider registries,String skill){
  if(!CLASS_SKILLS.contains(skill))throw new IllegalArgumentException("Not a Samurai class spell: "+skill);
  var spell=registries.lookupOrThrow(SpellRegistry.KEY).getOrThrow(ResourceKey.create(SpellRegistry.KEY,Samurai.id(skill)));
  ItemStack stack=new ItemStack(SpellEngineItems.SCROLL.get());ScrollItem.applySpell(stack,spell,TagKey.create(SpellRegistry.KEY,Samurai.id("spell_scroll/samurai_"+skill)));return stack;
 }
 @EventBusSubscriber(modid=Samurai.ID,bus=EventBusSubscriber.Bus.MOD)
 public static final class Creative {
  @SubscribeEvent public static void contents(BuildCreativeModeTabContentsEvent e){
   if(!e.getTabKey().location().equals(Samurai.id("samurai")))return;
   for(String s:CLASS_SKILLS)e.accept(scroll(e.getParameters().holders(),s));
  }
 }
}
