package server.samurai.mixin;

import java.util.List;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import server.samurai.OptionalModVersions;

/** Uses loader metadata before mod construction; never loads an optional target class. */
public final class SamuraiMixinPlugin implements IMixinConfigPlugin {
 private static final Set<String> BETTER_COMBAT=Set.of("BasicAttackMixin","BushidoAttackMixin","TreeReachMixin","BushidoTrailViewMixin","BushidoHitboxMixin");
 private static final Set<String> PUFFERFISH=Set.of("TreeDescriptionMixin","TreeAttributeAccessor","TreeConnectionVisualMixin");
 private static final Set<String> RPG_TREE=Set.of("SharedSkillCategoryMixin","SharedSkillFallbackMixin","TreeRewardMixin","TreeConditionalAccessor");
 public void onLoad(String mixinPackage){}
 public String getRefMapperConfig(){return null;}
 public boolean shouldApplyMixin(String target,String mixin){
  String name=mixin.substring(mixin.lastIndexOf('.')+1);
  var loader=FabricLoader.getInstance();
  if(name.equals("SharedSkillCategoryMixin")||name.equals("SharedSkillFallbackMixin"))
   return OptionalModVersions.sharedSkillTree()&&loader.isModLoaded("skill_tree_rpgs");
  if(RPG_TREE.contains(name))return loader.isModLoaded("puffish_skills")&&loader.isModLoaded("skill_tree_rpgs");
  if(PUFFERFISH.contains(name))return loader.isModLoaded("puffish_skills");
  boolean installed=OptionalModVersions.betterCombat();
  if(BETTER_COMBAT.contains(name))return installed;
  if(name.equals("VanillaAttackMixin"))return !installed;
  return true;
 }
 public void acceptTargets(Set<String> mine,Set<String> others){}
 public List<String> getMixins(){return null;}
 public void preApply(String name,ClassNode node,String mixin,IMixinInfo info){}
 public void postApply(String name,ClassNode node,String mixin,IMixinInfo info){}
}
