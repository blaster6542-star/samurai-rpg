package server.samurai;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.puffish.skillsmod.api.SkillsAPI;

/** Shared trees, with a one-time, source-keyed refund of the prototype category. */
public final class ReworkIntegration {
 public static void register(IEventBus bus){
  bus.addListener(EventPriority.LOWEST,ReworkIntegration::packs);
  MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,ReworkIntegration::login);
 }
 static void packs(AddPackFindersEvent event){
  if(event.getPackType()!=PackType.SERVER_DATA)return;
  var root=ModList.get().getModFileById(Samurai.ID).getFile().findResource("skill_tree_fallback");
  event.addRepositorySource(consumer->{
   String id=Samurai.ID+":skill_tree_fallback";
   Pack pack=Pack.readMetaAndCreate(id,Component.literal("Samurai — Skill Branches"),true,
    name->new net.minecraftforge.resource.PathPackResources(name,true,root),PackType.SERVER_DATA,Pack.Position.TOP,PackSource.BUILT_IN);
   if(pack==null)throw new IllegalStateException("Missing Samurai skill branches");
   consumer.accept(pack);
  });
 }
 public static void openClassTree(ServerPlayer player){
  SkillsAPI.getCategory(Samurai.id("samurai_class"))
   .or(()->SkillsAPI.getCategory(new ResourceLocation("skill_tree_rpgs:class_skills")))
   .ifPresent(category->category.openScreen(player));
 }
 static void login(PlayerEvent.PlayerLoggedInEvent event){if(event.getEntity() instanceof ServerPlayer p)migrate(p);}
 public static void migrate(ServerPlayer p){
  // Pufferfish stores its data outside vanilla player NBT, so migrate through its API too.
  var savedSkills=new net.minecraft.nbt.CompoundTag();SkillsAPI.exportPlayerData(p,savedSkills);
  var renamedSkills=(net.minecraft.nbt.CompoundTag)LegacyIds.migrate(savedSkills);
  if(!savedSkills.equals(renamedSkills))SkillsAPI.importPlayerData(p,renamedSkills);
  var persisted=p.getPersistentData().getCompound("PlayerPersisted");
  migrateTree(p,persisted);
  if(persisted.getBoolean("server_samurai_rework_v2"))return;
  var legacy=SkillsAPI.getCategory(Samurai.id("samurai"));
  var shared=SkillsAPI.getCategory(new ResourceLocation("skill_tree_rpgs:class_skills"));
  if(legacy.isEmpty()||shared.isEmpty()||shared.get().getSkill("samurai_rpg:tree_root").isEmpty())return;
  int total=legacy.get().getPointsTotal(p);
  var backup=new net.minecraft.nbt.CompoundTag();SkillsAPI.exportPlayerData(p,backup);
  persisted.put("server_samurai_before_rework",backup);
  var source=Samurai.id("legacy_migration");
  shared.get().setPoints(p,source,Math.max(shared.get().getPoints(p,source),total));
  legacy.get().resetSkills(p);
  legacy.get().streamPointsSources(p).toList().forEach(id->legacy.get().setPoints(p,id,0));
  legacy.get().lock(p);
  persisted.putBoolean("server_samurai_rework_v2",true);
  p.getPersistentData().put("PlayerPersisted",persisted);
 }

 static void migrateTree(ServerPlayer p,net.minecraft.nbt.CompoundTag persisted){
  if(persisted.getBoolean("server_samurai_tree_v6"))return;
  var data=new net.minecraft.nbt.CompoundTag();SkillsAPI.exportPlayerData(p,data);
  persisted.put("server_samurai_before_tree_v6",data.copy());
  var categories=data.getCompound("categories");
  for(String name:java.util.List.of("class_skills","weapon_skills")){
   var category=categories.getCompound("skill_tree_rpgs:"+name);var allocated=category.getList("unlocked_skills",8);
   allocated.removeIf(tag->tag.getAsString().startsWith("samurai_rpg:")&&!tag.getAsString().startsWith("samurai_rpg:tree_"));
  }
  // Pufferfish derives spent points from current allocated nodes; never add earned points.
  SkillsAPI.importPlayerData(p,data);persisted.putBoolean("server_samurai_tree_v6",true);
  p.getPersistentData().put("PlayerPersisted",persisted);
 }
}
